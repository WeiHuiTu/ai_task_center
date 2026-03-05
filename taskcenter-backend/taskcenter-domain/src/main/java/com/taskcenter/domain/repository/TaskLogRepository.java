package com.taskcenter.domain.repository;

import com.taskcenter.domain.model.TaskLog;
import org.springframework.data.neo4j.repository.Neo4jRepository;

import java.util.List;

/**
 * 任务操作日志仓储接口
 */
public interface TaskLogRepository extends Neo4jRepository<TaskLog, String> {
    /**
     * 根据任务ID查询日志（按时间倒序）
     */
    List<TaskLog> findByTaskIdOrderByCreatedAtDesc(String taskId);
}
