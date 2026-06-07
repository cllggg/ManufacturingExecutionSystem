package com.mes.workorder.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 工单工艺路线进度 VO (V3.6)
 * 用于报工时加载工单所属工艺路线 + 各工序累计报工情况 + 当前应进行的工序
 */
@Data
public class RoutingProgressVO {

    /** 工艺路线 ID(可能为 null:工单无产品或无工艺路线) */
    private Long routingId;

    /** 工艺路线名称 */
    private String routingName;

    /** 工艺路线编码 */
    private String routingCode;

    /** 是否存在工艺路线(用于前端判空) */
    private Boolean hasRouting;

    /** 工单计划数量(冗余便于前端计算) */
    private BigDecimal planQty;

    /** 各工序进度明细 */
    private List<OperationProgress> items;

    /** 当前应报工的工序 seq_no(首个非 completed 的工序;全完成返回 null) */
    private Integer currentSeqNo;

    @Data
    public static class OperationProgress {
        private Long id;                  // routing_item.id
        private Integer seqNo;            // 工序序号
        private Long operationId;         // 工序 ID
        private String operationCode;     // 工序编码
        private String operationName;     // 工序名称
        private BigDecimal standardTime;  // 标准工时(分钟)
        private String description;       // 工序说明
        private BigDecimal reportedQty;   // 该工序累计报工数
        private BigDecimal goodQty;       // 累计合格
        private BigDecimal defectQty;     // 累计不良
        private Integer reportCount;      // 报工次数
        /** pending=未开始 in_progress=进行中 completed=已完成 */
        private String status;
        private Boolean isCurrent;        // 是否为当前应报工工序
    }
}
