package com.mes.report.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ProductionReportVO {

    private Long id;
    private String reportNo;
    private Long workOrderId;
    private String workOrderNo;
    private Long operationId;
    private String operationName;
    private Long lineId;
    private String lineName;
    private Long stationId;
    private Long equipmentId;
    private Long employeeId;
    private String employeeName;
    private BigDecimal reportQty;
    private BigDecimal goodQty;
    private BigDecimal defectQty;
    private LocalDateTime reportTime;
    private String remark;
    private String createdByName;
    private LocalDateTime createdTime;
    /** V3.3 幂等键 */
    private String idempotencyKey;
    /** V3.3 批次号 */
    private String lotNo;
}