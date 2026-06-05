package com.mes.system.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.system.domain.entity.SysUserEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUserEntity> {

    @Select("SELECT u.*, r.role_code FROM sys_user u " +
            "LEFT JOIN sys_role r ON u.role_id = r.id " +
            "WHERE u.username = #{username} AND u.status = 'active' AND u.deleted = 0")
    SysUserEntity findByUsername(@Param("username") String username);

    /** 取用户主角色 */
    @Select("SELECT r.* FROM sys_role r JOIN sys_user u ON u.role_id = r.id " +
            "WHERE u.id = #{userId} AND r.status = 'active'")
    com.mes.system.domain.entity.SysRoleEntity findPrimaryRoleByUserId(@Param("userId") Long userId);

    /** 启动时把占位符密码 BOOTSTRAP_PWD 一次性替换为 BCrypt('admin123') */
    @org.apache.ibatis.annotations.Update(
        "UPDATE sys_user SET password = #{bcrypt} WHERE password = 'BOOTSTRAP_PWD'"
    )
    int upgradeBootstrapPasswords(@Param("bcrypt") String bcrypt);

    /** 用户→员工→班组的关联查询（用 user_id 找 employee） */
    @Select("SELECT e.id AS employee_id, e.team_id, e.code AS employee_code, e.name AS employee_name, " +
            "       t.line_id, t.name AS team_name " +
            "  FROM employee e " +
            "  LEFT JOIN team t ON t.id = e.team_id " +
            " WHERE e.user_id = #{userId} AND e.status = 'active'")
    java.util.Map<String, Object> findEmployeeContext(@Param("userId") Long userId);
}
