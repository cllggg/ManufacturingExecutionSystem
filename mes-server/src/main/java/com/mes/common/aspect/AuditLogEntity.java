package com.mes.common.aspect;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("audit_log")
public class AuditLogEntity {
    private Long id;
    private String tenantId;
    private Long userId;
    private String username;
    private String action;
    private String module;
    private String businessType;
    private String businessId;
    private String businessNo;
    private String detail;
    private String ipAddress;
    private String userAgent;
    private String result;
    private String errorMessage;
    private LocalDateTime createdTime;
}