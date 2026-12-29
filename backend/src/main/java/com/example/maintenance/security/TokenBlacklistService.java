package com.example.maintenance.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.maintenance.entity.SysTokenBlacklist;
import com.example.maintenance.mapper.SysTokenBlacklistMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Token 黑名单服务：退出登录时将 Token 写入黑名单，旧 Token 再访问即被拒绝（返回 401）
 */
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final SysTokenBlacklistMapper tokenBlacklistMapper;

    /**
     * 判断 Token 是否在黑名单中（且未过期）
     */
    public boolean isBlacklisted(String token) {
        Long count = tokenBlacklistMapper.selectCount(
                new LambdaQueryWrapper<SysTokenBlacklist>()
                        .eq(SysTokenBlacklist::getToken, token)
                        .gt(SysTokenBlacklist::getExpireTime, LocalDateTime.now()));
        return count != null && count > 0;
    }

    /**
     * 将 Token 加入黑名单
     */
    public void blacklist(String token, Long userId, LocalDateTime expireTime) {
        SysTokenBlacklist record = new SysTokenBlacklist();
        record.setToken(token);
        record.setUserId(userId);
        record.setExpireTime(expireTime);
        record.setCreatedAt(LocalDateTime.now());
        tokenBlacklistMapper.insert(record);
    }
}
