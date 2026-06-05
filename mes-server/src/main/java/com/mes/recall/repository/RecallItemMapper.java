package com.mes.recall.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.recall.domain.entity.RecallItemEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface RecallItemMapper extends BaseMapper<RecallItemEntity> {

    @Select("SELECT item_type AS itemType, item_id AS itemId, ref_no AS refNo, " +
            "lot_no AS lotNo, snapshot_qty AS snapshotQty, snapshot_status AS snapshotStatus, " +
            "snapshot_meta AS snapshotMeta, included, handle_status AS handleStatus, " +
            "handle_note AS handleNote, handle_time AS handleTime, handled_by AS handledBy " +
            "FROM recall_item WHERE recall_id = #{recallId} ORDER BY item_type, id")
    List<RecallItemEntity> selectByRecallId(@Param("recallId") Long recallId);

    @Select("SELECT item_type AS itemType, COUNT(*) AS cnt " +
            "FROM recall_item WHERE recall_id = #{recallId} AND included = 1 " +
            "GROUP BY item_type")
    List<Map<String, Object>> countByType(@Param("recallId") Long recallId);
}
