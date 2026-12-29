package com.example.maintenance.vo;

import lombok.Data;

/**
 * 登录成功返回
 */
@Data
public class LoginVO {
    private String token;
    private String tokenType = "Bearer";
    private Long expiresIn;
    private UserInfoVO userInfo;
}
