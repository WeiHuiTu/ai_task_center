package com.taskcenter.api.controller;

import com.taskcenter.api.dto.UserDTO;
import com.taskcenter.common.response.Result;
import com.taskcenter.domain.enums.UserRole;
import com.taskcenter.domain.model.User;
import com.taskcenter.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户管理API
 *
 * 注意：所有 API 接口使用业务 ID（userId），禁止使用 Neo4j 内部 ID
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class UserController {

    private final UserService userService;

    /**
     * 创建用户
     */
    @PostMapping("/create")
    public Result<UserDTO> createUser(@RequestParam String username,
                                       @RequestParam String password,
                                       @RequestParam UserRole role) {
        User user = userService.createUser(username, password, role, null);
        return Result.success(toDTO(user));
    }

    /**
     * 查询所有用户
     */
    @GetMapping("/all")
    public Result<List<UserDTO>> getAllUsers() {
        List<User> users = userService.getAllUsers();
        return Result.success(users.stream().map(this::toDTO).collect(Collectors.toList()));
    }

    /**
     * 根据业务ID查询用户
     */
    @GetMapping("/get")
    public Result<UserDTO> getUser(@RequestParam String userId) {
        User user = userService.getUserById(userId);
        return Result.success(toDTO(user));
    }

    /**
     * 根据用户ID查询
     */
    @GetMapping("/by-user-id")
    public Result<UserDTO> getUserByUserId(@RequestParam String userId) {
        User user = userService.getUserByUserId(userId);
        return Result.success(toDTO(user));
    }

    /**
     * 根据角色查询用户
     */
    @GetMapping("/by-role")
    public Result<List<UserDTO>> getUsersByRole(@RequestParam UserRole role) {
        List<User> users = userService.getUsersByRole(role);
        return Result.success(users.stream().map(this::toDTO).collect(Collectors.toList()));
    }

    /**
     * 切换角色（模拟登录）
     */
    @PostMapping("/switch-role")
    public Result<UserDTO> switchRole(@RequestParam String userId) {
        User user = userService.switchRole(userId);
        return Result.success(toDTO(user));
    }

    /**
     * 获取组织架构图数据
     */
    @GetMapping("/chart/organization")
    public Result<java.util.Map<String, Object>> getOrganizationChartData() {
        java.util.Map<String, Object> data = userService.getOrganizationChartData();
        return Result.success(data);
    }

    /**
     * 转换为DTO（使用业务ID）
     */
    private UserDTO toDTO(User user) {
        return UserDTO.builder()
                .userId(user.getUserId())                  // 业务主键（雪花算法）
                .username(user.getUsername())
                .role(user.getRole())
                .level(user.getLevel())
                .capabilities(user.getCapabilities())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
