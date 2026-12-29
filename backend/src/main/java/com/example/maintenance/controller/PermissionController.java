package com.example.maintenance.controller;

import com.example.maintenance.common.Result;
import com.example.maintenance.entity.SysPermission;
import com.example.maintenance.service.SysPermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "权限管理")
@RestController
@RequestMapping("/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final SysPermissionService sysPermissionService;

    @Operation(summary = "查询全部权限（分配权限用）")
    @GetMapping
    @PreAuthorize("hasAuthority('permission:list') or hasAuthority('role:list')")
    public Result<List<SysPermission>> list() {
        return Result.success(sysPermissionService.listAll());
    }
}
