package com.example.maintenance.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单详情（含设备、报修人、维修人名称）
 */
@Data
public class OrderVO {
    private Long id;
    private String orderCode;
    private String title;
    private String description;
    private Long deviceId;
    private Long reporterId;
    private Long assigneeId;
    private String priority;
    private String status;
    private String rejectReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    // 关联字段
    private String deviceName;
    private String deviceCode;
    private String reporterName;
    private String assigneeName;
}
