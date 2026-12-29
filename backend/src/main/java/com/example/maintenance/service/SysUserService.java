package com.example.maintenance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.maintenance.common.PageResult;
import com.example.maintenance.common.ResultCode;
import com.example.maintenance.common.exception.BusinessException;
import com.example.maintenance.dto.AssignRolesRequest;
import com.example.maintenance.dto.UserSaveRequest;
import com.example.maintenance.entity.SysRole;
import com.example.maintenance.entity.SysUser;
import com.example.maintenance.entity.SysUserRole;
import com.example.maintenance.mapper.SysRoleMapper;
import com.example.maintenance.mapper.SysUserMapper;
import com.example.maintenance.mapper.SysUserRoleMapper;
import com.example.maintenance.security.SecurityUtils;
import com.example.maintenance.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 用户管理服务
 */
@Service
@RequiredArgsConstructor
public class SysUserService {

    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 分页查询用户（支持用户名/昵称关键字 + 状态筛选）
     */
    public PageResult<UserVO> page(String keyword, Integer status, Long current, Long size) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getNickname, keyword));
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByDesc(SysUser::getId);
        Page<SysUser> page = sysUserMapper.selectPage(new Page<>(current, size), wrapper);

        List<UserVO> voList = page.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        // 批量填充角色信息
        fillRoles(voList);
        return PageResult.of(page.getTotal(), voList, current, size);
    }

    public UserVO getById(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        UserVO vo = toVO(user);
        fillRoles(Collections.singletonList(vo));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void create(UserSaveRequest request) {
        Long count = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.DATA_EXISTS.getCode(), "用户名已存在");
        }
        SysUser user = new SysUser();
        BeanUtils.copyProperties(request, user);
        if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        } else {
            user.setPassword(passwordEncoder.encode("123456")); // 默认初始密码
        }
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        sysUserMapper.insert(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, UserSaveRequest request) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        // 用户名唯一性校验（排除自身）
        if (!user.getUsername().equals(request.getUsername())) {
            Long count = sysUserMapper.selectCount(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername()));
            if (count != null && count > 0) {
                throw new BusinessException(ResultCode.DATA_EXISTS.getCode(), "用户名已存在");
            }
        }
        user.setUsername(request.getUsername());
        user.setNickname(request.getNickname());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }
        // 密码为空表示不修改
        if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        sysUserMapper.updateById(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        // 不允许删除超级管理员
        if (id == 1L) {
            throw new BusinessException("不允许删除超级管理员账号");
        }
        sysUserMapper.deleteById(id);
        sysUserRoleMapper.delete(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
    }

    /**
     * 禁用/启用用户
     */
    public void toggleStatus(Long id) {
        if (id.equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException("不允许禁用当前登录账号");
        }
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        user.setStatus(user.getStatus() == 1 ? 0 : 1);
        sysUserMapper.updateById(user);
    }

    /**
     * 分配角色（先删后插）
     */
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long userId, AssignRolesRequest request) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        sysUserRoleMapper.delete(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        for (Long roleId : request.getRoleIds()) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            sysUserRoleMapper.insert(ur);
        }
    }

    // ---------- 内部工具 ----------

    private UserVO toVO(SysUser user) {
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }

    /**
     * 批量填充用户的角色ID与角色名称
     */
    private void fillRoles(List<UserVO> voList) {
        if (voList.isEmpty()) {
            return;
        }
        List<Long> userIds = voList.stream().map(UserVO::getId).collect(Collectors.toList());
        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, userIds));
        Map<Long, List<Long>> userRoleIdsMap = userRoles.stream()
                .collect(Collectors.groupingBy(SysUserRole::getUserId,
                        Collectors.mapping(SysUserRole::getRoleId, Collectors.toList())));
        Set<Long> allRoleIds = userRoles.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
        Map<Long, String> roleNameMap = new HashMap<>();
        if (!allRoleIds.isEmpty()) {
            List<SysRole> roles = sysRoleMapper.selectBatchIds(allRoleIds);
            roleNameMap = roles.stream().collect(Collectors.toMap(SysRole::getId, SysRole::getRoleName));
        }
        for (UserVO vo : voList) {
            List<Long> roleIds = userRoleIdsMap.getOrDefault(vo.getId(), Collections.emptyList());
            vo.setRoleIds(roleIds);
            vo.setRoleNames(roleIds.stream().map(roleNameMap::get).filter(Objects::nonNull).collect(Collectors.toList()));
        }
    }
}
