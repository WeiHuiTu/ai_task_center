package com.taskcenter.domain.enums;

import lombok.Getter;

/**
 * 执行模式枚举
 */
@Getter
public enum ExecutionMode {
    /**
     * 并行 - 子任务可同时执行
     */
    PARALLEL("并行", "子任务可同时执行"),

    /**
     * 串行 - 子任务按顺序执行
     */
    SERIAL("串行", "子任务按顺序执行");

    private final String name;
    private final String description;

    ExecutionMode(String name, String description) {
        this.name = name;
        this.description = description;
    }
}
