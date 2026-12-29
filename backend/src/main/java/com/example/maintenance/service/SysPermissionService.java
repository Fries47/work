package com.example.maintenance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.maintenance.entity.SysPermission;
import com.example.maintenance.mapper.SysPermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 权限服务
 */
@Service
@RequiredArgsConstructor
public class SysPermissionService {

    private final SysPermissionMapper sysPermissionMapper;

    public List<SysPermission> listAll() {
        return sysPermissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>().orderByAsc(SysPermission::getId));
    }
}
