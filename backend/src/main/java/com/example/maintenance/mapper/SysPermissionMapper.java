package com.example.maintenance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.maintenance.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /**
     * 根据角色ID集合查询权限（去重）
     */
    @Select("<script>" +
            "SELECT DISTINCT p.* FROM sys_permission p " +
            "JOIN sys_role_permission rp ON p.id = rp.permission_id " +
            "WHERE p.deleted = 0 AND rp.role_id IN " +
            "<foreach collection='roleIds' item='rid' open='(' separator=',' close=')'>#{rid}</foreach>" +
            "</script>")
    List<SysPermission> findByRoleIds(@Param("roleIds") List<Long> roleIds);

    /**
     * 根据用户ID查询其所有权限编码（用于 Spring Security 授权，权限实时从数据库读取）
     */
    @Select("SELECT DISTINCT p.permission_code FROM sys_permission p " +
            "JOIN sys_role_permission rp ON p.id = rp.permission_id " +
            "JOIN sys_user_role ur ON rp.role_id = ur.role_id " +
            "WHERE ur.user_id = #{userId} AND p.deleted = 0")
    List<String> findPermissionCodesByUserId(@Param("userId") Long userId);
}
