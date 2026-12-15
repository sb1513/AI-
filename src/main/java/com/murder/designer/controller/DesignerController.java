package com.murder.designer.controller;

import com.murder.designer.model.GenerateRequest;
import com.murder.designer.model.GenerationProgress;
import com.murder.designer.model.Meta;
import com.murder.designer.model.ScriptPackage;
import com.murder.designer.service.OrchestratorService;
import com.murder.designer.service.ScriptStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;

/**
 * REST 控制器：提供生成、持久化、导出接口（前端为 Vue3 单页应用）。
 */
@RestController
@RequestMapping("/api")
public class DesignerController {

    private static final Logger log = LoggerFactory.getLogger(DesignerController.class);
    private final OrchestratorService orchestrator;
    private final ScriptStorageService storage;

    public DesignerController(OrchestratorService orchestrator, ScriptStorageService storage) {
        this.orchestrator = orchestrator;
        this.storage = storage;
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
                });
                emitter.complete();
            } catch (Exception e) {
                log.error("流式生成失败", e);
                try {
                    emitter.send(SseEmitter.event().name("progress")
                        .data(GenerationProgress.error(e.getMessage() == null ? "生成失败" : e.getMessage())));
                } catch (IOException ignored) {
                }
                emitter.completeWithError(e);
            }
        }, "generate-stream");
        thread.setDaemon(true);
        thread.start();
        return emitter;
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
}