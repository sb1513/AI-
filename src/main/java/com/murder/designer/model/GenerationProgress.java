package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 生成过程进度事件，通过 SSE 推送给前端。
 * <p>
 * type 取值：
 * <ul>
 *   <li>progress：生成步骤推进，携带 step（阶段标识）与 message（中文说明）</li>
 *   <li>done：生成完成，携带完整 pkg</li>
 *   <li>error：生成失败，携带 message</li>
 * </ul>
 * </p>
 */
public record GenerationProgress(
    @JsonProperty("type") String type,
    @JsonProperty("step") String step,
    @JsonProperty("message") String message,
    @JsonProperty("pkg") ScriptPackage pkg
) {
    public static GenerationProgress progress(String step, String message) {
        return new GenerationProgress("progress", step, message, null);
    }

    public static GenerationProgress done(ScriptPackage pkg) {
        return new GenerationProgress("done", null, null, pkg);
    }

    public static GenerationProgress error(String message) {
        return new GenerationProgress("error", null, message, null);
    }
}