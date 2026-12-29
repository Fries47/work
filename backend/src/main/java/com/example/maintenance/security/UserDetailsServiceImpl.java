package com.example.maintenance.security;

import com.example.maintenance.entity.SysPermission;
import com.example.maintenance.entity.SysRole;
import com.example.maintenance.entity.SysUser;
import com.example.maintenance.mapper.SysPermissionMapper;
import com.example.maintenance.mapper.SysRoleMapper;
import com.example.maintenance.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户认证与授权加载：每次请求都从数据库实时查询角色和权限，
 * 保证管理员修改角色权限后，用户下次请求即按新权限生效（权限不写死在代码里）。
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }

        List<GrantedAuthority> authorities = new ArrayList<>();

        // 角色 → ROLE_xxx
        List<SysRole> roles = sysRoleMapper.findRolesByUserId(user.getId());
        for (SysRole role : roles) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getRoleCode()));
        }

        // 接口级权限 → 直接用权限编码（如 order:create），供 @PreAuthorize("hasAuthority('order:create')") 校验
        List<Long> roleIds = roles.stream().map(SysRole::getId).toList();
        if (!roleIds.isEmpty()) {
            List<SysPermission> permissions = sysPermissionMapper.findByRoleIds(roleIds);
            for (SysPermission permission : permissions) {
                authorities.add(new SimpleGrantedAuthority(permission.getPermissionCode()));
            }
        }

        return new LoginUser(user, authorities);
    }
}
