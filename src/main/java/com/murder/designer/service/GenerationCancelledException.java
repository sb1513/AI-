package com.murder.designer.service;

/**
 * 用户主动中止生成时抛出，以便 OrchestratorService 优雅终止而非抛 RuntimeException。
 */
public class GenerationCancelledException extends RuntimeException {
    public GenerationCancelledException() {
        super("用户终止了生成");
    }
}