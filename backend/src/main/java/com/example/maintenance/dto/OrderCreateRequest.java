package com.example.maintenance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderCreateRequest {

    @NotBlank(message = "工单标题不能为空")
    private String title;

    private String description;

    @NotNull(message = "设备ID不能为空")
    private Long deviceId;

    private String priority;
}
