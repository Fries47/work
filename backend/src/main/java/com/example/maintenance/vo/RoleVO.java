package com.example.maintenance.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色详情（含已分配的权限ID）
 */
@Data
public class RoleVO {
    private Long id;
    private String roleCode;
    private String roleName;
    private String description;
    private LocalDateTime createdAt;
    private List<Long> permissionIds;
}
