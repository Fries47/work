package com.example.maintenance.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeviceSaveRequest {

    @NotBlank(message = "设备编码不能为空")
    private String deviceCode;

    @NotBlank(message = "设备名称不能为空")
    private String deviceName;

    private String deviceType;
    private String deviceModel;
    private String manufacturer;
    private String workshop;
    private String location;
    private String status;
    private String remark;
}
