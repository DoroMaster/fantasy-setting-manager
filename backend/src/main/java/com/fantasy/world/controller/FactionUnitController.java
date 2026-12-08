package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.EquipmentCraftRequest;
import com.fantasy.world.dto.FactionResourceUpdate;
import com.fantasy.world.dto.UnitCraftRequest;
import com.fantasy.world.dto.UnitDeriveRequest;
import com.fantasy.world.dto.UnitImportRequest;
import com.fantasy.world.entity.FactionEquipment;
import com.fantasy.world.entity.FactionResource;
import com.fantasy.world.entity.FactionUnit;
import com.fantasy.world.service.FactionUnitService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 阵营单位库 / 装备库 / 资源库存 REST 接口 */
@RestController
@RequestMapping("/api/factions")
@RequiredArgsConstructor
public class FactionUnitController {

    private final FactionUnitService factionUnitService;

    // ==================== 资源库存 ====================
    @GetMapping("/{id}/resources")
    public Result<List<FactionResource>> listResources(@PathVariable Long id) {
        return Result.ok(factionUnitService.listResources(id));
    }

    @PutMapping("/{id}/resources")
    public Result<List<FactionResource>> saveResources(@PathVariable Long id,
                                                       @RequestBody FactionResourceUpdate update) {
        return Result.ok(factionUnitService.saveResources(id, update));
    }

    // ==================== 图纸 ====================
    /** 当前阵营已解锁且时代达标的图纸 ID，type 可传 EQUIPMENT / UNIT */
    @GetMapping("/{id}/available-blueprints")
    public Result<List<Long>> listAvailableBlueprints(@PathVariable Long id,
                                                      @RequestParam(required = false) String type) {
        return Result.ok(factionUnitService.listAvailableBlueprintIds(id, type));
    }

    /** 当前阵营已满足科技 / 文化解锁需求的装备强化 ID，category 可进一步按装备类别过滤 */
    @GetMapping("/{id}/available-enhancements")
    public Result<List<Long>> listAvailableEnhancements(@PathVariable Long id,
                                                        @RequestParam(required = false) String category) {
        return Result.ok(factionUnitService.listAvailableEnhancementIds(id, category));
    }

    // ==================== 装备库 ====================
    @GetMapping("/{id}/equipments")
    public Result<List<FactionEquipment>> listEquipments(@PathVariable Long id) {
        return Result.ok(factionUnitService.listEquipments(id));
    }

    /** 兼容旧客户端：明确拒绝手动新建，装备仅能由图纸制造产出 */
    @PostMapping("/{id}/equipments")
    public Result<FactionEquipment> createEquipmentDisabled(@PathVariable Long id,
                                                            @RequestBody(required = false) FactionEquipment equipment) {
        throw new IllegalArgumentException("阵营装备仅可通过装备制造图纸产出，不支持手动新建");
    }

    @PutMapping("/{id}/equipments/{equipmentId}")
    public Result<FactionEquipment> updateEquipment(@PathVariable Long id, @PathVariable Long equipmentId,
                                                    @RequestBody FactionEquipment equipment) {
        return Result.ok(factionUnitService.updateEquipment(id, equipmentId, equipment));
    }

    @DeleteMapping("/{id}/equipments/{equipmentId}")
    public Result<Void> deleteEquipment(@PathVariable Long id, @PathVariable Long equipmentId) {
        factionUnitService.deleteEquipment(id, equipmentId);
        return Result.ok();
    }

    @PostMapping("/{id}/equipments/craft")
    public Result<FactionEquipment> craftEquipment(@PathVariable Long id,
                                                   @RequestBody EquipmentCraftRequest request) {
        return Result.ok(factionUnitService.craftEquipment(id, request));
    }

    // ==================== 单位库 ====================
    @GetMapping("/{id}/units")
    public Result<List<FactionUnit>> listUnits(@PathVariable Long id) {
        return Result.ok(factionUnitService.listUnits(id));
    }

    @PostMapping("/{id}/units")
    public Result<FactionUnit> createUnit(@PathVariable Long id, @RequestBody FactionUnit unit) {
        return Result.ok(factionUnitService.createUnit(id, unit));
    }

    @PutMapping("/{id}/units/{unitId}")
    public Result<FactionUnit> updateUnit(@PathVariable Long id, @PathVariable Long unitId,
                                          @RequestBody FactionUnit unit) {
        return Result.ok(factionUnitService.updateUnit(id, unitId, unit));
    }

    @DeleteMapping("/{id}/units/{unitId}")
    public Result<Void> deleteUnit(@PathVariable Long id, @PathVariable Long unitId) {
        factionUnitService.deleteUnit(id, unitId);
        return Result.ok();
    }

    @PostMapping("/{id}/units/derive")
    public Result<FactionUnit> deriveUnit(@PathVariable Long id, @RequestBody UnitDeriveRequest request) {
        return Result.ok(factionUnitService.deriveUnit(id, request));
    }

    @PostMapping("/{id}/units/craft")
    public Result<FactionUnit> craftUnit(@PathVariable Long id, @RequestBody UnitCraftRequest request) {
        return Result.ok(factionUnitService.craftUnit(id, request));
    }

    @PostMapping("/{id}/units/import")
    public Result<FactionUnit> importUnit(@PathVariable Long id, @RequestBody UnitImportRequest request) {
        return Result.ok(factionUnitService.importUnit(id, request == null ? null : request.getUnitId()));
    }
}
