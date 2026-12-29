package com.example.maintenance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Token 黑名单：退出登录时写入，旧 Token 再访问时被拒绝（返回 401）
 */
@Data
@TableName("sys_token_blacklist")
public class SysTokenBlacklist implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String token;
    private Long userId;
    private LocalDateTime expireTime;
    private LocalDateTime createdAt;
}
