package com.murder.designer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.murder.designer.model.ComparisonReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * 对比实验报告持久化服务：将 ComparisonReport 以 JSON 格式保存到 data/comparisons/ 目录。
 * <p>
 * 文件名：{id}.json
 * </p>
 */
@Service
public class ComparisonStorageService {

    private static final Logger log = LoggerFactory.getLogger(ComparisonStorageService.class);

    private final Path storageDir;
    private final ObjectMapper objectMapper;

    public ComparisonStorageService() {
        this.storageDir = Paths.get("data", "comparisons");
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        ensureDirectory();
    }

    private void ensureDirectory() {
        try {
            Files.createDirectories(storageDir);
            log.info("对比报告存储目录: {}", storageDir.toAbsolutePath());
        } catch (IOException e) {
            log.error("无法创建对比报告存储目录: {}", storageDir, e);
        }
    }

    /** 保存对比报告到文件 */
    public ComparisonReport save(ComparisonReport report) {
        Path file = storageDir.resolve(report.id() + ".json");
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), report);
            log.info("对比报告已保存: {}", report.id());
        } catch (IOException e) {
            log.error("保存对比报告失败: {}", report.id(), e);
        }
        return report;
    }

    /** 按 ID 加载对比报告 */
    public Optional<ComparisonReport> load(String id) {
        Path file = storageDir.resolve(id + ".json");
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(file.toFile(), ComparisonReport.class));
        } catch (IOException e) {
            log.error("加载对比报告失败: {}", id, e);
            return Optional.empty();
        }
    }

    /** 列出所有已保存的对比报告（按时间倒序） */
    public List<ComparisonReport> listAll() {
        if (!Files.exists(storageDir)) {
            return List.of();
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(storageDir, "*.json")) {
            List<ComparisonReport> result = new ArrayList<>();
            for (Path file : stream) {
                try {
                    result.add(objectMapper.readValue(file.toFile(), ComparisonReport.class));
                } catch (IOException e) {
                    log.warn("跳过损坏的对比报告文件: {}", file.getFileName(), e);
                }
            }
            result.sort(Comparator.comparing(ComparisonReport::timestamp).reversed());
            return result;
        } catch (IOException e) {
            log.error("列出对比报告失败", e);
            return List.of();
        }
    }

    /** 删除对比报告 */
    public boolean delete(String id) {
        Path file = storageDir.resolve(id + ".json");
        try {
            boolean deleted = Files.deleteIfExists(file);
            if (deleted) {
                log.info("对比报告已删除: {}", id);
            }
            return deleted;
        } catch (IOException e) {
            log.error("删除对比报告失败: {}", id, e);
            return false;
        }
    }
}