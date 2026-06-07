package com.mes.serialnumber.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.common.response.PageResult;
import com.mes.serialnumber.domain.SerialNumberDTOs;
import com.mes.serialnumber.domain.entity.SerialNumberEntity;
import com.mes.serialnumber.repository.SerialNumberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SerialNumberService extends ServiceImpl<SerialNumberMapper, SerialNumberEntity> {

    private final SerialNumberMapper serialNumberMapper;

    @Transactional
    public Long create(SerialNumberDTOs.CreateRequest req) {
        validateUnique(req.getSerialNo());
        SerialNumberEntity e = new SerialNumberEntity();
        e.setSerialNo(req.getSerialNo());
        e.setProductId(req.getProductId());
        e.setWorkOrderId(req.getWorkOrderId());
        e.setReportId(req.getReportId());
        e.setLotNo(req.getLotNo());
        e.setLineId(req.getLineId());
        e.setQualityStatus(req.getQualityStatus() == null ? "good" : req.getQualityStatus());
        e.setStatus("produced");
        e.setProducedTime(LocalDateTime.now());
        e.setTenantId("default");
        e.setCustomer(req.getCustomer());
        e.setRemark(req.getRemark());
        serialNumberMapper.insert(e);
        return e.getId();
    }

    @Transactional
    public int batchCreate(SerialNumberDTOs.BatchCreateRequest req) {
        if (req.getSerialNos() == null || req.getSerialNos().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "序列号列表不能为空");
        }
        List<String> serialNos = req.getSerialNos();
        
        // 批量查询已存在的序列号，避免逐条查询
        Set<String> existingNos = new HashSet<>(serialNumberMapper.selectList(
                new LambdaQueryWrapper<SerialNumberEntity>()
                        .select(SerialNumberEntity::getSerialNo)
                        .in(SerialNumberEntity::getSerialNo, serialNos))
                .stream().map(SerialNumberEntity::getSerialNo).toList());
        
        // 过滤出需要新建的序列号
        List<SerialNumberEntity> entities = serialNos.stream()
                .filter(sn -> !existingNos.contains(sn))
                .map(sn -> {
                    SerialNumberEntity e = new SerialNumberEntity();
                    e.setSerialNo(sn);
                    e.setProductId(req.getProductId());
                    e.setWorkOrderId(req.getWorkOrderId());
                    e.setReportId(req.getReportId());
                    e.setLotNo(req.getLotNo());
                    e.setLineId(req.getLineId());
                    e.setQualityStatus(req.getQualityStatus() == null ? "good" : req.getQualityStatus());
                    e.setStatus("produced");
                    e.setProducedTime(LocalDateTime.now());
                    e.setTenantId("default");
                    return e;
                }).toList();
        
        if (entities.isEmpty()) return 0;
        
        // 批量插入，利用 MyBatis-Plus saveBatch 减少数据库交互
        try {
            saveBatch(entities, entities.size());
            return entities.size();
        } catch (DuplicateKeyException ignored) {
            // 并发插入导致的重复，逐条重试
            int ok = 0;
            for (SerialNumberEntity e : entities) {
                try {
                    save(e);
                    ok++;
                } catch (DuplicateKeyException ignored2) {
                    // 跳过重复
                }
            }
            return ok;
        }
    }

    public PageResult<SerialNumberEntity> page(SerialNumberDTOs.QueryRequest req) {
        LambdaQueryWrapper<SerialNumberEntity> w = new LambdaQueryWrapper<>();
        w.eq(SerialNumberEntity::getTenantId, "default");
        if (req.getKeyword() != null && !req.getKeyword().isBlank()) {
            w.like(SerialNumberEntity::getSerialNo, req.getKeyword().trim());
        }
        if (req.getProductId() != null) w.eq(SerialNumberEntity::getProductId, req.getProductId());
        if (req.getWorkOrderId() != null) w.eq(SerialNumberEntity::getWorkOrderId, req.getWorkOrderId());
        if (req.getLotNo() != null && !req.getLotNo().isBlank()) w.eq(SerialNumberEntity::getLotNo, req.getLotNo().trim());
        if (req.getStatus() != null && !req.getStatus().isBlank()) w.eq(SerialNumberEntity::getStatus, req.getStatus());
        if (req.getQualityStatus() != null && !req.getQualityStatus().isBlank()) w.eq(SerialNumberEntity::getQualityStatus, req.getQualityStatus());
        w.orderByDesc(SerialNumberEntity::getCreatedTime);
        Page<SerialNumberEntity> p = serialNumberMapper.selectPage(
                Page.of(req.getPageNum(), req.getPageSize()), w);
        return PageResult.of(p.getRecords(), p.getTotal(), (int) p.getCurrent(), (int) p.getSize());
    }

    public SerialNumberEntity findByNo(String serialNo) {
        return serialNumberMapper.selectOne(
                new LambdaQueryWrapper<SerialNumberEntity>()
                        .eq(SerialNumberEntity::getTenantId, "default")
                        .eq(SerialNumberEntity::getSerialNo, serialNo)
                        .last("LIMIT 1"));
    }

    public List<SerialNumberEntity> findByWorkOrder(Long workOrderId) {
        return serialNumberMapper.selectList(
                new LambdaQueryWrapper<SerialNumberEntity>()
                        .eq(SerialNumberEntity::getWorkOrderId, workOrderId)
                        .orderByAsc(SerialNumberEntity::getSerialNo));
    }

    public List<SerialNumberEntity> findByLot(String lotNo) {
        return serialNumberMapper.selectList(
                new LambdaQueryWrapper<SerialNumberEntity>()
                        .eq(SerialNumberEntity::getLotNo, lotNo)
                        .orderByAsc(SerialNumberEntity::getSerialNo));
    }

    @Transactional
    public void updateStatus(Long id, String status, String qualityStatus) {
        SerialNumberEntity e = serialNumberMapper.selectById(id);
        if (e == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "序列号不存在");
        if (status != null) e.setStatus(status);
        if (qualityStatus != null) e.setQualityStatus(qualityStatus);
        if ("inspected".equals(status) && e.getInspectedTime() == null) e.setInspectedTime(LocalDateTime.now());
        if ("shipped".equals(status) && e.getShippedTime() == null) e.setShippedTime(LocalDateTime.now());
        serialNumberMapper.updateById(e);
    }

    @Transactional
    public int batchMarkByLot(String lotNo, String status, String qualityStatus) {
        List<SerialNumberEntity> list = findByLot(lotNo);
        int n = 0;
        for (SerialNumberEntity e : list) {
            if (status != null) e.setStatus(status);
            if (qualityStatus != null) e.setQualityStatus(qualityStatus);
            if ("recalled".equals(status)) e.setStatus("recalled");
            serialNumberMapper.updateById(e);
            n++;
        }
        return n;
    }

    private boolean exists(String serialNo) {
        return serialNumberMapper.selectCount(
                new LambdaQueryWrapper<SerialNumberEntity>()
                        .eq(SerialNumberEntity::getSerialNo, serialNo)) > 0;
    }

    private void validateUnique(String serialNo) {
        if (exists(serialNo)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "序列号[" + serialNo + "]已存在");
        }
    }
}
