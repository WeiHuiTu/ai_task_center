package com.taskcenter.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 组织架构图数据DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationChartData {
    /**
     * 用户节点列表
     */
    private List<UserNode> nodes;

    /**
     * 管理关系列表
     */
    private List<ManagementLink> links;

    /**
     * 用户节点
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserNode {
        /**
         * 用户ID
         */
        private String id;

        /**
         * 用户名
         */
        private String name;

        /**
         * 角色
         */
        private String role;

        /**
         * 层级
         */
        private Integer level;

        /**
         * 技能列表
         */
        private List<String> capabilities;
    }

    /**
     * 管理关系
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ManagementLink {
        /**
         * 上级用户ID
         */
        private String source;

        /**
         * 下级用户ID
         */
        private String target;
    }
}
