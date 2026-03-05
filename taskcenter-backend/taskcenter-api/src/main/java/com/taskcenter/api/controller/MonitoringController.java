package com.taskcenter.api.controller;

import com.taskcenter.domain.enums.TaskStatus;
import com.taskcenter.domain.enums.UserRole;
import com.taskcenter.domain.repository.TaskRepository;
import com.taskcenter.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 监控端点控制器
 * 提供业务指标和系统状态信息
 */
@Slf4j
@RestController
@RequestMapping("/api/monitoring")
@RequiredArgsConstructor
public class MonitoringController {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    /**
     * 获取系统概览信息
     */
    @GetMapping("/overview")
    public Map<String, Object> getSystemOverview() {
        Map<String, Object> overview = new HashMap<>();

        try {
            // 任务统计
            long totalTasks = taskRepository.count();
            long draftTasks = taskRepository.countByStatus(TaskStatus.DRAFT);
            long pendingTasks = taskRepository.countByStatus(TaskStatus.PENDING);
            long readyToAssignTasks = taskRepository.countByStatus(TaskStatus.READY_TO_ASSIGN);
            long inProgressTasks = taskRepository.countByStatus(TaskStatus.IN_PROGRESS);
            long partiallyCompletedTasks = taskRepository.countByStatus(TaskStatus.PARTIALLY_COMPLETED);
            long completedTasks = taskRepository.countByStatus(TaskStatus.COMPLETED);
            long failedTasks = taskRepository.countByStatus(TaskStatus.FAILED);
            long cancelledTasks = taskRepository.countByStatus(TaskStatus.CANCELLED);

            Map<String, Object> taskStats = new HashMap<>();
            taskStats.put("total", totalTasks);
            taskStats.put("draft", draftTasks);
            taskStats.put("pending", pendingTasks);
            taskStats.put("readyToAssign", readyToAssignTasks);
            taskStats.put("inProgress", inProgressTasks);
            taskStats.put("partiallyCompleted", partiallyCompletedTasks);
            taskStats.put("completed", completedTasks);
            taskStats.put("failed", failedTasks);
            taskStats.put("cancelled", cancelledTasks);
            taskStats.put("completionRate", totalTasks > 0 ? (completedTasks * 100.0 / totalTasks) : 0.0);
            overview.put("tasks", taskStats);

            // 用户统计
            long totalUsers = userRepository.count();
            long bossUsers = userRepository.countByRole(UserRole.Boss);
            long managerUsers = userRepository.countByRole(UserRole.Manager);
            long workerUsers = userRepository.countByRole(UserRole.Worker);

            Map<String, Object> userStats = new HashMap<>();
            userStats.put("total", totalUsers);
            userStats.put("boss", bossUsers);
            userStats.put("manager", managerUsers);
            userStats.put("worker", workerUsers);
            overview.put("users", userStats);

            // 系统信息
            Map<String, Object> systemInfo = new HashMap<>();
            systemInfo.put("timestamp", LocalDateTime.now());
            systemInfo.put("status", "operational");
            overview.put("system", systemInfo);

            log.debug("系统概览查询成功");
        } catch (Exception e) {
            log.error("获取系统概览失败", e);
            overview.put("error", e.getMessage());
        }

        return overview;
    }

    /**
     * 获取任务状态分布
     */
    @GetMapping("/tasks/status-distribution")
    public Map<String, Object> getTaskStatusDistribution() {
        Map<String, Object> distribution = new HashMap<>();

        try {
            Map<TaskStatus, Long> statusCount = new HashMap<>();
            for (TaskStatus status : TaskStatus.values()) {
                long count = taskRepository.countByStatus(status);
                statusCount.put(status, count);
            }

            distribution.put("statusCounts", statusCount);
            distribution.put("timestamp", LocalDateTime.now());
            distribution.put("totalTasks", taskRepository.count());
        } catch (Exception e) {
            log.error("获取任务状态分布失败", e);
            distribution.put("error", e.getMessage());
        }

        return distribution;
    }

    /**
     * 获取用户角色分布
     */
    @GetMapping("/users/role-distribution")
    public Map<String, Object> getUserRoleDistribution() {
        Map<String, Object> distribution = new HashMap<>();

        try {
            Map<UserRole, Long> roleCount = new HashMap<>();
            for (UserRole role : UserRole.values()) {
                long count = userRepository.countByRole(role);
                roleCount.put(role, count);
            }

            distribution.put("roleCounts", roleCount);
            distribution.put("timestamp", LocalDateTime.now());
            distribution.put("totalUsers", userRepository.count());
        } catch (Exception e) {
            log.error("获取用户角色分布失败", e);
            distribution.put("error", e.getMessage());
        }

        return distribution;
    }

    /**
     * 获取最近活跃任务
     */
    @GetMapping("/tasks/recent-active")
    public Map<String, Object> getRecentActiveTasks() {
        Map<String, Object> result = new HashMap<>();

        try {
            // 获取最近更新的任务（最近10个）
            long recentTasksCount = taskRepository.count();
            result.put("totalTasks", recentTasksCount);

            // 获取活跃任务数量
            long activeTasks = taskRepository.countByStatus(TaskStatus.IN_PROGRESS);
            result.put("activeTasks", activeTasks);

            result.put("timestamp", LocalDateTime.now());
        } catch (Exception e) {
            log.error("获取最近活跃任务失败", e);
            result.put("error", e.getMessage());
        }

        return result;
    }

    /**
     * 系统健康检查（业务层面）
     */
    @GetMapping("/health")
    public Map<String, Object> getBusinessHealth() {
        Map<String, Object> health = new HashMap<>();

        try {
            boolean isHealthy = true;
            Map<String, String> checks = new HashMap<>();

            // 检查数据库连接
            try {
                long taskCount = taskRepository.count();
                checks.put("database", "UP");
                checks.put("databaseInfo", "Connected, tasks: " + taskCount);
            } catch (Exception e) {
                isHealthy = false;
                checks.put("database", "DOWN");
                checks.put("databaseError", e.getMessage());
            }

            // 检查是否有卡住的任务
            try {
                long stuckTasks = taskRepository.countByStatus(TaskStatus.IN_PROGRESS);
                checks.put("stuckTasksCheck", stuckTasks > 100 ? "WARNING" : "OK");
                checks.put("inProgressTasks", String.valueOf(stuckTasks));
            } catch (Exception e) {
                checks.put("stuckTasksCheck", "ERROR");
                checks.put("stuckTasksError", e.getMessage());
            }

            health.put("status", isHealthy ? "UP" : "DOWN");
            health.put("checks", checks);
            health.put("timestamp", LocalDateTime.now());
        } catch (Exception e) {
            log.error("获取业务健康状态失败", e);
            health.put("status", "DOWN");
            health.put("error", e.getMessage());
        }

        return health;
    }
}
