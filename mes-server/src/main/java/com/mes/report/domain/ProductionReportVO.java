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
    /** V3.8 设备名称(由后端 JOIN 设备表填充) */
    private String equipmentName;
    private Long employeeId;
    private String employeeName;
    private BigDecimal reportQty;
    private BigDecimal goodQty;
    private BigDecimal defectQty;
    private LocalDateTime reportTime;
    private String remark;
    private String createdByName;
    /** V3.10 - 自动建不良的兜底/告警消息(前端弹窗提示) */
    private String autoDefectWarning;
    /** V4.0 - 是否为首件报工（first_piece_pending 状态下的报工） */
    private Boolean firstPiece;
    private LocalDateTime createdTime;
    /** V3.3 幂等键 */
    private String idempotencyKey;
    /** V3.3 批次号 */
    private String lotNo;
}