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

    @PostMapping("/exception-types")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> createExceptionType(@RequestBody com.mes.exceptiontype.domain.entity.ExceptionTypeEntity entity) {
        masterDataService.createExceptionType(entity);
        return R.ok();
    }

    @PutMapping("/exception-types/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> updateExceptionType(@PathVariable Long id, @RequestBody com.mes.exceptiontype.domain.entity.ExceptionTypeEntity entity) {
        entity.setId(id);
        masterDataService.updateExceptionType(entity);
        return R.ok();
    }

    @DeleteMapping("/exception-types/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> deleteExceptionType(@PathVariable Long id) {
        masterDataService.deleteExceptionType(id);
        return R.ok();
    }

    // ========== 班组 ==========
    @GetMapping("/teams")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<List<TeamEntity>> listTeams() {
        return R.ok(masterDataService.listAllTeams());
    }

    @PostMapping("/teams")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> createTeam(@RequestBody TeamEntity entity) {
        masterDataService.createTeam(entity);
        return R.ok();
    }

    @PutMapping("/teams/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> updateTeam(@PathVariable Long id, @RequestBody TeamEntity entity) {
        entity.setId(id);
        masterDataService.updateTeam(entity);
        return R.ok();
    }

    @DeleteMapping("/teams/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> deleteTeam(@PathVariable Long id) {
        masterDataService.deleteTeam(id);
        return R.ok();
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

    /**
     * V3.8 - 按产线筛设备(供报工弹窗联动:选中产线后只显示其下属设备)
     * lineId 不传则返回全部 active 设备
     */
    @GetMapping("/equipment/by-line")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*') or hasAuthority('report:view') or hasAuthority('*:*:*')")
    public R<List<EquipmentEntity>> listEquipmentByLine(@RequestParam(required = false) Long lineId) {
        return R.ok(masterDataService.listEquipmentByLineId(lineId));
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

    // ========== 工艺路线 (V3.5) ==========
    @GetMapping("/routings")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<com.mes.common.response.PageResult<RoutingEntity>> pageRoutings(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String keyword) {
        return R.ok(masterDataService.pageRouting(pageNo, pageSize, keyword));
    }

    @GetMapping("/routings/{id}")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<RoutingEntity> getRouting(@PathVariable Long id) {
        return R.ok(masterDataService.getRoutingDetail(id));
    }

    @GetMapping("/routings/{id}/items")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*')")
    public R<List<RoutingItemEntity>> listRoutingItems(@PathVariable Long id) {
        return R.ok(masterDataService.listRoutingItems(id));
    }

    /**
     * V3.6: 根据产品 ID 查找该产品启用的工艺路线 + 工序明细
     * 用于报工时自动加载工艺路线。
     */
    @GetMapping("/routings/by-product/{productId}")
    @PreAuthorize("hasAuthority('masterData:view') or hasAuthority('*:*:*') or hasAuthority('report:view')")
    public R<com.mes.masterdata.service.MasterDataService.RoutingWithItemsVO> getRoutingByProductId(
            @PathVariable Long productId) {
        return R.ok(masterDataService.getRoutingByProductId(productId));
    }

    @PostMapping("/routings")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> createRouting(@RequestBody com.mes.masterdata.domain.RoutingRequestDTO req) {
        masterDataService.createRouting(req.getRouting(), req.getItems());
        return R.ok();
    }

    @PutMapping("/routings/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> updateRouting(@PathVariable Long id, @RequestBody com.mes.masterdata.domain.RoutingRequestDTO req) {
        req.getRouting().setId(id);
        masterDataService.updateRouting(req.getRouting(), req.getItems());
        return R.ok();
    }

    @DeleteMapping("/routings/{id}")
    @PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")
    public R<Void> deleteRouting(@PathVariable Long id) {
        masterDataService.deleteRouting(id);
        return R.ok();
    }
}
