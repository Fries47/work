package com.example.maintenance.controller;

import com.example.maintenance.common.PageResult;
import com.example.maintenance.common.Result;
import com.example.maintenance.dto.AssignPermissionsRequest;
import com.example.maintenance.dto.RoleSaveRequest;
import com.example.maintenance.service.SysRoleService;
import com.example.maintenance.vo.OptionVO;
import com.example.maintenance.vo.RoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "角色管理")
@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
public class RoleController {

    private final SysRoleService sysRoleService;

    @Operation(summary = "分页查询角色")
    @GetMapping
    @PreAuthorize("hasAuthority('role:list')")
    public Result<PageResult<RoleVO>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        return Result.success(sysRoleService.page(keyword, current, size));
    }

    @Operation(summary = "角色下拉选项（分配角色用）")
    @GetMapping("/options")
    @PreAuthorize("hasAuthority('role:list') or hasAuthority('user:list')")
    public Result<List<OptionVO>> options() {
        return Result.success(sysRoleService.listOptions());
    }

    @Operation(summary = "角色详情（含已分配权限ID）")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('role:list')")
    public Result<RoleVO> getById(@PathVariable Long id) {
        return Result.success(sysRoleService.getById(id));
    }

    @Operation(summary = "新增角色")
    @PostMapping
    @PreAuthorize("hasAuthority('role:create')")
    public Result<Void> create(@Valid @RequestBody RoleSaveRequest request) {
        sysRoleService.create(request);
        return Result.success();
    }

    @Operation(summary = "修改角色")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('role:update')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RoleSaveRequest request) {
        sysRoleService.update(id, request);
        return Result.success();
    }

    @Operation(summary = "删除角色")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('role:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        sysRoleService.delete(id);
        return Result.success();
    }

    @Operation(summary = "分配权限（修改后用户重新请求即生效）")
    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasAuthority('role:assign-permission')")
    public Result<Void> assignPermissions(@PathVariable Long id,
                                          @Valid @RequestBody AssignPermissionsRequest request) {
        sysRoleService.assignPermissions(id, request);
        return Result.success();
    }
}
