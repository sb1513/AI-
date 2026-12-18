package com.murder.designer.controller;

import com.murder.designer.model.ComparisonReport;
import com.murder.designer.model.ClueCard;
import com.murder.designer.model.GameCharacter;
import com.murder.designer.model.GenerateRequest;
import com.murder.designer.model.GenerationProgress;
import com.murder.designer.model.HostManual;
import com.murder.designer.model.Meta;
import com.murder.designer.model.ScriptPackage;
import com.murder.designer.model.TimelineEvent;
import com.murder.designer.model.Ending;
import com.murder.designer.model.CharacterScript;
import com.murder.designer.service.ComparisonStorageService;
import com.murder.designer.service.GenerationCancelledException;
import com.murder.designer.service.GenerationException;
import com.murder.designer.service.OrchestratorService;
import com.murder.designer.service.ScriptEditService;
import com.murder.designer.service.ScriptStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * REST 控制器：提供生成、持久化、导出接口（前端为 Vue3 单页应用）。
 */
@RestController
@RequestMapping("/api")
public class DesignerController {

    private static final Logger log = LoggerFactory.getLogger(DesignerController.class);
    private final OrchestratorService orchestrator;
    private final ScriptEditService editService;
    private final ScriptStorageService storage;
    private final ComparisonStorageService comparisonStorage;

    /** 每个进行中生成会话的取消标志，key 为 taskId。支持多用户并发生成。 */
    private final Map<String, AtomicBoolean> activeCancelFlags = new ConcurrentHashMap<>();

    public DesignerController(OrchestratorService orchestrator, ScriptEditService editService,
                              ScriptStorageService storage,
                              ComparisonStorageService comparisonStorage) {
        this.orchestrator = orchestrator;
        this.editService = editService;
        this.storage = storage;
        this.comparisonStorage = comparisonStorage;
    }

    /** 列出所有已保存剧本 */
    @GetMapping("/scripts")
    public List<Meta> listScripts() {
        return storage.listAll();
    }

    /** 生成剧本并持久化 */
    @PostMapping("/generate")
    public ScriptPackage generate(@RequestBody GenerateRequest req) {
        log.info("收到生成请求: {}", req);
        ScriptPackage pkg = orchestrator.generate(req);
        storage.save(pkg);
        return pkg;
    }

