package com.mes.masterdata.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("defect_code")
public class DefectCodeEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String category;
    private String description;
    private String status;
    private String tenantId;
    private Long createdBy;
    private LocalDateTime createdTime;
}