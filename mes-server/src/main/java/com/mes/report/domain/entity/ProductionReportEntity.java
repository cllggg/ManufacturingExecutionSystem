package com.mes.report.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("production_report")
public class ProductionReportEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String reportNo;
    private Long workOrderId;
    private Long operationId;
    private Long lineId;
    private Long stationId;
    private Long equipmentId;
    private Long employeeId;
    private BigDecimal reportQty;
    private BigDecimal goodQty;
    private BigDecimal defectQty;
    private LocalDateTime reportTime;
    private String remark;
    /** V3.3 - 幂等键：断网重试 30 分钟内同 key 仅入库一次 */
    private String idempotencyKey;
    /** V3.3 - 批次号：与工单 lotNo 同步，便于批次追溯 */
    private String lotNo;
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    private Long createdBy;
    private LocalDateTime createdTime;
}