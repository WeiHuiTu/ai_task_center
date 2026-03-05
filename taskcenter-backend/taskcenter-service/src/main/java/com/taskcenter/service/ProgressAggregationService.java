package com.taskcenter.service;

import com.taskcenter.domain.enums.TaskStatus;
import com.taskcenter.domain.model.Task;
import com.taskcenter.domain.repository.TaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 进度聚合服务
 *
 * 注意：所有查询必须使用业务 ID（taskId），禁止使用 Neo4j 内部 ID
 */
@Slf4j
@Service
public class ProgressAggregationService {

    private final Neo4jClient neo4jClient;
    private final TaskRepository taskRepository;
    private final TaskStateTransitionService stateTransitionService;

    public ProgressAggregationService(Neo4jClient neo4jClient,
                                      TaskRepository taskRepository,
                                      TaskStateTransitionService stateTransitionService) {
        this.neo4jClient = neo4jClient;
        this.taskRepository = taskRepository;
        this.stateTransitionService = stateTransitionService;
    }

    /**
     * 聚合子任务进度到所有祖先任务（单次图遍历）
     *
     * @param taskId 子任务业务 ID
     */
    @Transactional
    public void aggregateProgressToParent(String taskId) {
        // 使用业务 ID 查询任务
        Task task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new IllegalArgumentException("任务不存在: " + taskId));

        // 使用单次 Cypher 查询完成所有层级的进度聚合（使用业务 ID）
        String cypher = """
            // 1. 找到任务的所有祖先（通过 PARENT_OF 关系）
            MATCH (task:Task {taskId: $taskId})
            MATCH (task)<-[:PARENT_OF*]-(ancestors:Task)

            // 2. 对每个祖先，计算其子任务的聚合进度
            WITH DISTINCT ancestors
            MATCH (ancestors)-[:PARENT_OF]->(children:Task)

            // 3. 计算聚合数据
            WITH ancestors, count(children) AS totalChildren,
                 sum(children.progressPercentage) AS totalProgress,
                 sum(CASE WHEN children.status = 'COMPLETED' THEN 1 ELSE 0 END) AS completedCount,
                 sum(CASE WHEN children.status = 'IN_PROGRESS' THEN 1 ELSE 0 END) AS inProgressCount,
                 sum(CASE WHEN children.status = 'FAILED' THEN 1 ELSE 0 END) AS failedCount

            // 4. 更新祖先任务进度
            SET ancestors.progressPercentage = toInteger(totalProgress / totalChildren),
                ancestors.completedChildCount = toInteger(completedCount),
                ancestors.totalChildCount = toInteger(totalChildren),
                ancestors.updatedAt = datetime()

            // 5. 更新状态
            WITH ancestors, failedCount, completedCount, inProgressCount, totalChildren
            SET ancestors.status = CASE
                WHEN failedCount > 0 THEN 'FAILED'
                WHEN completedCount = totalChildren AND totalChildren > 0 THEN 'COMPLETED'
                WHEN inProgressCount > 0 OR completedCount > 0 THEN 'IN_PROGRESS'
                ELSE ancestors.status
            END

            // 返回更新的任务信息
            RETURN ancestors.taskId AS taskId,
                   ancestors.taskCode AS taskCode,
                   ancestors.progressPercentage AS progressPercentage,
                   ancestors.status AS status,
                   completedCount, totalChildren
            """;

        var results = neo4jClient.query(cypher)
            .bind(taskId).to("taskId")
            .fetch()
            .all();

        // 记录日志
        for (var result : results) {
            String taskCode = (String) result.get("taskCode");
            int progress = ((Number) result.get("progressPercentage")).intValue();
            String status = (String) result.get("status");
            int completedCount = ((Number) result.get("completedCount")).intValue();
            int totalChildren = ((Number) result.get("totalChildren")).intValue();

            log.info("进度聚合：任务 {} 进度={}%, 状态={}, 子任务完成={}/{}",
                    taskCode, progress, status, completedCount, totalChildren);
        }

        log.info("进度聚合完成：任务 {}，影响了 {} 个祖先任务", task.getTaskCode(), results.size());
    }

    /**
     * 递归向上聚合进度（废弃方法，保留用于兼容性）
     *
     * @deprecated 使用单次查询的 aggregateProgressToParent 代替
     */
    @Deprecated
    public void aggregateToParentRecursive(String taskId) {
        aggregateProgressToParent(taskId);
    }
}
