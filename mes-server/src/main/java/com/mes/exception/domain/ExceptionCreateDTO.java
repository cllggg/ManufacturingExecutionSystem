package com.mes.exception.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExceptionCreateDTO {

    @NotNull(message = "异常类型不能为空")
    private Long exceptionTypeId;

    private Long workOrderId;
    private Long lineId;
    private Long stationId;
    private Long equipmentId;

    @NotBlank(message = "异常描述不能为空")
    private String description;

    private String attachmentUrl;
    private Boolean isPausedWorkOrder;
    private Long assignedTo;
    /** V3.3 根因分类: equipment/material/process/quality/human/other */
    private String rootCause;
    /** V3.3 影响停机时长(分钟) */
    private Integer impactDowntimeMinutes;
    /** V3.3 影响数量(件) */
    private BigDecimal impactQty;
}