package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.SettlementBuildingRequest;
import com.fantasy.world.dto.SettlementCellsRequest;
import com.fantasy.world.entity.SettlementBuilding;
import com.fantasy.world.entity.SettlementDistrict;
import com.fantasy.world.entity.SettlementMap;
import com.fantasy.world.entity.SettlementMapCell;
import com.fantasy.world.service.SettlementMapService;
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
import java.util.Map;

/** 定居点地图 REST 接口：编辑格子地形地貌，并放置全局或地图内自定义建筑。 */
@RestController
@RequestMapping("/api/settlement-map")
@RequiredArgsConstructor
public class SettlementMapController {

    private final SettlementMapService settlementMapService;

    @GetMapping("/maps")
    public Result<List<SettlementMap>> listMaps(@RequestParam Long worldId) {
        return Result.ok(settlementMapService.listMaps(worldId));
    }

    @PostMapping("/worlds/{worldId}/settlements/{settlementId}/ensure")
    public Result<SettlementMap> ensureMap(@PathVariable Long worldId, @PathVariable Long settlementId) {
        return Result.ok(settlementMapService.ensureMap(worldId, settlementId));
    }

    /** 世界地图占格或地形变化后，重新按世界地图预设当前定居点地图 */
    @PostMapping("/maps/{mapId}/resync")
    public Result<SettlementMap> resyncMap(@PathVariable Long mapId) {
        return Result.ok(settlementMapService.resyncMap(mapId));
    }

    @GetMapping("/maps/{mapId}")
    public Result<SettlementMap> getMap(@PathVariable Long mapId) {
        return Result.ok(settlementMapService.getMap(mapId));
    }

    @GetMapping("/maps/{mapId}/cells")
    public Result<List<SettlementMapCell>> listCells(@PathVariable Long mapId) {
        return Result.ok(settlementMapService.listCells(mapId));
    }

    @PutMapping("/maps/{mapId}/cells")
    public Result<Integer> updateCells(@PathVariable Long mapId, @RequestBody SettlementCellsRequest request) {
        return Result.ok(settlementMapService.updateCells(mapId, request));
    }

    @GetMapping("/maps/{mapId}/buildings")
    public Result<List<SettlementBuilding>> listBuildings(@PathVariable Long mapId) {
        return Result.ok(settlementMapService.listBuildings(mapId));
    }

    @PostMapping("/maps/{mapId}/buildings")
    public Result<SettlementBuilding> createBuilding(@PathVariable Long mapId,
                                                     @RequestBody SettlementBuildingRequest request) {
        return Result.ok(settlementMapService.createBuilding(mapId, request));
    }

    @PutMapping("/maps/{mapId}/buildings/{instanceId}")
    public Result<SettlementBuilding> updateBuilding(@PathVariable Long mapId, @PathVariable Long instanceId,
                                                     @RequestBody SettlementBuildingRequest request) {
        return Result.ok(settlementMapService.updateBuilding(mapId, instanceId, request));
    }

    @DeleteMapping("/maps/{mapId}/buildings/{instanceId}")
    public Result<Void> deleteBuilding(@PathVariable Long mapId, @PathVariable Long instanceId) {
        settlementMapService.deleteBuilding(mapId, instanceId);
        return Result.ok();
    }

    @GetMapping("/maps/{mapId}/districts")
    public Result<List<SettlementDistrict>> listDistricts(@PathVariable Long mapId) {
        return Result.ok(settlementMapService.listDistricts(mapId));
    }

    @PostMapping("/maps/{mapId}/districts")
    public Result<SettlementDistrict> createDistrict(@PathVariable Long mapId,
                                                     @RequestBody SettlementDistrict input) {
        return Result.ok(settlementMapService.createDistrict(mapId, input));
    }

    @PutMapping("/maps/{mapId}/districts/{districtId}")
    public Result<SettlementDistrict> updateDistrict(@PathVariable Long mapId, @PathVariable Long districtId,
                                                     @RequestBody SettlementDistrict input) {
        return Result.ok(settlementMapService.updateDistrict(mapId, districtId, input));
    }

    @DeleteMapping("/maps/{mapId}/districts/{districtId}")
    public Result<Void> deleteDistrict(@PathVariable Long mapId, @PathVariable Long districtId) {
        settlementMapService.deleteDistrict(mapId, districtId);
        return Result.ok();
    }

    @GetMapping("/maps/{mapId}/stats")
    public Result<Map<String, Object>> stats(@PathVariable Long mapId) {
        return Result.ok(settlementMapService.stats(mapId));
    }
}
