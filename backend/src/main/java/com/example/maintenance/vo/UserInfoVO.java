package com.example.maintenance.vo;

import lombok.Data;

import java.util.List;

/**
 * 当前登录用户信息（含角色与权限列表，供前端使用）
 */
@Data
public class UserInfoVO {
    private Long id;
    private String username;
    private String nickname;
    private List<String> roles;
    private List<String> permissions;
}