    /** 生成剧本并实时推送进度（SSE） */
    @PostMapping(value = "/generate/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter generateStream(@RequestBody GenerateRequest req) {
        SseEmitter emitter = new SseEmitter(0L);
        String taskId = UUID.randomUUID().toString().substring(0, 8);
        AtomicBoolean cancelFlag = new AtomicBoolean(false);
        activeCancelFlags.put(taskId, cancelFlag);

        // 在独立线程中执行生成，让事件能实时推送到客户端
        Thread thread = new Thread(() -> {
            try {
                orchestrator.generate(req, progress -> {
                    try {
                        emitter.send(SseEmitter.event().name("progress").data(progress));
                        if ("done".equals(progress.type())) {
                            storage.save(progress.pkg());
                        }
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                }, cancelFlag);
                emitter.complete();
            } catch (GenerationCancelledException e) {
                log.info("用户终止了生成 (taskId={})", taskId);
                try {
                    emitter.send(SseEmitter.event().name("progress")
                        .data(GenerationProgress.progress("cancelled", "用户终止")));
                } catch (IOException ignored) {
                }
                emitter.complete();
            } catch (GenerationException e) {
                log.error("生成中途失败 (taskId={})，保存草稿", taskId, e);
                ScriptPackage draft = e.getPartialPkg();
                if (draft != null) {
                    try {
                        storage.save(draft);
                        emitter.send(SseEmitter.event().name("progress")
                            .data(GenerationProgress.progress("draft_saved", "生成中途失败，草稿已保存")));
                    } catch (IOException ignored) {
                    }
                }
                try {
                    emitter.send(SseEmitter.event().name("progress")
                        .data(GenerationProgress.error(e.getMessage() == null ? "生成失败（草稿已保存）" : e.getMessage())));
                } catch (IOException ignored) {
                }
                emitter.complete();
            } catch (Exception e) {
                log.error("流式生成失败 (taskId={})", taskId, e);
                try {
                    emitter.send(SseEmitter.event().name("progress")
                        .data(GenerationProgress.error(e.getMessage() == null ? "生成失败" : e.getMessage())));
                } catch (IOException ignored) {
                }
                emitter.complete();
            } finally {
                activeCancelFlags.remove(taskId);
            }
        }, "generate-stream-" + taskId);
        thread.setDaemon(true);
        thread.start();
        return emitter;
    }

    /** 停止指定或所有进行中的流式生成。传 taskId 停止指定任务；不传则停止所有。 */
    @PostMapping("/generate/stop")
    public boolean stopGeneration(@RequestParam(required = false) String taskId) {
        if (taskId != null && !taskId.isBlank()) {
            AtomicBoolean flag = activeCancelFlags.get(taskId);
            if (flag != null && flag.compareAndSet(false, true)) {
                log.info("收到停止请求，已停止任务 {}", taskId);
                return true;
            }
            log.info("任务 {} 不存在或已停止", taskId);
            return false;
        }
        // 未指定 taskId：停止所有进行中的生成
        int stopped = 0;
        for (var entry : activeCancelFlags.entrySet()) {
            if (entry.getValue().compareAndSet(false, true)) {
                stopped++;
                log.info("已停止任务 {}", entry.getKey());
            }
        }
        log.info("收到全局停止请求，停止了 {} 个任务", stopped);
        return stopped > 0;
    }

    /** 按 ID 获取剧本 */
    @GetMapping("/export/{id}")
    public ScriptPackage exportJson(@PathVariable String id) {
        return storage.load(id).orElse(null);
    }

    /** 导出为 PDF */
    @GetMapping(value = "/export/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public byte[] exportPdf(@PathVariable String id) {
        return storage.load(id)
            .map(PdfExporter::export)
            .orElseGet(() -> new byte[0]);
    }

    /** 删除剧本 */
    @DeleteMapping("/scripts/{id}")
    public boolean deleteScript(@PathVariable String id) {
        return storage.delete(id);
    }

    // ────────────────── 单模块重新生成 ──────────────────

    /** 重新生成剧本的某个模块 */
    @PostMapping("/scripts/{id}/regenerate")
    public ScriptPackage regenerateModule(@PathVariable String id,
                                           @RequestParam String module,
                                           @RequestBody(required = false) GenerateRequest req) {
        log.info("重新生成模块: scriptId={}, module={}", id, module);
        ScriptPackage pkg = storage.load(id)
            .orElseThrow(() -> new IllegalArgumentException("剧本不存在: " + id));
        // 如果前端未传 request，从 meta 重建一个最小请求
        GenerateRequest request = req != null ? req : rebuildRequest(pkg);
        ScriptPackage updated = editService.regenerateModule(pkg, module, request);
        storage.save(updated);
        return updated;
    }

    // ────────────────── 线索增删改 ──────────────────

    /** 更新剧本的线索卡列表 */
    @PutMapping("/scripts/{id}/clues")
    public ScriptPackage updateClues(@PathVariable String id,
                                      @RequestBody UpdateCluesRequest body) {
        log.info("更新线索卡: scriptId={}, count={}", id, body.clues.size());
        ScriptPackage pkg = storage.load(id)
            .orElseThrow(() -> new IllegalArgumentException("剧本不存在: " + id));
        GenerateRequest request = body.request != null ? body.request : rebuildRequest(pkg);
        ScriptPackage updated = editService.updateClues(pkg, body.clues, request);
        storage.save(updated);
        return updated;
    }

    /** 线索更新请求体 */
    public record UpdateCluesRequest(
        java.util.List<ClueCard> clues,
        GenerateRequest request
    ) {}

    // ────────────────── 角色增删改 ──────────────────

    /** 更新剧本的角色列表 */
    @PutMapping("/scripts/{id}/characters")
    public ScriptPackage updateCharacters(@PathVariable String id,
                                           @RequestBody UpdateCharactersRequest body) {
        log.info("更新角色: scriptId={}, count={}", id, body.characters.size());
        ScriptPackage pkg = storage.load(id)
            .orElseThrow(() -> new IllegalArgumentException("剧本不存在: " + id));
        GenerateRequest request = body.request != null ? body.request : rebuildRequest(pkg);
        ScriptPackage updated = editService.updateCharacters(pkg, body.characters, request);
        storage.save(updated);
        return updated;
    }

    public record UpdateCharactersRequest(
        java.util.List<GameCharacter> characters,
        GenerateRequest request
    ) {}

    // ────────────────── 时间线增删改 ──────────────────

    /** 更新剧本的时间线 */
    @PutMapping("/scripts/{id}/timeline")
    public ScriptPackage updateTimeline(@PathVariable String id,
                                          @RequestBody UpdateTimelineRequest body) {
        log.info("更新时间线: scriptId={}, count={}", id, body.timeline.size());
        ScriptPackage pkg = storage.load(id)
            .orElseThrow(() -> new IllegalArgumentException("剧本不存在: " + id));
        GenerateRequest request = body.request != null ? body.request : rebuildRequest(pkg);
        ScriptPackage updated = editService.updateTimeline(pkg, body.timeline, request);
        storage.save(updated);
        return updated;
    }

    public record UpdateTimelineRequest(
        java.util.List<TimelineEvent> timeline,
        GenerateRequest request
    ) {}

    // ────────────────── 个人剧本增删改 ──────────────────

    /** 更新剧本的角色个人剧本 */
    @PutMapping("/scripts/{id}/scripts")
    public ScriptPackage updateScripts(@PathVariable String id,
                                         @RequestBody UpdateScriptsRequest body) {
        log.info("更新个人剧本: scriptId={}, count={}", id, body.scripts.size());
        ScriptPackage pkg = storage.load(id)
            .orElseThrow(() -> new IllegalArgumentException("剧本不存在: " + id));
        GenerateRequest request = body.request != null ? body.request : rebuildRequest(pkg);
        ScriptPackage updated = editService.updateScripts(pkg, body.scripts, request);
        storage.save(updated);
        return updated;
    }

    public record UpdateScriptsRequest(
        java.util.Map<String, CharacterScript> scripts,
        GenerateRequest request
    ) {}

    // ────────────────── 结局增删改 ──────────────────

    /** 更新剧本的结局分支 */
    @PutMapping("/scripts/{id}/endings")
    public ScriptPackage updateEndings(@PathVariable String id,
                                         @RequestBody UpdateEndingsRequest body) {
        log.info("更新结局分支: scriptId={}, count={}", id, body.endings.size());
        ScriptPackage pkg = storage.load(id)
            .orElseThrow(() -> new IllegalArgumentException("剧本不存在: " + id));
        GenerateRequest request = body.request != null ? body.request : rebuildRequest(pkg);
        ScriptPackage updated = editService.updateEndings(pkg, body.endings, request);
        storage.save(updated);
        return updated;
    }

    public record UpdateEndingsRequest(
        java.util.List<Ending> endings,
        GenerateRequest request
    ) {}

    // ────────────────── 主持人手册修改 ──────────────────

    /** 更新剧本的主持人手册 */
    @PutMapping("/scripts/{id}/manual")
    public ScriptPackage updateHostManual(@PathVariable String id,
                                            @RequestBody UpdateManualRequest body) {
        log.info("更新主持人手册: scriptId={}", id);
        ScriptPackage pkg = storage.load(id)
            .orElseThrow(() -> new IllegalArgumentException("剧本不存在: " + id));
        GenerateRequest request = body.request != null ? body.request : rebuildRequest(pkg);
        ScriptPackage updated = editService.updateHostManual(pkg, body.manual, request);
        storage.save(updated);
        return updated;
    }

    public record UpdateManualRequest(
        HostManual manual,
        GenerateRequest request
    ) {}

    // ────────────────── 真相修改 ──────────────────

    /** 更新剧本的真相文本 */
    @PutMapping("/scripts/{id}/truth")
    public ScriptPackage updateTruth(@PathVariable String id,
                                       @RequestBody UpdateTruthRequest body) {
        log.info("更新真相: scriptId={}", id);
        ScriptPackage pkg = storage.load(id)
            .orElseThrow(() -> new IllegalArgumentException("剧本不存在: " + id));
        GenerateRequest request = body.request != null ? body.request : rebuildRequest(pkg);
        ScriptPackage updated = editService.updateTruth(pkg, body.truth, request);
        storage.save(updated);
        return updated;
    }

    public record UpdateTruthRequest(
        String truth,
        GenerateRequest request
    ) {}

    // ────────────────── AI 定向修改 ──────────────────

    /** AI 定向修改某个模块 */
    @PostMapping("/scripts/{id}/ai-edit")
    public ScriptPackage aiEditModule(@PathVariable String id,
                                        @RequestBody AiEditRequest body) {
        log.info("AI 定向修改: scriptId={}, module={}", id, body.module);
        ScriptPackage pkg = storage.load(id)
            .orElseThrow(() -> new IllegalArgumentException("剧本不存在: " + id));
        GenerateRequest request = body.request != null ? body.request : rebuildRequest(pkg);
        ScriptPackage updated = editService.aiEditModule(pkg, body.module, body.instruction, request);
        storage.save(updated);
        return updated;
    }

    public record AiEditRequest(
        String module,
        String instruction,
        GenerateRequest request
    ) {}

    /** 从 Meta 重建一个最小 GenerateRequest（前端未传时使用） */
    private GenerateRequest rebuildRequest(ScriptPackage pkg) {
        Meta m = pkg.meta();
        return new GenerateRequest(m.theme(), m.playerCount(), m.durationHours(), m.era(),
            m.horrorLevel(), "", m.mode(), m.difficulty().targetDifficulty());
    }

    // ────────────────── 对比实验报告 ──────────────────

    /** 列出所有已保存的对比报告 */
    @GetMapping("/comparisons")
    public List<ComparisonReport> listComparisons() {
        return comparisonStorage.listAll();
    }

    /** 保存对比报告 */
    @PostMapping("/comparisons")
    public ComparisonReport saveComparison(@RequestBody ComparisonReport report) {
        return comparisonStorage.save(report);
    }

    /** 按 ID 获取对比报告 */
    @GetMapping("/comparisons/{id}")
    public ComparisonReport getComparison(@PathVariable String id) {
        return comparisonStorage.load(id).orElse(null);
    }

    /** 删除对比报告 */
    @DeleteMapping("/comparisons/{id}")
    public boolean deleteComparison(@PathVariable String id) {
        return comparisonStorage.delete(id);
    }
}