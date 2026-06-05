package com.mes.masterdata.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("operation")
public class OperationEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String description;
    private java.math.BigDecimal standardTime;
    private String status;
    private String tenantId;
    private Long createdBy;
    private LocalDateTime createdTime;
}