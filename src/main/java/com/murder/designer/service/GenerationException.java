package com.murder.designer.service;

import com.murder.designer.model.ScriptPackage;

/**
 * 生成过程中发生的异常，携带已完成的部分剧本包（草稿）。
 * <p>
 * 当生成流程中途失败时（如 LLM 调用超时、JSON 解析失败等），
 * 前面已成功生成的模块（角色/真相/时间线等）不会丢失，
 * 而是组装成部分 ScriptPackage 通过此异常传递给控制器层保存。
 * </p>
 */
public class GenerationException extends RuntimeException {

    private final ScriptPackage partialPkg;

    /**
     * @param message   错误描述
     * @param partialPkg 已完成的部分剧本包（可为 null 表示无任何已完成内容）
     * @param cause     原始异常
     */
    public GenerationException(String message, ScriptPackage partialPkg, Throwable cause) {
        super(message, cause);
        this.partialPkg = partialPkg;
    }

    /** 获取已完成的部分剧本包，可能为 null。 */
    public ScriptPackage getPartialPkg() {
        return partialPkg;
    }
}
