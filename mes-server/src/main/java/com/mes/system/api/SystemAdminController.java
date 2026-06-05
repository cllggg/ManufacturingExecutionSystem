package com.mes.system.api;

import com.mes.common.response.R;
import com.mes.system.domain.RoleDTO;
import com.mes.system.domain.UserRoleDTO;
import com.mes.system.repository.SysPermissionMapper;
import com.mes.system.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 系统管理：用户 / 角色 / 权限
 */
@RestController
@RequestMapping("/api/v1/system")
@RequiredArgsConstructor
public class SystemAdminController {

    private final RoleService roleService;
    private final SysPermissionMapper sysPermissionMapper;

    // -------- 角色 --------
    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('system:role') or hasAuthority('*:*:*')")
    public R<List<Map<String, Object>>> listRoles() {
        return R.ok(roleService.listAll());
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('system:role') or hasAuthority('*:*:*')")
    public R<Void> createRole(@RequestBody RoleDTO dto) {
        roleService.create(dto);
        return R.ok();
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('system:role') or hasAuthority('*:*:*')")
    public R<Void> updateRole(@PathVariable Long id, @RequestBody RoleDTO dto) {
        roleService.update(id, dto);
        return R.ok();
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('system:role') or hasAuthority('*:*:*')")
    public R<Void> deleteRole(@PathVariable Long id) {
        roleService.delete(id);
        return R.ok();
    }

    // -------- 权限（菜单树） --------
    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('system:role') or hasAuthority('*:*:*')")
    public R<List<Map<String, Object>>> listPermissions() {
        return R.ok(sysPermissionMapper.selectList(null).stream()
                .map(p -> {
                    java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("id", p.getId());
                    m.put("permCode", p.getPermCode());
                    m.put("permName", p.getPermName());
                    m.put("parentId", p.getParentId() == null ? 0 : p.getParentId());
                    m.put("type", p.getType());
                    m.put("path", p.getPath() == null ? "" : p.getPath());
                    m.put("icon", p.getIcon() == null ? "" : p.getIcon());
                    return m;
                }).toList());
    }

    // -------- 用户-角色 --------
    @GetMapping("/users/{userId}/roles")
    @PreAuthorize("hasAuthority('system:user') or hasAuthority('*:*:*')")
    public R<List<Long>> getUserRoles(@PathVariable Long userId) {
        return R.ok(roleService.listRoleIdsOfUser(userId));
    }

    @PutMapping("/users/{userId}/roles")
    @PreAuthorize("hasAuthority('system:user') or hasAuthority('*:*:*')")
    public R<Void> setUserRoles(@PathVariable Long userId, @RequestBody UserRoleDTO dto) {
        roleService.setUserRoles(userId, dto.getRoleIds());
        return R.ok();
    }

    // -------- 角色-权限 --------
    @GetMapping("/roles/{roleId}/permissions")
    @PreAuthorize("hasAuthority('system:role') or hasAuthority('*:*:*')")
    public R<List<Long>> getRolePermissions(@PathVariable Long roleId) {
        return R.ok(roleService.listPermIdsOfRole(roleId));
    }

    @PutMapping("/roles/{roleId}/permissions")
    @PreAuthorize("hasAuthority('system:role') or hasAuthority('*:*:*')")
    public R<Void> setRolePermissions(@PathVariable Long roleId, @RequestBody UserRoleDTO dto) {
        roleService.setRolePermissions(roleId, dto.getRoleIds());
        return R.ok();
    }
}
