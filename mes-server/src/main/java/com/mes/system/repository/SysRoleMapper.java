package com.mes.system.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.system.domain.entity.SysRoleEntity;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRoleEntity> {

    @Select("SELECT r.* FROM sys_role r WHERE r.role_code = #{code} AND r.status = 'active'")
    SysRoleEntity findByCode(@Param("code") String code);

    @Select("SELECT role_id AS id FROM sys_user_role WHERE user_id = #{userId} ORDER BY role_id")
    List<Map<String, Object>> selectRoleIdMapByUserId(@Param("userId") Long userId);

    @Select("SELECT permission_id AS id FROM sys_role_permission WHERE role_id = #{roleId} ORDER BY permission_id")
    List<Map<String, Object>> selectPermIdMapByRoleId(@Param("roleId") Long roleId);

    @Delete("DELETE FROM sys_user_role WHERE user_id = #{userId}")
    int deleteUserRoles(@Param("userId") Long userId);

    @Insert("INSERT INTO sys_user_role(user_id, role_id) VALUES(#{userId}, #{roleId})")
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    @Update("UPDATE sys_user SET role_id = #{roleId} WHERE id = #{userId}")
    int setPrimaryRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    @Delete("DELETE FROM sys_role_permission WHERE role_id = #{roleId}")
    int deleteRolePermissions(@Param("roleId") Long roleId);

    @Insert("INSERT INTO sys_role_permission(role_id, permission_id) VALUES(#{roleId}, #{permId})")
    int insertRolePermission(@Param("roleId") Long roleId, @Param("permId") Long permId);
}
