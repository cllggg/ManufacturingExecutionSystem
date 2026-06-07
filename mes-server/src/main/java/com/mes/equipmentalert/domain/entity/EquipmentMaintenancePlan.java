package com.mes.equipmentalert.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("equipment_maintenance_plan")
public class EquipmentMaintenancePlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long equipmentId;
    private String planType;            // daily/weekly/monthly/quarterly/condition
    private String planName;
    private String description;
    private Integer cycleDays;          // 间隔天数;null 表示按条件触发
    private LocalDateTime nextDueTime;  // 下次执行时间
    private LocalDateTime lastDoneTime; // 上次执行时间
    private String status;              // active/paused/done
    private Integer notifyBeforeMin;    // 提前多少分钟提醒
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;
    private Long updatedBy;
    private LocalDateTime updatedTime;
}
