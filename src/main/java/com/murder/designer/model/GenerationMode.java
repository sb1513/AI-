package com.murder.designer.model;

/**
 * 生成模式：纯大模型 或 大模型+小模型协同。
 */
public enum GenerationMode {
    /** 仅使用大模型生成，不经过小模型检测修复 */
    LLM_ONLY,
    /** 大模型生成 + 小模型检测修复协同 */
    LLM_SMALL_COOP
}
