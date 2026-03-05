package com.taskcenter.domain.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskcenter.domain.enums.LogAction;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 任务操作日志（Neo4j 图节点）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Node("TaskLog")
public class TaskLog {
    /**
     * 主键ID
     */
    @Id
    private String id;

    /**
     * 任务ID（业务主键）
     */
    @Property("taskId")
    private String taskId;

    /**
     * 任务编号
     */
    @Property("taskCode")
    private String taskCode;

    /**
     * 操作人ID
     */
    @Property("operatorId")
    private String operatorId;

    /**
     * 操作人姓名
     */
    @Property("operatorName")
    private String operatorName;

    /**
     * 操作人角色
     */
    @Property("operatorRole")
    private String operatorRole;

    /**
     * 操作类型
     */
    @Property("action")
    private LogAction action;

    /**
     * 操作描述
     */
    @Property("actionDescription")
    private String actionDescription;

    /**
     * 变更内容（JSON字符串格式记录变更前后的值）
     * Neo4j 不支持直接存储 Map，需要转换为 JSON 字符串
     */
    @Property("changes")
    private String changes;

    /**
     * 操作时间
     */
    @Property("createdAt")
    private LocalDateTime createdAt;

    /**
     * 设置变更内容（将 Map 转换为 JSON 字符串）
     */
    public void setChangesFromMap(Map<String, Object> changesMap) {
        if (changesMap != null && !changesMap.isEmpty()) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                this.changes = mapper.writeValueAsString(changesMap);
            } catch (JsonProcessingException e) {
                this.changes = "{}";
            }
        } else {
            this.changes = "{}";
        }
    }

    /**
     * 创建 Builder（自定义以支持 changesFromMap）
     */
    public static TaskLogBuilder builder() {
        return new TaskLogBuilder();
    }

    /**
     * 自定义 Builder 类
     */
    public static class TaskLogBuilder {
        private TaskLog log = new TaskLog();

        public TaskLogBuilder id(String id) {
            log.id = id;
            return this;
        }

        public TaskLogBuilder taskId(String taskId) {
            log.taskId = taskId;
            return this;
        }

        public TaskLogBuilder taskCode(String taskCode) {
            log.taskCode = taskCode;
            return this;
        }

        public TaskLogBuilder operatorId(String operatorId) {
            log.operatorId = operatorId;
            return this;
        }

        public TaskLogBuilder operatorName(String operatorName) {
            log.operatorName = operatorName;
            return this;
        }

        public TaskLogBuilder operatorRole(String operatorRole) {
            log.operatorRole = operatorRole;
            return this;
        }

        public TaskLogBuilder action(LogAction action) {
            log.action = action;
            return this;
        }

        public TaskLogBuilder actionDescription(String actionDescription) {
            log.actionDescription = actionDescription;
            return this;
        }

        public TaskLogBuilder changes(String changes) {
            log.changes = changes;
            return this;
        }

        /**
         * 从 Map 设置 changes（转换为 JSON 字符串）
         */
        public TaskLogBuilder changesFromMap(Map<String, Object> changesMap) {
            log.setChangesFromMap(changesMap);
            return this;
        }

        /**
         * 从 Map 设置 changes（转换为 JSON 字符串）- 别名方法
         */
        public TaskLogBuilder setChangesFromMap(Map<String, Object> changesMap) {
            log.setChangesFromMap(changesMap);
            return this;
        }

        public TaskLogBuilder createdAt(LocalDateTime createdAt) {
            log.createdAt = createdAt;
            return this;
        }

        public TaskLog build() {
            return log;
        }
    }
}
