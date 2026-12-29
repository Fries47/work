package com.example.maintenance.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备视图对象
 */
@Data
public class DeviceVO {
    private Long id;
    private String deviceCode;
    private String deviceName;
    private String deviceType;
    private String deviceModel;
    private String manufacturer;
    private String workshop;
    private String location;
    private String status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
