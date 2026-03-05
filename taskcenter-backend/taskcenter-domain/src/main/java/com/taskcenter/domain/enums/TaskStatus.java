package com.taskcenter.domain.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/**
 * 任务状态枚举
 */
@Getter
public enum TaskStatus {
    /**
     * 草稿 - 初始状态，刚创建未发布
     */
    DRAFT("草稿"),

    /**
     * 待分配 - 已拆解，等待分配
     */
    PENDING("待分配"),

    /**
     * 准备就绪 - 子任务已就绪（别名，兼容数据库中的 READY）
     */
    READY("准备就绪"),

    /**
     * 准备分配 - 子任务已就绪
     */
    READY_TO_ASSIGN("准备分配"),

    /**
     * 进行中 - 任务正在执行
     */
    IN_PROGRESS("进行中"),

    /**
     * 部分完成 - 有子任务已完成
     */
    PARTIALLY_COMPLETED("部分完成"),

    /**
     * 已完成 - 任务完成
     */
    COMPLETED("已完成"),

    /**
     * 已失败 - 任务失败
     */
    FAILED("已失败"),

    /**
     * 已取消 - 任务取消
     */
    CANCELLED("已取消");

    private final String description;

    TaskStatus(String description) {
        this.description = description;
    }

    /**
     * 获取允许的状态转换
     */
    public static Set<TaskStatus> getAllowedTransitions(TaskStatus currentStatus) {
        switch (currentStatus) {
            case DRAFT:
                return EnumSet.of(PENDING, READY, CANCELLED);
            case PENDING:
                return EnumSet.of(READY, IN_PROGRESS, CANCELLED);
            case READY:
                return EnumSet.of(IN_PROGRESS, CANCELLED);
            case READY_TO_ASSIGN:
                return EnumSet.of(IN_PROGRESS, CANCELLED);
            case IN_PROGRESS:
                return EnumSet.of(PARTIALLY_COMPLETED, COMPLETED, FAILED, CANCELLED);
            case PARTIALLY_COMPLETED:
                return EnumSet.of(IN_PROGRESS, COMPLETED, FAILED, CANCELLED);
            case COMPLETED:
            case FAILED:
            case CANCELLED:
                return EnumSet.noneOf(TaskStatus.class); // 终态，不可转换
            default:
                return EnumSet.noneOf(TaskStatus.class);
        }
    }

    /**
     * 检查状态转换是否合法
     */
    public static boolean canTransition(TaskStatus from, TaskStatus to) {
        return getAllowedTransitions(from).contains(to);
    }

    /**
     * 是否为终态
     */
    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED || this == CANCELLED;
    }
}
