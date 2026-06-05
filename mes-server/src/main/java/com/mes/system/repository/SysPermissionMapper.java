package com.mes.system.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.system.domain.entity.SysPermissionEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermissionEntity> {

    /** 一次拉取某用户全部角色的有效 perm_code（去重） */
    @Select("""
        SELECT DISTINCT p.perm_code
          FROM sys_permission p
          JOIN sys_role_permission rp ON rp.permission_id = p.id
          JOIN sys_user_role ur       ON ur.role_id = rp.role_id
         WHERE ur.user_id = #{userId}
           AND p.status = 'active'
           AND p.perm_code IS NOT NULL
    """)
    List<String> selectPermCodesByUserId(@Param("userId") Long userId);

    /** 用户拥有的角色集合 */
    @Select("""
        SELECT r.*
          FROM sys_role r
          JOIN sys_user_role ur ON ur.role_id = r.id
         WHERE ur.user_id = #{userId}
           AND r.status = 'active'
    """)
    List<com.mes.system.domain.entity.SysRoleEntity> selectRolesByUserId(@Param("userId") Long userId);
}
