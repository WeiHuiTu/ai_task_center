package com.taskcenter.domain.enums;

import lombok.Getter;

/**
 * 用户角色枚举
 */
@Getter
public enum UserRole {
    /**
     * 老板 - 创建和管理大任务
     */
    Boss("老板", "创建和管理大任务"),

    /**
     * 经理 - 拆解任务、调度工人
     */
    Manager("经理", "拆解任务、调度工人"),

    /**
     * 工人 - 执行任务并上报进度
     */
    Worker("工人", "执行任务并上报进度");

    private final String name;
    private final String description;

    UserRole(String name, String description) {
        this.name = name;
        this.description = description;
    }
}
