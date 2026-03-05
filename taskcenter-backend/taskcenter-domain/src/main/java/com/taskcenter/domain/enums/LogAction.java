package com.taskcenter.domain.enums;

import lombok.Getter;

/**
 * 操作日志动作枚举
 */
@Getter
public enum LogAction {
    /**
     * 创建任务
     */
    CREATE("创建任务"),

    /**
     * 拆解任务
     */
    SPLIT("拆解任务"),

    /**
     * 分配任务
     */
    ASSIGN("分配任务"),

    /**
     * 上报进度
     */
    REPORT("上报进度"),

    /**
     * 交接任务
     */
    TRANSFER("交接任务"),

    /**
     * 更新状态
     */
    UPDATE_STATUS("更新状态"),

    /**
     * 取消任务
     */
    CANCEL("取消任务");

    private final String description;

    LogAction(String description) {
        this.description = description;
    }
}
