package com.mes.quality.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("quality_defect")
public class QualityDefectEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String defectRecordNo;
    private Long workOrderId;
    private Long reportId;
    private Long defectCodeId;
    private BigDecimal defectQty;
    private String responsibilityType;
    private String disposition;
    private String reasonDesc;
    private Long operationId;
    private Long lineId;
    private Long stationId;
    private Long equipmentId;
    private String attachmentUrl;
    /** V3.3 - 严重度: critical/major/minor */
    private String severity;
    /** V3.3 - 返工状态: none/in_progress/completed/failed(disposition=rework 必填) */
    private String reworkStatus;
    /** V3.3 - 复检人 user_id */
    private Long reworkBy;
    /** V3.3 - 复检时间 */
    private LocalDateTime reworkTime;
    /** V3.3 - 复检结论/措施 */
    private String reworkResult;
    /** V3.3 - 批次号 */
    private String lotNo;
    /** V3.3 - 是否由报工自动生成(disposition=pending 待补充登记) */
    private Boolean autoFromReport;
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    private Long createdBy;
    private LocalDateTime createdTime;
}