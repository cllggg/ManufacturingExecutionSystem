package com.mes.quality.service;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.common.response.PageResult;
import com.mes.common.security.CurrentUser;
import com.mes.common.security.DataScopeHelper;
import com.mes.common.util.RedisSequenceGenerator;
import com.mes.quality.domain.QualityDefectCreateDTO;
import com.mes.quality.domain.entity.QualityDefectEntity;
import com.mes.quality.repository.QualityDefectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QualityDefectService {

    private final QualityDefectMapper defectMapper;
    private final RedisSequenceGenerator redisSequenceGenerator;

    public PageResult<QualityDefectEntity> pageDefects(int pageNo, int pageSize, Long workOrderId, Long defectCodeId) {
        return pageDefects(pageNo, pageSize, workOrderId, defectCodeId, null, null, null, null, null);
    }

    public PageResult<QualityDefectEntity> pageDefects(int pageNo, int pageSize, Long workOrderId, Long defectCodeId,
                                                        String keyword, String responsibilityType, String disposition,
                                                        String startDate, String endDate) {
        Page<QualityDefectEntity> page = new Page<>(pageNo, pageSize);
        QueryWrapper<QualityDefectEntity> qw = new QueryWrapper<>();
        qw.eq("tenant_id", "default");
        if (workOrderId != null) qw.eq("work_order_id", workOrderId);
        if (defectCodeId != null) qw.eq("defect_code_id", defectCodeId);
        if (responsibilityType != null && !responsibilityType.isEmpty()) qw.eq("responsibility_type", responsibilityType);
        if (disposition != null && !disposition.isEmpty()) qw.eq("disposition", disposition);
        if (startDate != null && !startDate.isEmpty()) qw.ge("created_time", parseStart(startDate));
        if (endDate != null && !endDate.isEmpty()) qw.le("created_time", parseEnd(endDate));
        if (keyword != null && !keyword.isEmpty()) {
            qw.and(w -> w.like("defect_record_no", keyword)
                    .or().like("reason_desc", keyword));
        }

        // 行级数据范围：self 看自己上报的，team 看我产线的
        DataScopeHelper.apply(qw, null, "line_id", "created_by", null, true);

        qw.orderByDesc("created_time");
        Page<QualityDefectEntity> result = defectMapper.selectPage(page, qw);
        return PageResult.of(result.getRecords(), result.getTotal(), pageNo, pageSize);
    }

    private LocalDateTime parseStart(String s) {
        try {
            return LocalDate.parse(s).atStartOfDay();
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDateTime parseEnd(String s) {
        try {
            return LocalDate.parse(s).atTime(23, 59, 59);
        } catch (Exception e) {
            return null;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public QualityDefectEntity createDefect(QualityDefectCreateDTO dto) {
        QualityDefectEntity entity = new QualityDefectEntity();
        entity.setDefectRecordNo(generateDefectNo());
        entity.setWorkOrderId(dto.getWorkOrderId());
        entity.setReportId(dto.getReportId());
        entity.setDefectCodeId(dto.getDefectCodeId());
        entity.setDefectQty(dto.getDefectQty());
        entity.setResponsibilityType(dto.getResponsibilityType());
        entity.setDisposition(dto.getDisposition());
        entity.setReasonDesc(dto.getReasonDesc());
        entity.setOperationId(dto.getOperationId());
        entity.setLineId(dto.getLineId());
        entity.setStationId(dto.getStationId());
        entity.setEquipmentId(dto.getEquipmentId());
        entity.setAttachmentUrl(dto.getAttachmentUrl());
        // V3.3 严重度 / 批次号 / 返工状态
        entity.setSeverity(dto.getSeverity() != null ? dto.getSeverity() : "minor");
        entity.setLotNo(dto.getLotNo());
        entity.setReworkStatus(dto.getReworkStatus() != null ? dto.getReworkStatus() : "none");
        entity.setReworkBy(dto.getReworkBy());
        entity.setReworkTime(dto.getReworkTime());
        entity.setReworkResult(dto.getReworkResult());
        entity.setAutoFromReport(dto.getAutoFromReport() != null && dto.getAutoFromReport());
        entity.setTenantId("default");
        entity.setCreatedBy(CurrentUser.id());
        entity.setCreatedTime(LocalDateTime.now());
        defectMapper.insert(entity);
        log.info("Defect recorded: no={}, woId={}, codeId={}, qty={}",
                entity.getDefectRecordNo(), dto.getWorkOrderId(), dto.getDefectCodeId(), dto.getDefectQty());
        return entity;
    }

    /**
     * V3.3 - 报工自动创建不良(disposition=pending 待用户补充)
     * 与 createDefect 的区别：
     * 1) 允许 defectCodeId=1 占位(因报工时无不良代码,前端弹窗会强制让用户选真实代码并更新)
     * 2) 强制 disposition=pending
     * 3) autoFromReport=true 用于前端 UI 提示「由报工自动生成,请补充」
     * 4) 不强制 rework 字段
     */
    @Transactional(rollbackFor = Exception.class)
    public QualityDefectEntity createDefectFromReport(QualityDefectCreateDTO dto) {
        // 强制设置 disposition = pending 防止滥用
        dto.setDisposition("pending");
        // rework 状态固定为 none（pending 阶段）
        dto.setReworkStatus("none");
        // 自动生成的标记 - 用 setter 强制
        try {
            var field = QualityDefectCreateDTO.class.getDeclaredField("autoFromReport");
            field.setAccessible(true);
            field.set(dto, Boolean.TRUE);
        } catch (Exception e) {
            // 已在 DTO 上设置,ignore
        }
        return createDefect(dto);
    }

    /**
     * V3.3 - 返工闭环:复检
     * disposition=rework 的不良,必须完成返工闭环(填 reworkStatus + reworkBy + reworkTime + reworkResult)
     * 状态机: none → in_progress → completed / failed
     */
    @Transactional(rollbackFor = Exception.class)
    public QualityDefectEntity closeRework(Long defectId, String reworkStatus, String reworkResult, Long reworkBy) {
        QualityDefectEntity entity = defectMapper.selectById(defectId);
        if (entity == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "不良记录不存在");
        if (!"rework".equals(entity.getDisposition())) {
            throw new BizException(ErrorCode.BIZ_RULE_ERROR, "只有处置方式为「返工」的不良才能走返工闭环");
        }
        if (reworkStatus == null
                || !(reworkStatus.equals("in_progress") || reworkStatus.equals("completed") || reworkStatus.equals("failed"))) {
            throw new BizException(ErrorCode.PARAM_INVALID, "返工状态必须为 in_progress/completed/failed");
        }
        if ("completed".equals(reworkStatus) && (reworkResult == null || reworkResult.trim().isEmpty())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "完成返工时必须填写复检结论");
        }
        entity.setReworkStatus(reworkStatus);
        entity.setReworkResult(reworkResult);
        entity.setReworkBy(reworkBy != null ? reworkBy : 1L);
        entity.setReworkTime(LocalDateTime.now());
        defectMapper.updateById(entity);
        log.info("Defect rework closed: defectNo={}, status={}, result={}",
                entity.getDefectRecordNo(), reworkStatus, reworkResult);
        return entity;
    }

    /**
     * 获取不良TOP统计
     */
    public List<Map<String, Object>> getDefectTop(int topN) {
        return defectMapper.selectDefectTop("default", Math.min(topN, 100));
    }

    /**
     * 不良记录聚合统计（按与列表相同的筛选条件，但不分页，返回全量聚合）
     * 返回 totalCount（记录数）/ totalDefectQty（总件数）/ reworkCount（待返工记录数）/ scrapCount（已报废记录数）
     */
    public Map<String, Object> statsDefects(String keyword, String responsibilityType, String disposition,
                                            String startDate, String endDate) {
        QueryWrapper<QualityDefectEntity> qw = new QueryWrapper<>();
        qw.eq("tenant_id", "default");
        if (responsibilityType != null && !responsibilityType.isEmpty()) qw.eq("responsibility_type", responsibilityType);
        if (disposition != null && !disposition.isEmpty()) qw.eq("disposition", disposition);
        if (startDate != null && !startDate.isEmpty()) qw.ge("created_time", parseStart(startDate));
        if (endDate != null && !endDate.isEmpty()) qw.le("created_time", parseEnd(endDate));
        if (keyword != null && !keyword.isEmpty()) {
            qw.and(w -> w.like("defect_record_no", keyword)
                    .or().like("reason_desc", keyword));
        }
        // 行级数据范围：self 看自己上报的，team 看我产线的
        DataScopeHelper.apply(qw, null, "line_id", "created_by", null, true);

        // totalCount：总记录数
        Long totalCount = defectMapper.selectCount(qw);
        // totalDefectQty：不良总件数（不分组求和）
        QueryWrapper<QualityDefectEntity> sumQw = qw.clone();
        sumQw.select("COALESCE(SUM(defect_qty), 0) AS totalDefectQty");
        java.util.List<Map<String, Object>> sumRows = defectMapper.selectMaps(sumQw);
        java.math.BigDecimal totalDefectQty = java.math.BigDecimal.ZERO;
        if (!sumRows.isEmpty() && sumRows.get(0) != null) {
            Object v = sumRows.get(0).get("totalDefectQty");
            if (v != null) totalDefectQty = new java.math.BigDecimal(v.toString());
        }
        // reworkCount：disposition = 'rework' 的记录数
        QueryWrapper<QualityDefectEntity> reworkQw = qw.clone();
        reworkQw.eq("disposition", "rework");
        Long reworkCount = defectMapper.selectCount(reworkQw);
        // scrapCount：disposition = 'scrap' 的记录数
        QueryWrapper<QualityDefectEntity> scrapQw = qw.clone();
        scrapQw.eq("disposition", "scrap");
        Long scrapCount = defectMapper.selectCount(scrapQw);

        java.util.Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("totalCount", totalCount == null ? 0L : totalCount);
        data.put("totalDefectQty", totalDefectQty);
        data.put("reworkCount", reworkCount == null ? 0L : reworkCount);
        data.put("scrapCount", scrapCount == null ? 0L : scrapCount);
        return data;
    }

    private String generateDefectNo() {
        return redisSequenceGenerator.generate("DF", 4);
    }
}