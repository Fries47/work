package com.example.maintenance.security;

import com.example.maintenance.common.exception.BusinessException;
import com.example.maintenance.common.ResultCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 获取当前登录用户的工具类
 */
public class SecurityUtils {

    private SecurityUtils() {
    }

    public static LoginUser getCurrentLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return loginUser;
    }

    public static Long getCurrentUserId() {
        return getCurrentLoginUser().getUserId();
    }

    public static String getCurrentUsername() {
        return getCurrentLoginUser().getUsername();
    }

    /**
     * 是否拥有某权限（用于业务层权限判断）
     */
    public static boolean hasAuthority(String authority) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(authority));
    }

    /**
     * 是否为超级管理员
     */
    public static boolean isAdmin() {
        return hasAuthority("ROLE_admin");
    }
}
