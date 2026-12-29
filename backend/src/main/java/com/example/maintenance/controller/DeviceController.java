package com.example.maintenance.controller;

import com.example.maintenance.common.PageResult;
import com.example.maintenance.common.Result;
import com.example.maintenance.dto.DeviceSaveRequest;
import com.example.maintenance.service.DeviceService;
import com.example.maintenance.vo.DeviceVO;
import com.example.maintenance.vo.OptionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "设备管理")
@RestController
@RequestMapping("/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @Operation(summary = "分页查询设备（支持关键字、状态筛选）")
    @GetMapping
    @PreAuthorize("hasAuthority('device:list')")
    public Result<PageResult<DeviceVO>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        return Result.success(deviceService.page(keyword, status, current, size));
    }

    @Operation(summary = "设备下拉选项")
    @GetMapping("/options")
    @PreAuthorize("hasAuthority('device:list')")
    public Result<List<OptionVO>> options() {
        return Result.success(deviceService.listOptions());
    }

    @Operation(summary = "设备详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('device:list')")
    public Result<DeviceVO> getById(@PathVariable Long id) {
        return Result.success(deviceService.getById(id));
    }

    @Operation(summary = "新增设备")
    @PostMapping
    @PreAuthorize("hasAuthority('device:create')")
    public Result<Void> create(@Valid @RequestBody DeviceSaveRequest request) {
        deviceService.create(request);
        return Result.success();
    }

    @Operation(summary = "修改设备")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('device:update')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody DeviceSaveRequest request) {
        deviceService.update(id, request);
        return Result.success();
    }

    @Operation(summary = "删除设备")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('device:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return Result.success();
    }
}
