package com.mes.exception.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("exception_record")
public class ExceptionRecordEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String exceptionNo;
    private Long exceptionTypeId;
    private String exceptionLevel;
    private Long workOrderId;
    private Long lineId;
    private Long stationId;
    private Long equipmentId;
    private String description;
    private String attachmentUrl;
    private String status;
    private Boolean isPausedWorkOrder;
    private Long reportedBy;
    private LocalDateTime reportedTime;
    private Long assignedTo;
    private LocalDateTime assignedTime;
    private LocalDateTime acceptedTime;
    private String processResult;
    private Long closedBy;
    private LocalDateTime closedTime;
    private LocalDateTime timeoutAt;
    private Boolean timeoutNotified;
    /** V3.3 - 当前等级(随升级变化),初始等于 exceptionLevel */
    private String currentLevel;
    /** V3.3 - 已升级次数 */
    private Integer escalateCount;
    /** V3.3 - 最近一次升级时间 */
    private LocalDateTime lastEscalateTime;
    /** V3.3 - 根因分类: equipment/material/process/quality/human/other */
    private String rootCause;
    /** V3.3 - 影响停机时长(分钟) */
    private Integer impactDowntimeMinutes;
    /** V3.3 - 影响数量(件) */
    private BigDecimal impactQty;

    @TableField(fill = FieldFill.INSERT)
    private String tenantId;
}