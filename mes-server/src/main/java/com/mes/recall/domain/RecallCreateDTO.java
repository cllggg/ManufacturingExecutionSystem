package com.mes.recall.domain;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 召回单创建 DTO
 * 由前端"批次召回向导"在第 4 步填写后提交
 */
@Data
public class RecallCreateDTO {

    /** 必填：批次号 */
    @NotBlank(message = "批次号不能为空")
    @Size(max = 50)
    private String lotNo;

    /** 必填：召回级别 urgent/high/normal */
    @NotBlank(message = "召回级别不能为空")
    private String level;

    /** 必填：召回原因 */
    @NotBlank(message = "召回原因不能为空")
    @Size(max = 500)
    private String reason;

    /** 原因类型: customer_complaint/quality_risk/regulatory/supplier */
    private String reasonType;

    /** 负责人 user_id */
    private Long ownerId;

    /** 负责人姓名(冗余) */
    private String ownerName;

    /** 通知范围(角色/部门/用户,逗号分隔) */
    private String notifyScope;

    /** 计划完成时间 */
    private LocalDateTime planCompleteTime;

    /** 待召回明细子集(用户勾选) */
    private List<RecallItemInput> items;

    @Data
    public static class RecallItemInput {
        /** 明细类型 work_order/report/defect/exception */
        private String itemType;
        /** 原表主键 */
        private Long itemId;
        /** 是否纳入召回(默认 true) */
        private Boolean included = Boolean.TRUE;
    }
}
