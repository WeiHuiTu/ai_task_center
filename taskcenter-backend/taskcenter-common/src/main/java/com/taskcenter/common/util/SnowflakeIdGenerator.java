package com.taskcenter.common.util;

/**
 * 雪花算法 ID 生成器
 *
 * 雪花算法生成 64 位长整型 ID，结构如下：
 * - 1 位符号位（始终为 0）
 * - 41 位时间戳（毫秒级，可以使用 69 年）
 * - 10 位机器 ID（支持 1024 台机器）
 * - 12 位序列号（每毫秒每台机器可生成 4096 个 ID）
 *
 * 使用单例模式，线程安全
 */
public class SnowflakeIdGenerator {
    // ==================== 初始化参数 ====================

    /**
     * 起始时间戳（2024-01-01 00:00:00）
     * 可使用到 2093 年
     */
    private static final long EPOCH = 1704067200000L;

    /**
     * 机器 ID 位数
     */
    private static final long WORKER_ID_BITS = 10L;

    /**
     * 序列号位数
     */
    private static final long SEQUENCE_BITS = 12L;

    /**
     * 最大机器 ID（1023）
     */
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);

    /**
     * 最大序列号（4095）
     */
    private static final long MAX_SEQUENCE = ~(-1L << SEQUENCE_BITS);

    /**
     * 机器 ID 左移位数（12 位）
     */
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;

    /**
     * 时间戳左移位数（22 位 = 10 + 12）
     */
    private static final long TIMESTAMP_SHIFT = WORKER_ID_BITS + SEQUENCE_BITS;

    // ==================== 实例变量 ====================

    /**
     * 机器 ID（0-1023）
     * 可通过配置文件或环境变量设置，默认为 1
     */
    private final long workerId;

    /**
     * 序列号
     */
    private long sequence = 0L;

    /**
     * 上次生成 ID 的时间戳
     */
    private long lastTimestamp = -1L;

    // ==================== 单例实例 ====================

    private static volatile SnowflakeIdGenerator instance;

    private SnowflakeIdGenerator(long workerId) {
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException(
                String.format("Worker ID 必须在 0 到 %d 之间", MAX_WORKER_ID)
            );
        }
        this.workerId = workerId;
    }

    /**
     * 获取单例实例（使用默认机器 ID = 1）
     */
    public static SnowflakeIdGenerator getInstance() {
        if (instance == null) {
            synchronized (SnowflakeIdGenerator.class) {
                if (instance == null) {
                    // 从环境变量或系统属性获取机器 ID
                    long workerId = getWorkerIdFromEnv();
                    instance = new SnowflakeIdGenerator(workerId);
                }
            }
        }
        return instance;
    }

    /**
     * 获取单例实例（指定机器 ID）
     */
    public static SnowflakeIdGenerator getInstance(long workerId) {
        if (instance == null) {
            synchronized (SnowflakeIdGenerator.class) {
                if (instance == null) {
                    instance = new SnowflakeIdGenerator(workerId);
                }
            }
        }
        return instance;
    }

    /**
     * 从环境变量获取机器 ID
     * 优先级：环境变量 SNOWFLAKE_WORKER_ID > 系统属性 > 默认值 1
     */
    private static long getWorkerIdFromEnv() {
        String workerIdStr = System.getenv("SNOWFLAKE_WORKER_ID");
        if (workerIdStr == null) {
            workerIdStr = System.getProperty("snowflake.worker.id");
        }
        if (workerIdStr != null) {
            try {
                return Long.parseLong(workerIdStr);
            } catch (NumberFormatException e) {
                // 忽略，使用默认值
            }
        }
        return 1L; // 默认机器 ID
    }

    // ==================== 核心方法 ====================

    /**
     * 生成下一个 ID（线程安全）
     *
     * @return 64 位长整型 ID
     */
    public synchronized long nextId() {
        long timestamp = getCurrentTimestamp();

        // 时钟回拨检查
        if (timestamp < lastTimestamp) {
            throw new RuntimeException(
                String.format(
                    "时钟回拨检测：拒绝生成 ID。上次时间戳 = %d，当前时间戳 = %d",
                    lastTimestamp,
                    timestamp
                )
            );
        }

        // 同一毫秒内，序列号自增
        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            // 序列号溢出，等待下一毫秒
            if (sequence == 0) {
                timestamp = waitForNextMillis(lastTimestamp);
            }
        } else {
            // 新的毫秒，序列号重置为 0
            sequence = 0L;
        }

        // 更新上次时间戳
        lastTimestamp = timestamp;

        // 生成 ID
        return ((timestamp - EPOCH) << TIMESTAMP_SHIFT)
            | (workerId << WORKER_ID_SHIFT)
            | sequence;
    }

    /**
     * 生成下一个 ID（字符串格式）
     *
     * @return ID 字符串
     */
    public String nextIdAsString() {
        return String.valueOf(nextId());
    }

    // ==================== 辅助方法 ====================

    /**
     * 获取当前时间戳（毫秒）
     */
    private long getCurrentTimestamp() {
        return System.currentTimeMillis();
    }

    /**
     * 等待下一毫秒
     *
     * @param lastTimestamp 上次时间戳
     * @return 新的时间戳
     */
    private long waitForNextMillis(long lastTimestamp) {
        long timestamp = getCurrentTimestamp();
        while (timestamp <= lastTimestamp) {
            timestamp = getCurrentTimestamp();
        }
        return timestamp;
    }

    /**
     * 解析 ID，获取时间戳信息
     *
     * @param id 雪花 ID
     * @return 生成该 ID 的时间戳（毫秒）
     */
    public static long parseTimestamp(long id) {
        return ((id >> TIMESTAMP_SHIFT) + EPOCH);
    }

    /**
     * 解析 ID，获取机器 ID
     *
     * @param id 雪花 ID
     * @return 机器 ID
     */
    public static long parseWorkerId(long id) {
        return (id >> WORKER_ID_SHIFT) & MAX_WORKER_ID;
    }

    /**
     * 解析 ID，获取序列号
     *
     * @param id 雪花 ID
     * @return 序列号
     */
    public static long parseSequence(long id) {
        return id & MAX_SEQUENCE;
    }
}
