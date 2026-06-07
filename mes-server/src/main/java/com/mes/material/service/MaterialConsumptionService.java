package com.mes.material.service;

import com.mes.common.security.CurrentUser;
import com.mes.material.domain.MaterialInputDTO;
import com.mes.material.domain.entity.MaterialConsumptionEntity;
import com.mes.material.repository.MaterialConsumptionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 物料消耗服务 - V4.0
 * 记录报工时的物料投料消耗，支持投入产出比分析
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialConsumptionService {

    private final MaterialConsumptionMapper materialConsumptionMapper;

    private static final String TENANT_ID = "default";

    /**
     * 批量记录物料消耗（与报工关联）
     */
    @Transactional(rollbackFor = Exception.class)
    public void recordConsumption(Long reportId, Long workOrderId, Long operationId, List<MaterialInputDTO> materials) {
        if (materials == null || materials.isEmpty()) return;

        for (MaterialInputDTO dto : materials) {
            MaterialConsumptionEntity entity = new MaterialConsumptionEntity();
            entity.setReportId(reportId);
            entity.setWorkOrderId(workOrderId);
            entity.setOperationId(operationId);
            entity.setMaterialCode(dto.getMaterialCode());
            entity.setMaterialName(dto.getMaterialName());
            entity.setMaterialLotNo(dto.getMaterialLotNo());
            entity.setConsumptionQty(dto.getConsumptionQty());
            entity.setUnit(dto.getUnit());
            entity.setStandardQty(dto.getStandardQty() != null ? dto.getStandardQty() : BigDecimal.ZERO);
            // 计算偏差
            BigDecimal standard = entity.getStandardQty();
            BigDecimal actual = entity.getConsumptionQty() != null ? entity.getConsumptionQty() : BigDecimal.ZERO;
            entity.setDeviationQty(actual.subtract(standard));
            entity.setRemark(dto.getRemark());
            entity.setTenantId(TENANT_ID);
            entity.setCreatedBy(CurrentUser.id());
            entity.setCreatedTime(LocalDateTime.now());
            materialConsumptionMapper.insert(entity);
        }
        log.info("Material consumption recorded: reportId={}, materials={}", reportId, materials.size());
    }

    /**
     * 查询报工关联的物料消耗列表
     */
    public List<MaterialConsumptionEntity> getByReportId(Long reportId) {
        return materialConsumptionMapper.selectByReportId(reportId);
    }

    /**
     * 按工单统计物料消耗汇总
     */
    public List<Map<String, Object>> sumByWorkOrder(Long workOrderId) {
        return materialConsumptionMapper.sumByWorkOrder(workOrderId);
    }

    /**
     * 查询物料消耗偏差（实际 vs 标准），用于投入产出分析
     */
    public List<Map<String, Object>> deviationByWorkOrder(Long workOrderId) {
        return materialConsumptionMapper.deviationByWorkOrder(workOrderId);
    }

    /**
     * 删除报工关联的所有物料消耗记录
     */
    public void deleteByReportId(Long reportId) {
        materialConsumptionMapper.deleteByReportId(reportId);
    }
}