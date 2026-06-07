package com.mes.equipmentalert.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("equipment_alert_event")
public class EquipmentAlertEvent {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long equipmentId;
    private String alertType;      // maintenance_due/oee_decline/exception_burst
    private String severity;       // info/warn/error
    private String title;
    private String content;
    private String status;         // open/acknowledged/resolved
    private LocalDateTime triggeredAt;
    private LocalDateTime resolvedAt;
    private Long resolvedBy;
    private String tenantId;
}
