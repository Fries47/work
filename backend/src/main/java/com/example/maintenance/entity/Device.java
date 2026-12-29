package com.example.maintenance.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 设备档案表（业务实体1）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("device")
public class Device extends BaseEntity {

    private String deviceCode;
    private String deviceName;
    private String deviceType;
    private String deviceModel;
    private String manufacturer;
    private String workshop;
    private String location;
    /** normal正常 / maintain维修中 / stop停用 */
    private String status;
    private String remark;

    @TableLogic
    private Integer deleted;
}
