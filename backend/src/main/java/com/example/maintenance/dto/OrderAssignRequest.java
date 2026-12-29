package com.example.maintenance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderAssignRequest {

    @NotNull(message = "维修人ID不能为空")
    private Long assigneeId;
}
