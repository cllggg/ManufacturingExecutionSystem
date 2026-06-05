package com.mes.masterdata.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("team")
public class TeamEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private Long lineId;
    private Long leaderId;
    private String status;
    private String tenantId;
    private Long createdBy;
    private LocalDateTime createdTime;
}