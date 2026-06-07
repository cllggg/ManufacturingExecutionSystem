package com.mes.material.domain;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 物料投料明细 - V4.0
 * 报工时传入的物料消耗信息
 */
@Data
public class MaterialInputDTO {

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

    /** 备注 */
    private String remark;
}