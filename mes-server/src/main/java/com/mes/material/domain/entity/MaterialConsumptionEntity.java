package com.mes.material.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 物料消耗记录实体 - V4.0
 * 记录报工时的物料投料消耗情况
 */
@Data
@TableName("material_consumption")
public class MaterialConsumptionEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联的报工记录 ID */
    private Long reportId;

    /** 关联的工单 ID */
    private Long workOrderId;

    /** 工序 ID */
    private Long operationId;

    /** 物料编码 */
    private String materialCode;

    /** 物料名称 */
    private String materialName;

    /** 物料批次号 */
    private String materialLotNo;

    /** 消耗数量 */
    private BigDecimal consumptionQty;

    /** 计量单位 */
    private String unit;

    /** 标准消耗量（BOM 标准用量） */
    private BigDecimal standardQty;

    /** 消耗偏差（实际 - 标准） */
    private BigDecimal deviationQty;

    /** 备注 */
    private String remark;

    private String tenantId;
    private Long createdBy;
    private LocalDateTime createdTime;
}