package com.taskcenter.domain.repository;

import com.taskcenter.domain.model.Task;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;

import java.util.List;
import java.util.Optional;

/**
 * 任务仓储接口
 *
 * 注意：所有查询方法必须基于业务 ID（taskId），而不是 Neo4j 内部 ID
 */
public interface TaskRepository extends Neo4jRepository<Task, Long> {

    // ==================== 基于业务 ID 的查询 ====================

    /**
     * 根据业务 ID 查询任务
     */
    Optional<Task> findByTaskId(String taskId);

    /**
     * 检查业务 ID 是否存在
     */
    boolean existsByTaskId(String taskId);

    // ==================== 基于业务编号的查询 ====================

    /**
     * 根据任务编号查询
     */
    Optional<Task> findByTaskCode(String taskCode);

    /**
     * 检查任务编号是否存在
     */
    boolean existsByTaskCode(String taskCode);

    // ==================== 基于业务字段的查询 ====================

    /**
     * 根据当前执行人查询任务（使用业务 ID）
     */
    List<Task> findByCurrentAssignee(String assigneeId);

    /**
     * 根据状态查询任务
     */
    List<Task> findByStatus(com.taskcenter.domain.enums.TaskStatus status);

    /**
     * 根据创建人查询任务（使用业务 ID）
     */
    List<Task> findByCreatedBy(String createdBy);

    // ==================== 父子关系查询（使用业务 ID）====================

    /**
     * 根据父任务ID查询子任务（使用业务 ID）
     */
    @Query("MATCH (parent:Task)-[:PARENT_OF]->(child:Task) WHERE parent.taskId = $parentId RETURN child ORDER BY child.createdAt")
    List<Task> findByParentId(String parentId);

    /**
     * 查询任务树（查询所有子孙节点，使用业务 ID）
     * 使用 CALL 的方式避免返回路径信息
     */
    @Query("MATCH (root:Task)-[:PARENT_OF*0..]->(descendant:Task) WHERE root.taskId = $rootTaskId AND descendant.taskId <> root.taskId RETURN DISTINCT descendant ORDER BY descendant.createdAt")
    List<Task> findTaskTree(String rootTaskId);

    // ==================== 根任务查询 ====================

    /**
     * 查询根任务列表（没有父任务的任务）
     */
    @Query("MATCH (t:Task) WHERE NOT (t)<-[:PARENT_OF]-(:Task) RETURN t ORDER BY t.createdAt DESC")
    List<Task> findRootTasks();

    // ==================== 统计查询 ====================

    /**
     * 根据状态统计任务数量
     */
    long countByStatus(com.taskcenter.domain.enums.TaskStatus status);
}
