package com.murder.designer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.murder.designer.model.Meta;
import com.murder.designer.model.ScriptPackage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 文件系统持久化服务：将 ScriptPackage 以 JSON 格式保存到 data/scripts/ 目录。
 * <p>
 * 文件名：{scriptId}.json
 * 启动时自动创建目录（如不存在）。
 * </p>
 */
@Service
public class ScriptStorageService {

    private static final Logger log = LoggerFactory.getLogger(ScriptStorageService.class);

    private final Path storageDir;
    private final ObjectMapper objectMapper;

    public ScriptStorageService() {
        this.storageDir = Paths.get("data", "scripts");
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        ensureDirectory();
    }

    private void ensureDirectory() {
        try {
            Files.createDirectories(storageDir);
            log.info("剧本存储目录: {}", storageDir.toAbsolutePath());
        } catch (IOException e) {
            log.error("无法创建存储目录: {}", storageDir, e);
        }
    }

    /** 保存剧本到文件 */
    public void save(ScriptPackage pkg) {
        String id = pkg.meta().scriptId();
        Path file = storageDir.resolve(id + ".json");
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), pkg);
            log.info("剧本已保存: {} ({})", id, pkg.meta().title());
        } catch (IOException e) {
            log.error("保存剧本失败: {}", id, e);
        }
    }

    /** 按 ID 加载完整剧本 */
    public Optional<ScriptPackage> load(String id) {
        Path file = storageDir.resolve(id + ".json");
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            ScriptPackage pkg = objectMapper.readValue(file.toFile(), ScriptPackage.class);
            return Optional.of(pkg);
        } catch (IOException e) {
            log.error("加载剧本失败: {}", id, e);
            return Optional.empty();
        }
    }

    /** 列出所有已保存剧本的元信息（按生成时间倒序） */
    public List<Meta> listAll() {
        if (!Files.exists(storageDir)) {
            return List.of();
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(storageDir, "*.json")) {
            List<Meta> result = new ArrayList<>();
            for (Path file : stream) {
                try {
                    ScriptPackage pkg = objectMapper.readValue(file.toFile(), ScriptPackage.class);
                    result.add(pkg.meta());
                } catch (IOException e) {
                    log.warn("跳过损坏文件: {}", file.getFileName(), e);
                }
            }
            result.sort(Comparator.comparing(Meta::generatedAt).reversed());
            return result;
        } catch (IOException e) {
            log.error("列出剧本失败", e);
            return List.of();
        }
    }

    /** 删除剧本 */
    public boolean delete(String id) {
        Path file = storageDir.resolve(id + ".json");
        try {
            boolean deleted = Files.deleteIfExists(file);
            if (deleted) {
                log.info("剧本已删除: {}", id);
            }
            return deleted;
        } catch (IOException e) {
            log.error("删除剧本失败: {}", id, e);
            return false;
        }
    }
}