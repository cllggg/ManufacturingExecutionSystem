package com.mes.recall.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 批次召回单 - V3.4
 * 业务：客诉/质量异常触发的批次级召回
 * 主键：recall_no，全链路：work_order / production_report / quality_defect / exception_record
 */
@Data
@TableName("recall_record")
public class RecallRecordEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 召回单号: RC-yymmdd-#### */
    private String recallNo;

    /** 批次号: 主追溯键 */
    private String lotNo;

    /** 状态: draft/in_progress/completed/closed/cancelled */
    private String status;

    /** 级别: urgent/high/normal */
    private String level;

    /** 召回原因(客诉描述) */
    private String reason;

    /** 原因类型: customer_complaint/quality_risk/regulatory/supplier */
    private String reasonType;

    /** 发起人 user_id */
    private Long initiatorId;

    /** 发起人姓名(冗余便于展示) */
    private String initiatorName;

    /** 处理负责人 user_id */
    private Long ownerId;

    /** 处理负责人姓名(冗余便于展示) */
    private String ownerName;

    /** 通知范围(角色/部门/用户,逗号分隔) */
    private String notifyScope;

    /** 影响工单数 */
    private Integer totalWorkOrders;

    /** 影响报工数 */
    private Integer totalReports;

    /** 影响不良数 */
    private Integer totalDefects;

    /** 影响异常数 */
    private Integer totalExceptions;

    /** 受影响总数量(件) */
    private BigDecimal totalImpactQty;

    /** 计划完成时间 */
    private LocalDateTime planCompleteTime;

    /** 实际完成时间 */
    private LocalDateTime actualCompleteTime;

    /** 召回处理结果/总结 */
    private String resultNote;

    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    private Long createdBy;
    private LocalDateTime createdTime;
    private Long updatedBy;
    private LocalDateTime updatedTime;
}
