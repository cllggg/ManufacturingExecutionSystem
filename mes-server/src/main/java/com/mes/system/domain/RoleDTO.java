package com.mes.system.domain;

import lombok.Data;
import java.util.List;

@Data
public class RoleDTO {
    private Long id;
    private String roleCode;
    private String roleName;
    private String description;
    private String dataScope;   // all / team / self
    private String status;
    private List<Long> permissionIds; // 编辑角色时一并回填
}
