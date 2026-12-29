package com.example.maintenance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.maintenance.common.ResultCode;
import com.example.maintenance.common.exception.BusinessException;
import com.example.maintenance.dto.LoginRequest;
import com.example.maintenance.dto.RegisterRequest;
import com.example.maintenance.entity.SysUser;
import com.example.maintenance.entity.SysUserRole;
import com.example.maintenance.mapper.SysUserMapper;
import com.example.maintenance.mapper.SysUserRoleMapper;
import com.example.maintenance.security.JwtUtils;
import com.example.maintenance.security.LoginUser;
import com.example.maintenance.security.SecurityUtils;
import com.example.maintenance.security.TokenBlacklistService;
import com.example.maintenance.vo.LoginVO;
import com.example.maintenance.vo.UserInfoVO;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 认证服务：注册 / 登录 / 退出 / 当前用户信息
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    /** 新注册用户默认分配的最低权限角色ID（worker = 3） */
    private static final Long DEFAULT_ROLE_ID = 3L;

    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final PasswordEncoder passwordEncoder;
    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final TokenBlacklistService tokenBlacklistService;

    /**
     * 登录：统一失败提示，不泄露"用户不存在"还是"密码错误"
     */
    public LoginVO login(LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (BadCredentialsException e) {
            // 用户名或密码错误：统一提示
            throw new BusinessException(ResultCode.LOGIN_FAILED);
        } catch (DisabledException e) {
            throw new BusinessException(ResultCode.ACCOUNT_DISABLED);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.LOGIN_FAILED);
        }

        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        SysUser user = loginUser.getSysUser();
        String token = jwtUtils.generateToken(user.getUsername(), user.getId());

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setExpiresIn(jwtUtils.getExpiration() / 1000);
        vo.setUserInfo(buildUserInfoVO(loginUser));
        return vo;
    }

    /**
     * 注册：用户名唯一校验 + 密码后端校验（已在 DTO 层用 @Pattern 校验）+ 默认最低权限角色
     */
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequest request) {
        Long count = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.DATA_EXISTS.getCode(), "用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname() == null ? request.getUsername() : request.getNickname());
        user.setEmail(request.getEmail());
        user.setStatus(1);
        sysUserMapper.insert(user);

        // 默认分配最低权限角色 worker
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(DEFAULT_ROLE_ID);
        sysUserRoleMapper.insert(userRole);
    }

    /**
     * 退出登录：将当前 Token 加入黑名单，旧 Token 再访问返回 401
     */
    public void logout(String token) {
        if (token == null || token.isEmpty()) {
            return;
        }
        Claims claims = jwtUtils.parseToken(token);
        if (claims == null) {
            return;
        }
        Long userId = claims.get("userId") == null ? null : Long.valueOf(claims.get("userId").toString());
        Date expiration = claims.getExpiration();
        LocalDateTime expireTime = expiration == null
                ? LocalDateTime.now().plusHours(2)
                : expiration.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        tokenBlacklistService.blacklist(token, userId, expireTime);
    }

    /**
     * 当前用户信息（含角色与权限列表，供前端使用）
     */
    public UserInfoVO getCurrentUserInfo() {
        return buildUserInfoVO(SecurityUtils.getCurrentLoginUser());
    }

    private UserInfoVO buildUserInfoVO(LoginUser loginUser) {
        SysUser user = loginUser.getSysUser();
        UserInfoVO vo = new UserInfoVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());

        List<String> roles = new ArrayList<>();
        List<String> permissions = new ArrayList<>();
        for (GrantedAuthority authority : loginUser.getAuthorities()) {
            String a = authority.getAuthority();
            if (a.startsWith("ROLE_")) {
                roles.add(a.substring("ROLE_".length()));
            } else {
                permissions.add(a);
            }
        }
        vo.setRoles(roles);
        vo.setPermissions(permissions);
        return vo;
    }
}
