package com.taskcenter.domain.repository;

import com.taskcenter.domain.model.TaskProgress;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;

import java.util.List;

/**
 * 任务进度记录仓储接口
 */
public interface TaskProgressRepository extends Neo4jRepository<TaskProgress, String> {

    /**
     * 根据任务ID查询进度记录（按时间倒序）
     */
    List<TaskProgress> findByTaskIdOrderByReportedAtDesc(String taskId);

    /**
     * 查询任务最新的进度记录
     */
    @Query("MATCH (tp:TaskProgress) WHERE tp.taskId = $taskId RETURN tp ORDER BY tp.reportedAt DESC LIMIT 1")
    TaskProgress findLatestByTaskId(String taskId);
}
