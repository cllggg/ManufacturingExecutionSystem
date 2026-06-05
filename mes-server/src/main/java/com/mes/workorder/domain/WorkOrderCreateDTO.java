package com.mes.workorder.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class WorkOrderCreateDTO {

    @NotNull(message = "产品不能为空")
    private Long productId;

    @NotBlank(message = "产品编码不能为空")
    private String productCode;

    @NotBlank(message = "产品名称不能为空")
    private String productName;

    private Long routingId;

    @NotNull(message = "计划数量不能为空")
    @Positive(message = "计划数量必须大于0")
    private BigDecimal planQty;

    @NotNull(message = "产线不能为空")
    private Long lineId;

    private Long stationId;
    private Long teamId;
    private String priority;

    @NotNull(message = "计划开始时间不能为空")
    private LocalDateTime planStartTime;

    @NotNull(message = "计划结束时间不能为空")
    private LocalDateTime planEndTime;

    private String remark;
    private String source;
    private String sourceId;
    private BigDecimal overreportRatio;
    /** V3.3 批次号 */
    private String lotNo;
}