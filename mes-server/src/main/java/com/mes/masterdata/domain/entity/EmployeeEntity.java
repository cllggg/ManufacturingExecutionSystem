package com.mes.masterdata.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("employee")
public class EmployeeEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private Long teamId;
    private Long userId;
    private String phone;
    private String status;
    private String tenantId;
    private Long createdBy;
    private LocalDateTime createdTime;
}