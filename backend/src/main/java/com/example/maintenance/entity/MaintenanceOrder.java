package com.example.maintenance.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 维修工单表（业务实体2，与设备一对多）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("maintenance_order")
public class MaintenanceOrder extends BaseEntity {

    private String orderCode;
    private String title;
    private String description;
    private Long deviceId;
    private Long reporterId;
    private Long assigneeId;
    /** low / normal / high / urgent */
    private String priority;
    /** pending / assigned / completed / rejected */
    private String status;
    private String rejectReason;

    @TableLogic
    private Integer deleted;
}
