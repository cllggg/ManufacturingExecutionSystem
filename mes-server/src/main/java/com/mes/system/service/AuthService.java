package com.mes.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mes.common.config.security.JwtTokenProvider;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.system.domain.LoginDTO;
import com.mes.system.domain.LoginVO;
import com.mes.system.domain.entity.SysRoleEntity;
import com.mes.system.domain.entity.SysUserEntity;
import com.mes.system.repository.SysPermissionMapper;
import com.mes.system.repository.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    private static final String BOOTSTRAP_PWD = "BOOTSTRAP_PWD";

    @org.springframework.beans.factory.annotation.Value("${auth.bootstrap-default-password:admin123}")
    private String defaultPassword;

    /**
     * 启动时把数据库中占位符密码 BOOTSTRAP_PWD 一次性替换为 BCrypt('admin123')
     * 这样 init-rbac.sql 写入的种子账号能直接登录
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void upgradeBootstrapPasswords() {
        try {
            int n = sysUserMapper.upgradeBootstrapPasswords(passwordEncoder.encode(defaultPassword));
            if (n > 0) log.info("Bootstrap passwords upgraded: {} user(s) set to default", n);
        } catch (Exception e) {
            log.warn("Bootstrap password upgrade skipped: {}", e.getMessage());
        }
    }

    public LoginVO login(LoginDTO dto) {
        SysUserEntity user = sysUserMapper.findByUsername(dto.getUsername());
        if (user == null) {
            throw new BizException(ErrorCode.AUTH_FAILED, "用户名或密码错误");
        }
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BizException(ErrorCode.AUTH_FAILED, "用户名或密码错误");
        }

        // 主角色
        SysRoleEntity primary = sysUserMapper.findPrimaryRoleByUserId(user.getId());
        if (primary == null) {
            throw new BizException(ErrorCode.NO_PERMISSION, "账号尚未分配角色，请联系管理员");
        }

        // 全部角色
        List<SysRoleEntity> roles = sysPermissionMapper.selectRolesByUserId(user.getId());
        List<String> roleCodes = roles.stream().map(SysRoleEntity::getRoleCode).collect(Collectors.toList());

        // 全部权限
        List<String> perms = sysPermissionMapper.selectPermCodesByUserId(user.getId());
        if (perms == null) perms = Collections.emptyList();
        if (roleCodes.contains("SYS_ADMIN")) {
            perms = java.util.Collections.singletonList("*:*:*");
        }

        // 员工-班组-产线上下文
        Map<String, Object> empCtx = null;
        try { empCtx = sysUserMapper.findEmployeeContext(user.getId()); } catch (Exception ignore) {}

        // 写 token（载荷含 userId / username / roleCode / dataScope / employeeId / teamId / lineId / tenant / perms）
        String token = jwtTokenProvider.createToken(
                user.getId(), user.getUsername(),
                primary.getRoleCode(),
                primary.getDataScope(),
                empCtx == null ? null : ((Number) empCtx.get("employee_id")).longValue(),
                empCtx == null ? null : ((Number) empCtx.get("team_id")).longValue(),
                empCtx == null ? null : ((Number) empCtx.get("line_id")).longValue(),
                user.getTenantId(),
                perms
        );
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getId(), user.getUsername());

        log.info("User logged in: {} (role={}, dataScope={})", user.getUsername(), primary.getRoleCode(), primary.getDataScope());

        return LoginVO.builder()
                .token(token)
                .refreshToken(refreshToken)
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .avatar(user.getAvatar())
                .roleCode(primary.getRoleCode())
                .roleName(primary.getRoleName())
                .dataScope(primary.getDataScope())
                .roles(roleCodes)
                .permissions(perms)
                .employeeId(empCtx == null ? null : ((Number) empCtx.get("employee_id")).longValue())
                .teamId(empCtx == null ? null : ((Number) empCtx.get("team_id")).longValue())
                .lineId(empCtx == null ? null : ((Number) empCtx.get("line_id")).longValue())
                .tenantId(user.getTenantId())
                .build();
    }
}
