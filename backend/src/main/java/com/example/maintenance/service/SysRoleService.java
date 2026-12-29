package com.example.maintenance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.maintenance.common.PageResult;
import com.example.maintenance.common.ResultCode;
import com.example.maintenance.common.exception.BusinessException;
import com.example.maintenance.dto.AssignPermissionsRequest;
import com.example.maintenance.dto.RoleSaveRequest;
import com.example.maintenance.entity.SysRole;
import com.example.maintenance.entity.SysRolePermission;
import com.example.maintenance.mapper.SysRoleMapper;
import com.example.maintenance.mapper.SysRolePermissionMapper;
import com.example.maintenance.vo.OptionVO;
import com.example.maintenance.vo.RoleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色管理服务
 */
@Service
@RequiredArgsConstructor
public class SysRoleService {

    private final SysRoleMapper sysRoleMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;

    public PageResult<RoleVO> page(String keyword, Long current, Long size) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SysRole::getRoleName, keyword)
                    .or().like(SysRole::getRoleCode, keyword));
        }
        wrapper.orderByAsc(SysRole::getId);
        Page<SysRole> page = sysRoleMapper.selectPage(new Page<>(current, size), wrapper);
        List<RoleVO> voList = page.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        fillPermissionIds(voList);
        return PageResult.of(page.getTotal(), voList, current, size);
    }

    /**
     * 角色下拉选项
     */
    public List<OptionVO> listOptions() {
        List<SysRole> roles = sysRoleMapper.selectList(
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
        return roles.stream().map(r -> new OptionVO(r.getId(), r.getRoleName())).collect(Collectors.toList());
    }

    public RoleVO getById(Long id) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        RoleVO vo = toVO(role);
        fillPermissionIds(Collections.singletonList(vo));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void create(RoleSaveRequest request) {
        Long count = sysRoleMapper.selectCount(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, request.getRoleCode()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.DATA_EXISTS.getCode(), "角色编码已存在");
        }
        SysRole role = new SysRole();
        BeanUtils.copyProperties(request, role);
        sysRoleMapper.insert(role);
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, RoleSaveRequest request) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        if (!role.getRoleCode().equals(request.getRoleCode())) {
            Long count = sysRoleMapper.selectCount(
                    new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, request.getRoleCode()));
            if (count != null && count > 0) {
                throw new BusinessException(ResultCode.DATA_EXISTS.getCode(), "角色编码已存在");
            }
        }
        role.setRoleCode(request.getRoleCode());
        role.setRoleName(request.getRoleName());
        role.setDescription(request.getDescription());
        sysRoleMapper.updateById(role);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (id == 1L) {
            throw new BusinessException("不允许删除超级管理员角色");
        }
        sysRoleMapper.deleteById(id);
        sysRolePermissionMapper.delete(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, id));
    }

    /**
     * 分配权限（先删后插）。修改后用户下次请求即按新权限生效（权限从数据库实时加载）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void assignPermissions(Long roleId, AssignPermissionsRequest request) {
        SysRole role = sysRoleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        sysRolePermissionMapper.delete(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, roleId));
        for (Long pid : request.getPermissionIds()) {
            SysRolePermission rp = new SysRolePermission();
            rp.setRoleId(roleId);
            rp.setPermissionId(pid);
            sysRolePermissionMapper.insert(rp);
        }
    }

    private RoleVO toVO(SysRole role) {
        RoleVO vo = new RoleVO();
        BeanUtils.copyProperties(role, vo);
        return vo;
    }

    private void fillPermissionIds(List<RoleVO> voList) {
        if (voList.isEmpty()) {
            return;
        }
        List<Long> roleIds = voList.stream().map(RoleVO::getId).collect(Collectors.toList());
        List<SysRolePermission> list = sysRolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>().in(SysRolePermission::getRoleId, roleIds));
        var map = list.stream().collect(Collectors.groupingBy(
                SysRolePermission::getRoleId,
                Collectors.mapping(SysRolePermission::getPermissionId, Collectors.toList())));
        for (RoleVO vo : voList) {
            vo.setPermissionIds(map.getOrDefault(vo.getId(), Collections.emptyList()));
        }
    }
}
