package com.example.maintenance.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    private String username;

    /** 密码（BCrypt 哈希），任何接口都不得返回 */
    @JsonIgnore
    private String password;

    private String nickname;
    private String email;
    private String phone;

    /** 状态：0禁用 1启用 */
    private Integer status;

    @TableLogic
    private Integer deleted;
}
