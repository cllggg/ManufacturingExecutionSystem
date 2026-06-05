package com.mes.quality.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class QualityDefectCreateDTO {

    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    private Long reportId;

    @NotNull(message = "不良代码不能为空")
    private Long defectCodeId;

    @NotNull(message = "不良数量不能为空")
    @Positive(message = "不良数量必须大于0")
    private BigDecimal defectQty;

    @NotBlank(message = "责任分类不能为空")
    private String responsibilityType;

    @NotBlank(message = "处理方式不能为空")
    private String disposition;

    private String reasonDesc;
    private Long operationId;
    private Long lineId;
    private Long stationId;
    private Long equipmentId;
    private String attachmentUrl;
    /** V3.3 严重度 critical/major/minor */
    private String severity;
    /** V3.3 批次号 */
    private String lotNo;
    /** V3.3 返工状态(disposition=rework 时必填) none/in_progress/completed/failed */
    private String reworkStatus;
    /** V3.3 复检人 user_id */
    private Long reworkBy;
    /** V3.3 复检时间 */
    private LocalDateTime reworkTime;
    /** V3.3 复检结论/措施 */
    private String reworkResult;
    /** V3.3 报工自动生成标记(disposition=pending,后端跳过 defectCodeId 强校验) */
    private Boolean autoFromReport;
}