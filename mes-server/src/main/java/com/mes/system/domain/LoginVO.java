package com.mes.system.domain;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class LoginVO {
    private String token;
    private String refreshToken;
    private Long userId;
    private String username;
    private String realName;
    private String avatar;
    private String roleCode;             // 主角色（多角色时取第一个）
    private String roleName;
    private String dataScope;            // all / team / self
    private List<String> roles;          // 全部角色 code
    private List<String> permissions;    // 全部 perm_code
    private Long employeeId;             // 关联 employee.id（用于报工/异常归属）
    private Long teamId;                 // 所属班组
    private Long lineId;                 // 所属产线
    private String tenantId;
}
