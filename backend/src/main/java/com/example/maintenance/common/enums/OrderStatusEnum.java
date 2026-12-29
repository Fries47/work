package com.example.maintenance.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 维修工单状态
 * 流转规则（后端强制校验）：
 *   pending(待派单) --派单--> assigned(已派单维修中)
 *   pending(待派单) --驳回--> rejected(已驳回)
 *   assigned(已派单) --完成--> completed(已完成)
 *   rejected(已驳回) --重新提交--> pending(待派单)
 *   completed 为终态
 */
@Getter
@AllArgsConstructor
public enum OrderStatusEnum {

    PENDING("pending", "待派单"),
    ASSIGNED("assigned", "已派单维修中"),
    COMPLETED("completed", "已完成"),
    REJECTED("rejected", "已驳回");

    private final String code;
    private final String desc;

    public static OrderStatusEnum of(String code) {
        for (OrderStatusEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("未知工单状态: " + code);
    }
}
