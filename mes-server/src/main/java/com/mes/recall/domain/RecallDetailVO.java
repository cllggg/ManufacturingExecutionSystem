package com.mes.recall.domain;

import com.mes.recall.domain.entity.RecallItemEntity;
import com.mes.recall.domain.entity.RecallRecordEntity;
import lombok.Data;

import java.util.List;

/**
 * 召回单详情 VO
 * 由 RecallService.getDetail(id) 返回
 */
@Data
public class RecallDetailVO {

    private RecallRecordEntity record;

    private List<RecallItemEntity> items;

    /** 进度统计(按 itemType + handleStatus 聚合) */
    private ProgressSummary progress;

    @Data
    public static class ProgressSummary {
        private int total;
        private int pending;
        private int inProgress;
        private int handled;
        private int skipped;
        /** 完成率 0-100 */
        private int completionRate;
    }
}
