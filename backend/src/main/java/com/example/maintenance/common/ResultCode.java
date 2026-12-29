package com.example.maintenance.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一返回码
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),

    // 认证授权
    UNAUTHORIZED(401, "未登录或登录已过期，请重新登录"),
    FORBIDDEN(403, "没有权限访问该资源"),
    LOGIN_FAILED(401, "用户名或密码错误"),
    ACCOUNT_DISABLED(403, "账号已被禁用"),

    // 参数校验
    VALIDATE_FAILED(400, "参数校验失败"),

    // 业务错误
    DATA_NOT_FOUND(404, "数据不存在"),
    DATA_EXISTS(409, "数据已存在"),
    ILLEGAL_STATE_TRANSITION(422, "非法的状态流转"),
    NO_PERMISSION_TO_OPERATE(403, "无权操作他人数据");

    private final Integer code;
    private final String message;
}
