package com.taskcenter.common.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ID 生成器
 *
 * 提供：
 * 1. 雪花算法生成业务主键 ID（Long 类型，用于数据库唯一标识）
 * 2. 业务编号生成器（String 类型，用于人类可读的业务编号）
 */
public class IdGenerator {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final AtomicInteger COUNTER = new AtomicInteger(1);

    /**
     * 雪花算法生成器实例
     */
    private static final SnowflakeIdGenerator SNOWFLAKE = SnowflakeIdGenerator.getInstance();

    // ==================== 雪花算法 ID 生成（业务主键）====================

    /**
     * 生成雪花 ID（Long 类型）
     * 用于实体的业务主键，如 taskId、userId
     *
     * @return 64 位长整型 ID
     */
    public static long generateId() {
        return SNOWFLAKE.nextId();
    }

    /**
     * 生成雪花 ID（字符串格式）
     * 用于实体的业务主键，如 taskId、userId
     *
     * @return ID 字符串
     */
    public static String generateIdAsString() {
        return SNOWFLAKE.nextIdAsString();
    }

    // ==================== 业务编号生成器（人类可读）====================

    /**
     * 生成任务编号: TASK-20260228-0001
     * 用于人类可读的任务编号
     *
     * @return 任务编号字符串
     */
    public static synchronized String generateTaskCode() {
        String dateStr = LocalDateTime.now().format(DATE_FORMATTER);
        int seq = COUNTER.getAndIncrement();
        return String.format("TASK-%s-%04d", dateStr, seq);
    }

    /**
     * 生成用户编号: USER-20260228-0001
     * 用于人类可读的用户编号
     *
     * @return 用户编号字符串
     * @deprecated 使用 generateId() 或 generateIdAsString() 生成用户主键
     */
    @Deprecated
    public static String generateUserId() {
        String dateStr = LocalDateTime.now().format(DATE_FORMATTER);
        int seq = COUNTER.getAndIncrement();
        return String.format("USER-%s-%04d", dateStr, seq);
    }

    // ==================== 雪花 ID 解析工具方法 ====================

    /**
     * 解析雪花 ID，获取生成时间戳
     *
     * @param id 雪花 ID
     * @return 生成该 ID 的时间戳（毫秒）
     */
    public static long parseTimestamp(long id) {
        return SnowflakeIdGenerator.parseTimestamp(id);
    }

    /**
     * 解析雪花 ID，获取机器 ID
     *
     * @param id 雪花 ID
     * @return 机器 ID
     */
    public static long parseWorkerId(long id) {
        return SnowflakeIdGenerator.parseWorkerId(id);
    }

    /**
     * 解析雪花 ID，获取序列号
     *
     * @param id 雪花 ID
     * @return 序列号
     */
    public static long parseSequence(long id) {
        return SnowflakeIdGenerator.parseSequence(id);
    }
}
