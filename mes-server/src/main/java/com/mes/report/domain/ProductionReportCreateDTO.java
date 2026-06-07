package com.mes.report.domain;

import com.mes.material.domain.MaterialInputDTO;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ProductionReportCreateDTO {

    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    private Long operationId;

    @NotNull(message = "产线不能为空")
    private Long lineId;

    private Long stationId;
    private Long equipmentId;

    @NotNull(message = "操作人员不能为空")
    private Long employeeId;

    @NotNull(message = "报工总数不能为空")
    @Positive(message = "报工总数必须大于0")
    private BigDecimal reportQty;

    @NotNull(message = "良品数不能为空")
    private BigDecimal goodQty;

    @NotNull(message = "不良数不能为空")
    private BigDecimal defectQty;

    private String remark;
    private LocalDateTime reportTime;
    /** V3.3 幂等键：前端按报工参数生成 UUID,断网重试 30 分钟内同 key 仅入库一次 */
    private String idempotencyKey;
    /** V3.3 批次号：可与工单 lotNo 不同,允许多次报工带不同批次细分 */
    private String lotNo;
    /** V4.0 物料投料明细（报工时的物料消耗记录） */
    private List<MaterialInputDTO> materials;
}