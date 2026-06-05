package com.mes.masterdata.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.common.response.PageResult;
import com.mes.exceptiontype.repository.ExceptionTypeMapper;
import com.mes.masterdata.domain.entity.*;
import com.mes.masterdata.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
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
        entity.setTenantId("default");
        entity.setCreatedTime(LocalDateTime.now());
        productMapper.insert(entity);
    }

    public void updateProduct(ProductEntity entity) {
        entity.setUpdatedTime(LocalDateTime.now());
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
        entity.setTenantId("default");
        entity.setCreatedTime(LocalDateTime.now());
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
        entity.setTenantId("default");
        entity.setCreatedTime(LocalDateTime.now());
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
        entity.setTenantId("default");
        entity.setCreatedTime(LocalDateTime.now());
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

    // ========== 班组 ==========
    public List<TeamEntity> listAllTeams() {
        return teamMapper.selectList(new LambdaQueryWrapper<TeamEntity>()
                .eq(TeamEntity::getTenantId, "default")
                .eq(TeamEntity::getStatus, "active"));
    }

    // ========== 人员 ==========
    public List<EmployeeEntity> listAllEmployees() {
        return employeeMapper.selectList(new LambdaQueryWrapper<EmployeeEntity>()
                .eq(EmployeeEntity::getTenantId, "default")
                .eq(EmployeeEntity::getStatus, "active"));
    }

    public void createEmployee(EmployeeEntity entity) {
        entity.setTenantId("default");
        entity.setCreatedTime(LocalDateTime.now());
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

    public void createEquipment(EquipmentEntity entity) {
        entity.setTenantId("default");
        entity.setCreatedTime(LocalDateTime.now());
        equipmentMapper.insert(entity);
    }

    public void updateEquipment(EquipmentEntity entity) {
        entity.setUpdatedTime(LocalDateTime.now());
        equipmentMapper.updateById(entity);
    }

    public void deleteEquipment(Long id) {
        equipmentMapper.deleteById(id);
    }
}