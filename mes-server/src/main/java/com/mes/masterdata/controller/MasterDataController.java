package com.mes.masterdata.controller;

import com.mes.common.response.R;
import com.mes.masterdata.domain.entity.*;
import com.mes.masterdata.service.MasterDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/master-data")
@RequiredArgsConstructor
public class MasterDataController {

    private final MasterDataService masterDataService;

    // ========== 产品 ==========
    @GetMapping("/products")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<com.mes.common.response.PageResult<ProductEntity>> pageProducts(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String keyword) {
        return R.ok(masterDataService.pageProduct(pageNo, pageSize, keyword));
    }

    @PostMapping("/products")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> createProduct(@RequestBody ProductEntity entity) {
        masterDataService.createProduct(entity);
        return R.ok();
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> updateProduct(@PathVariable Long id, @RequestBody ProductEntity entity) {
        entity.setId(id);
        masterDataService.updateProduct(entity);
        return R.ok();
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> deleteProduct(@PathVariable Long id) {
        masterDataService.deleteProduct(id);
        return R.ok();
    }

    // ========== 工序 ==========
    @GetMapping("/operations")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<com.mes.common.response.PageResult<OperationEntity>> pageOperations(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String keyword) {
        return R.ok(masterDataService.pageOperation(pageNo, pageSize, keyword));
    }

    @PostMapping("/operations")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> createOperation(@RequestBody OperationEntity entity) {
        masterDataService.createOperation(entity);
        return R.ok();
    }

    @PutMapping("/operations/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> updateOperation(@PathVariable Long id, @RequestBody OperationEntity entity) {
        entity.setId(id);
        masterDataService.updateOperation(entity);
        return R.ok();
    }

    @DeleteMapping("/operations/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> deleteOperation(@PathVariable Long id) {
        masterDataService.deleteOperation(id);
        return R.ok();
    }

    // ========== 产线 ==========
    @GetMapping("/lines")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<List<ProductionLineEntity>> listLines() {
        return R.ok(masterDataService.listAllLines());
    }

    @PostMapping("/lines")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> createLine(@RequestBody ProductionLineEntity entity) {
        masterDataService.createLine(entity);
        return R.ok();
    }

    @PutMapping("/lines/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> updateLine(@PathVariable Long id, @RequestBody ProductionLineEntity entity) {
        entity.setId(id);
        masterDataService.updateLine(entity);
        return R.ok();
    }

    @DeleteMapping("/lines/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> deleteLine(@PathVariable Long id) {
        masterDataService.deleteLine(id);
        return R.ok();
    }

    // ========== 不良代码 ==========
    @GetMapping("/defect-codes")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<List<DefectCodeEntity>> listDefectCodes() {
        return R.ok(masterDataService.listActiveDefectCodes());
    }

    @PostMapping("/defect-codes")
    @PreAuthorize("hasAuthority('defectCode:edit') or hasAuthority('*:*:*')")
    public R<Void> createDefectCode(@RequestBody DefectCodeEntity entity) {
        masterDataService.createDefectCode(entity);
        return R.ok();
    }

    @PutMapping("/defect-codes/{id}")
    @PreAuthorize("hasAuthority('defectCode:edit') or hasAuthority('*:*:*')")
    public R<Void> updateDefectCode(@PathVariable Long id, @RequestBody DefectCodeEntity entity) {
        entity.setId(id);
        masterDataService.updateDefectCode(entity);
        return R.ok();
    }

    @DeleteMapping("/defect-codes/{id}")
    @PreAuthorize("hasAuthority('defectCode:edit') or hasAuthority('*:*:*')")
    public R<Void> deleteDefectCode(@PathVariable Long id) {
        masterDataService.deleteDefectCode(id);
        return R.ok();
    }

    // ========== 异常类型 ==========
    @GetMapping("/exception-types")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<List<com.mes.exceptiontype.domain.entity.ExceptionTypeEntity>> listExceptionTypes() {
        return R.ok(masterDataService.listActiveExceptionTypes());
    }

    // ========== 班组 ==========
    @GetMapping("/teams")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<List<TeamEntity>> listTeams() {
        return R.ok(masterDataService.listAllTeams());
    }

    // ========== 人员 ==========
    @GetMapping("/employees")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<List<EmployeeEntity>> listEmployees() {
        return R.ok(masterDataService.listAllEmployees());
    }

    @PostMapping("/employees")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> createEmployee(@RequestBody EmployeeEntity entity) {
        masterDataService.createEmployee(entity);
        return R.ok();
    }

    @PutMapping("/employees/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> updateEmployee(@PathVariable Long id, @RequestBody EmployeeEntity entity) {
        entity.setId(id);
        masterDataService.updateEmployee(entity);
        return R.ok();
    }

    @DeleteMapping("/employees/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> deleteEmployee(@PathVariable Long id) {
        masterDataService.deleteEmployee(id);
        return R.ok();
    }

    // ========== 设备 ==========
    @GetMapping("/equipment")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<List<EquipmentEntity>> listEquipment() {
        return R.ok(masterDataService.listAllEquipment());
    }

    @PostMapping("/equipment")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> createEquipment(@RequestBody EquipmentEntity entity) {
        masterDataService.createEquipment(entity);
        return R.ok();
    }

    @PutMapping("/equipment/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> updateEquipment(@PathVariable Long id, @RequestBody EquipmentEntity entity) {
        entity.setId(id);
        masterDataService.updateEquipment(entity);
        return R.ok();
    }

    @DeleteMapping("/equipment/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> deleteEquipment(@PathVariable Long id) {
        masterDataService.deleteEquipment(id);
        return R.ok();
    }
}
