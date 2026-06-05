package com.mes.recall.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 召回单明细 - V3.4
 * 记录召回影响的工单/报工/不良/异常
 * 关联 recall_record.id
 */
@Data
@TableName("recall_item")
public class RecallItemEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属召回单 id */
    private Long recallId;

    /** 明细类型: work_order/report/defect/exception */
    private String itemType;

    /** 明细主键 ID(对应原表) */
    private Long itemId;

    /** 单据号冗余(便于列表显示) */
    private String refNo;

    /** 批次号冗余 */
    private String lotNo;

    /** 快照数量(报工数量/不良数量等) */
    private BigDecimal snapshotQty;

    /** 快照状态(召回时的原状态) */
    private String snapshotStatus;

    /** 快照摘要(JSON 字符串:产品/产线/时间等) */
    private String snapshotMeta;

    /** 是否纳入召回范围(0=否/1=是) */
    private Integer included;

    /** 处理状态: pending/in_progress/handled/skipped */
    private String handleStatus;

    /** 处理说明 */
    private String handleNote;

    /** 处理时间 */
    private LocalDateTime handleTime;

    /** 处理人 user_id */
    private Long handledBy;

    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}
