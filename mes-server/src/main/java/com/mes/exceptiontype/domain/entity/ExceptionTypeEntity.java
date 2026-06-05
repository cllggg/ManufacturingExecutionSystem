package com.mes.exceptiontype.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("exception_type")
public class ExceptionTypeEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String level;
    private Long defaultHandler;
    private Integer timeoutMinutes;
    private String description;
    private String status;
    private String tenantId;
    private Long createdBy;
    private LocalDateTime createdTime;
}