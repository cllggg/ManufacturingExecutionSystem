package com.mes.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.system.domain.RoleDTO;
import com.mes.system.domain.entity.SysRoleEntity;
import com.mes.system.repository.SysRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final SysRoleMapper sysRoleMapper;

    public List<Map<String, Object>> listAll() {
        return sysRoleMapper.selectList(
                new LambdaQueryWrapper<SysRoleEntity>().orderByAsc(SysRoleEntity::getId)
        ).stream().map(r -> {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("roleCode", r.getRoleCode());
            m.put("roleName", r.getRoleName());
            m.put("description", r.getDescription());
            m.put("dataScope", r.getDataScope());
            m.put("status", r.getStatus());
            return m;
        }).toList();
    }

    @Transactional
    public void create(RoleDTO dto) {
        SysRoleEntity r = new SysRoleEntity();
        r.setRoleCode(dto.getRoleCode());
        r.setRoleName(dto.getRoleName());
        r.setDescription(dto.getDescription());
        r.setDataScope(dto.getDataScope() == null ? "all" : dto.getDataScope());
        r.setStatus("active");
        sysRoleMapper.insert(r);
    }

    @Transactional
    public void update(Long id, RoleDTO dto) {
        SysRoleEntity r = sysRoleMapper.selectById(id);
        if (r == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "角色不存在");
        if (dto.getRoleName() != null) r.setRoleName(dto.getRoleName());
        if (dto.getDescription() != null) r.setDescription(dto.getDescription());
        if (dto.getDataScope() != null) r.setDataScope(dto.getDataScope());
        if (dto.getStatus() != null) r.setStatus(dto.getStatus());
        sysRoleMapper.updateById(r);
    }

    @Transactional
    public void delete(Long id) {
        SysRoleEntity r = sysRoleMapper.selectById(id);
        if (r == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "角色不存在");
        if (List.of("SYS_ADMIN", "PROD_OPERATOR", "PROD_MANAGER").contains(r.getRoleCode())) {
            throw new BizException(ErrorCode.NO_PERMISSION, "系统保留角色不可删除");
        }
        sysRoleMapper.deleteById(id);
    }

    public List<Long> listRoleIdsOfUser(Long userId) {
        return sysRoleMapper.selectRoleIdMapByUserId(userId).stream()
                .map(m -> ((Number) m.get("id")).longValue()).toList();
    }

    public List<Long> listPermIdsOfRole(Long roleId) {
        return sysRoleMapper.selectPermIdMapByRoleId(roleId).stream()
                .map(m -> ((Number) m.get("id")).longValue()).toList();
    }

    @Transactional
    public void setUserRoles(Long userId, List<Long> roleIds) {
        sysRoleMapper.deleteUserRoles(userId);
        if (roleIds != null) for (Long rid : roleIds) sysRoleMapper.insertUserRole(userId, rid);
        if (roleIds != null && !roleIds.isEmpty()) {
            sysRoleMapper.setPrimaryRole(userId, roleIds.get(0));
        }
    }

    @Transactional
    public void setRolePermissions(Long roleId, List<Long> permIds) {
        sysRoleMapper.deleteRolePermissions(roleId);
        if (permIds != null) for (Long pid : permIds) sysRoleMapper.insertRolePermission(roleId, pid);
    }
}
