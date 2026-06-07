package com.mes.masterdata.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.common.response.PageResult;
import com.mes.exceptiontype.repository.ExceptionTypeMapper;
import com.mes.masterdata.domain.entity.*;
import com.mes.masterdata.repository.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MasterDataService {

    private final ProductMapper productMapper;
    private final OperationMapper operationMapper;
    private final RoutingMapper routingMapper;
    private final RoutingItemMapper routingItemMapper;
    private final ProductionLineMapper productionLineMapper;
    private final EquipmentMapper equipmentMapper;
    private final TeamMapper teamMapper;
    private final EmployeeMapper employeeMapper;
    private final DefectCodeMapper defectCodeMapper;
    private final ExceptionTypeMapper exceptionTypeMapper;

    // ========== 产品 ==========
    public PageResult<ProductEntity> pageProduct(int pageNo, int pageSize, String keyword) {
        Page<ProductEntity> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<ProductEntity> wrapper = new LambdaQueryWrapper<ProductEntity>()
                .eq(ProductEntity::getTenantId, "default")
                .and(keyword != null, w -> w.like(ProductEntity::getCode, keyword)
                        .or().like(ProductEntity::getName, keyword))
                .orderByDesc(ProductEntity::getCreatedTime);
        Page<ProductEntity> result = productMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords(), result.getTotal(), pageNo, pageSize);
    }

    public void createProduct(ProductEntity entity) {
        productMapper.insert(entity);
    }

    public void updateProduct(ProductEntity entity) {
        productMapper.updateById(entity);
    }

    public void deleteProduct(Long id) {
        productMapper.deleteById(id);
    }

    // ========== 工序 ==========
    public PageResult<OperationEntity> pageOperation(int pageNo, int pageSize, String keyword) {
        Page<OperationEntity> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<OperationEntity> wrapper = new LambdaQueryWrapper<OperationEntity>()
                .eq(OperationEntity::getTenantId, "default")
                .and(keyword != null, w -> w.like(OperationEntity::getCode, keyword)
                        .or().like(OperationEntity::getName, keyword))
                .orderByDesc(OperationEntity::getCreatedTime);
        return PageResult.of(operationMapper.selectPage(page, wrapper).getRecords(), 0, pageNo, pageSize);
    }

    public void createOperation(OperationEntity entity) {
        operationMapper.insert(entity);
    }

    public void updateOperation(OperationEntity entity) {
        operationMapper.updateById(entity);
    }

    public void deleteOperation(Long id) {
        operationMapper.deleteById(id);
    }

    // ========== 产线 ==========
    public List<ProductionLineEntity> listAllLines() {
        return productionLineMapper.selectList(new LambdaQueryWrapper<ProductionLineEntity>()
                .eq(ProductionLineEntity::getTenantId, "default")
                .eq(ProductionLineEntity::getStatus, "active"));
    }

    public void createLine(ProductionLineEntity entity) {
        productionLineMapper.insert(entity);
    }

    public void updateLine(ProductionLineEntity entity) {
        productionLineMapper.updateById(entity);
    }

    public void deleteLine(Long id) {
        productionLineMapper.deleteById(id);
    }

    // ========== 不良代码 ==========
    public List<DefectCodeEntity> listActiveDefectCodes() {
        return defectCodeMapper.selectList(new LambdaQueryWrapper<DefectCodeEntity>()
                .eq(DefectCodeEntity::getTenantId, "default")
                .eq(DefectCodeEntity::getStatus, "active"));
    }

    public void createDefectCode(DefectCodeEntity entity) {
        defectCodeMapper.insert(entity);
    }

    public void updateDefectCode(DefectCodeEntity entity) {
        defectCodeMapper.updateById(entity);
    }

    public void deleteDefectCode(Long id) {
        defectCodeMapper.deleteById(id);
    }

    // ========== 异常类型 ==========
    public List<com.mes.exceptiontype.domain.entity.ExceptionTypeEntity> listActiveExceptionTypes() {
        return exceptionTypeMapper.selectList(new LambdaQueryWrapper<com.mes.exceptiontype.domain.entity.ExceptionTypeEntity>()
                .eq(com.mes.exceptiontype.domain.entity.ExceptionTypeEntity::getTenantId, "default")
                .eq(com.mes.exceptiontype.domain.entity.ExceptionTypeEntity::getStatus, "active"));
    }

    /** V3.10 - 新增异常类型 */
    public void createExceptionType(com.mes.exceptiontype.domain.entity.ExceptionTypeEntity entity) {
        if (entity.getCode() == null || entity.getCode().isEmpty()) {
            throw new com.mes.common.exception.BizException(com.mes.common.exception.ErrorCode.PARAM_INVALID, "编码不能为空");
        }
        if (entity.getName() == null || entity.getName().isEmpty()) {
            throw new com.mes.common.exception.BizException(com.mes.common.exception.ErrorCode.PARAM_INVALID, "名称不能为空");
        }
        entity.setStatus(entity.getStatus() != null ? entity.getStatus() : "active");
        exceptionTypeMapper.insert(entity);
    }

    /** V3.10 - 更新异常类型 */
    public void updateExceptionType(com.mes.exceptiontype.domain.entity.ExceptionTypeEntity entity) {
        com.mes.exceptiontype.domain.entity.ExceptionTypeEntity orig = exceptionTypeMapper.selectById(entity.getId());
        if (orig == null) {
            throw new com.mes.common.exception.BizException(com.mes.common.exception.ErrorCode.RESOURCE_NOT_FOUND, "异常类型不存在");
        }
        orig.setName(entity.getName());
        orig.setLevel(entity.getLevel());
        orig.setDefaultHandler(entity.getDefaultHandler());
        orig.setTimeoutMinutes(entity.getTimeoutMinutes());
        orig.setDescription(entity.getDescription());
        orig.setStatus(entity.getStatus() != null ? entity.getStatus() : orig.getStatus());
        exceptionTypeMapper.updateById(orig);
    }

    /** V3.10 - 删除异常类型(软删除:停用而非物理删除,避免破坏外键) */
    public void deleteExceptionType(Long id) {
        com.mes.exceptiontype.domain.entity.ExceptionTypeEntity orig = exceptionTypeMapper.selectById(id);
        if (orig == null) {
            throw new com.mes.common.exception.BizException(com.mes.common.exception.ErrorCode.RESOURCE_NOT_FOUND, "异常类型不存在");
        }
        orig.setStatus("inactive");
        exceptionTypeMapper.updateById(orig);
    }

    // ========== 班组 ==========
    public List<TeamEntity> listAllTeams() {
        return teamMapper.selectList(new LambdaQueryWrapper<TeamEntity>()
                .eq(TeamEntity::getTenantId, "default")
                .eq(TeamEntity::getStatus, "active"));
    }

    /** V3.10 - 新增班组 */
    public void createTeam(TeamEntity entity) {
        if (entity.getCode() == null || entity.getCode().isEmpty()) {
            throw new com.mes.common.exception.BizException(com.mes.common.exception.ErrorCode.PARAM_INVALID, "编码不能为空");
        }
        if (entity.getName() == null || entity.getName().isEmpty()) {
            throw new com.mes.common.exception.BizException(com.mes.common.exception.ErrorCode.PARAM_INVALID, "名称不能为空");
        }
        entity.setStatus(entity.getStatus() != null ? entity.getStatus() : "active");
        teamMapper.insert(entity);
    }

    /** V3.10 - 更新班组 */
    public void updateTeam(TeamEntity entity) {
        TeamEntity orig = teamMapper.selectById(entity.getId());
        if (orig == null) {
            throw new com.mes.common.exception.BizException(com.mes.common.exception.ErrorCode.RESOURCE_NOT_FOUND, "班组不存在");
        }
        orig.setName(entity.getName());
        orig.setLineId(entity.getLineId());
        orig.setLeaderId(entity.getLeaderId());
        orig.setStatus(entity.getStatus() != null ? entity.getStatus() : orig.getStatus());
        teamMapper.updateById(orig);
    }

    /** V3.10 - 删除班组(软删除) */
    public void deleteTeam(Long id) {
        TeamEntity orig = teamMapper.selectById(id);
        if (orig == null) {
            throw new com.mes.common.exception.BizException(com.mes.common.exception.ErrorCode.RESOURCE_NOT_FOUND, "班组不存在");
        }
        orig.setStatus("inactive");
        teamMapper.updateById(orig);
    }

    // ========== 人员 ==========
    public List<EmployeeEntity> listAllEmployees() {
        return employeeMapper.selectList(new LambdaQueryWrapper<EmployeeEntity>()
                .eq(EmployeeEntity::getTenantId, "default")
                .eq(EmployeeEntity::getStatus, "active"));
    }

    public void createEmployee(EmployeeEntity entity) {
        employeeMapper.insert(entity);
    }

    public void updateEmployee(EmployeeEntity entity) {
        employeeMapper.updateById(entity);
    }

    public void deleteEmployee(Long id) {
        employeeMapper.deleteById(id);
    }

    // ========== 设备 ==========
    public List<EquipmentEntity> listAllEquipment() {
        return equipmentMapper.selectList(new LambdaQueryWrapper<EquipmentEntity>()
                .eq(EquipmentEntity::getTenantId, "default")
                .eq(EquipmentEntity::getStatus, "active"));
    }

    /**
     * V3.8 - 按产线筛设备(供报工弹窗联动:选中产线后只显示其下属设备)
     */
    public List<EquipmentEntity> listEquipmentByLineId(Long lineId) {
        if (lineId == null) return listAllEquipment();
        return equipmentMapper.selectList(new LambdaQueryWrapper<EquipmentEntity>()
                .eq(EquipmentEntity::getTenantId, "default")
                .eq(EquipmentEntity::getStatus, "active")
                .eq(EquipmentEntity::getLineId, lineId)
                .orderByAsc(EquipmentEntity::getCode));
    }

    public void createEquipment(EquipmentEntity entity) {
        equipmentMapper.insert(entity);
    }

    public void updateEquipment(EquipmentEntity entity) {
        equipmentMapper.updateById(entity);
    }

    public void deleteEquipment(Long id) {
        equipmentMapper.deleteById(id);
    }

    // ========== 工艺路线 (V3.5) ==========

    /**
     * V3.6: 查找产品下启用的工艺路线 + 工序明细
     * 优先取 active 状态;如有多条返回首条;无数据返回 null
     */
    public RoutingWithItemsVO getRoutingByProductId(Long productId) {
        RoutingEntity routing = routingMapper.selectOne(
                new LambdaQueryWrapper<RoutingEntity>()
                        .eq(RoutingEntity::getProductId, productId)
                        .eq(RoutingEntity::getStatus, "active")
                        .orderByDesc(RoutingEntity::getCreatedTime)
                        .last("LIMIT 1"));
        if (routing == null) {
            return null;
        }
        List<RoutingItemEntity> items = routingItemMapper.selectList(
                new LambdaQueryWrapper<RoutingItemEntity>()
                        .eq(RoutingItemEntity::getRoutingId, routing.getId())
                        .orderByAsc(RoutingItemEntity::getSeqNo));
        return new RoutingWithItemsVO(routing, items);
    }

    /** 工艺路线+工序明细组合 VO (V3.6) */
    @Data
    @AllArgsConstructor
    public static class RoutingWithItemsVO {
        private RoutingEntity routing;
        private List<RoutingItemEntity> items;
    }

    public PageResult<RoutingEntity> pageRouting(int pageNo, int pageSize, String keyword) {
        Page<RoutingEntity> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<RoutingEntity> wrapper = new LambdaQueryWrapper<RoutingEntity>()
                .eq(RoutingEntity::getTenantId, "default")
                .and(keyword != null && !keyword.isEmpty(),
                        w -> w.like(RoutingEntity::getCode, keyword)
                                .or().like(RoutingEntity::getName, keyword))
                .orderByDesc(RoutingEntity::getCreatedTime);
        Page<RoutingEntity> result = routingMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords(), result.getTotal(), pageNo, pageSize);
    }

    public RoutingEntity getRoutingDetail(Long id) {
        return routingMapper.selectById(id);
    }

    public List<RoutingItemEntity> listRoutingItems(Long routingId) {
        return routingItemMapper.selectList(
                new LambdaQueryWrapper<RoutingItemEntity>()
                        .eq(RoutingItemEntity::getRoutingId, routingId)
                        .orderByAsc(RoutingItemEntity::getSeqNo));
    }

    public void createRouting(RoutingEntity entity, List<RoutingItemEntity> items) {
        if (entity.getStatus() == null || entity.getStatus().isEmpty()) {
            entity.setStatus("active");
        }
        routingMapper.insert(entity);
        if (items != null) {
            for (RoutingItemEntity it : items) {
                it.setRoutingId(entity.getId());
                routingItemMapper.insert(it);
            }
        }
    }

    public void updateRouting(RoutingEntity entity, List<RoutingItemEntity> items) {
        routingMapper.updateById(entity);
        // 全量替换明细
        routingItemMapper.delete(
                new LambdaQueryWrapper<RoutingItemEntity>().eq(RoutingItemEntity::getRoutingId, entity.getId()));
        if (items != null) {
            for (RoutingItemEntity it : items) {
                it.setId(null);
                it.setRoutingId(entity.getId());
                routingItemMapper.insert(it);
            }
        }
    }

    public void deleteRouting(Long id) {
        routingItemMapper.delete(
                new LambdaQueryWrapper<RoutingItemEntity>().eq(RoutingItemEntity::getRoutingId, id));
        routingMapper.deleteById(id);
    }
}