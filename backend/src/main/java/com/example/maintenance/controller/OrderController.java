package com.example.maintenance.controller;

import com.example.maintenance.common.PageResult;
import com.example.maintenance.common.Result;
import com.example.maintenance.dto.OrderAssignRequest;
import com.example.maintenance.dto.OrderCreateRequest;
import com.example.maintenance.dto.OrderRejectRequest;
import com.example.maintenance.service.MaintenanceOrderService;
import com.example.maintenance.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "维修工单管理")
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final MaintenanceOrderService orderService;

    @Operation(summary = "分页查询工单（支持标题搜索、状态/设备筛选）")
    @GetMapping
    @PreAuthorize("hasAuthority('order:list')")
    public Result<PageResult<OrderVO>> page(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long deviceId,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        return Result.success(orderService.page(title, status, deviceId, false, current, size));
    }

    @Operation(summary = "我的工单（仅当前用户报修或被指派的）")
    @GetMapping("/mine")
    @PreAuthorize("hasAuthority('order:mine')")
    public Result<PageResult<OrderVO>> mine(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        return Result.success(orderService.page(title, status, null, true, current, size));
    }

    @Operation(summary = "工单详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('order:list')")
    public Result<OrderVO> getById(@PathVariable Long id) {
        return Result.success(orderService.getById(id));
    }

    @Operation(summary = "提交报修工单（创建，状态为待派单）")
    @PostMapping
    @PreAuthorize("hasAuthority('order:create')")
    public Result<Long> create(@Valid @RequestBody OrderCreateRequest request) {
        return Result.success(orderService.create(request));
    }

    @Operation(summary = "修改工单（仅本人或管理员/主管）")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('order:update')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody OrderCreateRequest request) {
        orderService.update(id, request);
        return Result.success();
    }

    @Operation(summary = "删除工单（仅本人或管理员/主管）")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('order:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        orderService.delete(id);
        return Result.success();
    }

    @Operation(summary = "派单（pending/rejected → assigned，需主管/管理员）")
    @PutMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('order:assign')")
    public Result<Void> assign(@PathVariable Long id, @Valid @RequestBody OrderAssignRequest request) {
        orderService.assign(id, request);
        return Result.success();
    }

    @Operation(summary = "完成工单（assigned → completed，需被指派人/主管/管理员）")
    @PutMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('order:complete')")
    public Result<Void> complete(@PathVariable Long id) {
        orderService.complete(id);
        return Result.success();
    }

    @Operation(summary = "驳回工单（pending → rejected，需主管/管理员）")
    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('order:reject')")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody OrderRejectRequest request) {
        orderService.reject(id, request);
        return Result.success();
    }
}
