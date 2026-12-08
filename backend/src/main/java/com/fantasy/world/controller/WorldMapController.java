package com.fantasy.world.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fantasy.world.common.Result;
import com.fantasy.world.dto.HexCatalogItemRequest;
import com.fantasy.world.dto.HexGenerateRequest;
import com.fantasy.world.dto.HexProvinceTilesRequest;
import com.fantasy.world.dto.HexSettlementTilesRequest;
import com.fantasy.world.dto.HexTileBatchRequest;
import com.fantasy.world.entity.HexCatalogItem;
import com.fantasy.world.entity.HexProvince;
import com.fantasy.world.entity.HexSettlement;
import com.fantasy.world.entity.HexTile;
import com.fantasy.world.entity.HexWorld;
import com.fantasy.world.service.HexCatalogService;
import com.fantasy.world.service.HexProvinceService;
import com.fantasy.world.service.HexSettlementService;
import com.fantasy.world.service.HexWorldService;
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

/**
 * 世界地图 REST 接口。底层以六边形网格实现，对外统一使用 world-map 命名。
 */
@RestController
@RequestMapping("/api/world-map")
@RequiredArgsConstructor
public class WorldMapController {

    private final HexWorldService hexWorldService;
    private final HexProvinceService hexProvinceService;
    private final HexSettlementService hexSettlementService;
    private final HexCatalogService hexCatalogService;

    /** 地形/地貌/资源目录与兼容矩阵 */
    @GetMapping("/catalog")
    public Result<JsonNode> catalog() {
        return Result.ok(hexWorldService.getCatalog());
    }

    /** 新增目录项（kind: terrain / landform / resource） */
    @PostMapping("/catalog/{kind}")
    public Result<HexCatalogItem> createCatalogItem(@PathVariable String kind,
                                                    @RequestBody HexCatalogItemRequest request) {
        HexCatalogItem item = hexCatalogService.create(kind, request);
        hexWorldService.reloadCatalog();
        return Result.ok(item);
    }

    /** 编辑目录项内容；code 不可修改 */
    @PutMapping("/catalog/{kind}/{code}")
    public Result<HexCatalogItem> updateCatalogItem(@PathVariable String kind, @PathVariable String code,
                                                    @RequestBody HexCatalogItemRequest request) {
        HexCatalogItem item = hexCatalogService.update(kind, code, request);
        hexWorldService.reloadCatalog();
        return Result.ok(item);
    }

    /** 删除目录项；地形被使用时需通过 replacement 指定替换地形 */
    @DeleteMapping("/catalog/{kind}/{code}")
    public Result<Map<String, Object>> deleteCatalogItem(@PathVariable String kind,
                                                         @PathVariable String code,
                                                         @RequestParam(required = false) String replacement) {
        return Result.ok(hexCatalogService.delete(kind, code, replacement));
    }

    /** 全部世界 */
    @GetMapping("/worlds")
    public Result<List<HexWorld>> listWorlds() {
        return Result.ok(hexWorldService.listWorlds());
    }

    /** 世界详情 */
    @GetMapping("/worlds/{id}")
    public Result<HexWorld> getWorld(@PathVariable Long id) {
        return Result.ok(hexWorldService.getWorld(id));
    }

    /** 新建世界（立即落库并生成网格） */
    @PostMapping("/worlds")
    public Result<HexWorld> createWorld(@RequestBody HexWorld world) {
        return Result.ok(hexWorldService.createWorld(world));
    }

    /** 更新世界信息 */
    @PutMapping("/worlds/{id}")
    public Result<HexWorld> updateWorld(@PathVariable Long id, @RequestBody HexWorld world) {
        return Result.ok(hexWorldService.updateWorld(id, world));
    }

    /** 删除世界及全部地块；地表世界的地下世界会一并删除 */
    @DeleteMapping("/worlds/{id}")
    public Result<Void> deleteWorld(@PathVariable Long id) {
        hexWorldService.deleteWorld(id);
        return Result.ok();
    }

    /** 确保地表世界存在对应的地下世界，已存在则直接返回 */
    @PostMapping("/worlds/{id}/underworld")
    public Result<HexWorld> ensureUnderground(@PathVariable Long id) {
        return Result.ok(hexWorldService.ensureUnderground(id));
    }

    /** 地块列表，可按行分块 */
    @GetMapping("/worlds/{worldId}/tiles")
    public Result<List<HexTile>> getTiles(@PathVariable Long worldId,
                                          @RequestParam(required = false) Integer rowFrom,
                                          @RequestParam(required = false) Integer rowTo) {
        return Result.ok(hexWorldService.getTiles(worldId, rowFrom, rowTo));
    }

    /** 批量更新地块 */
    @PutMapping("/worlds/{worldId}/tiles/batch")
    public Result<Integer> updateTiles(@PathVariable Long worldId, @RequestBody HexTileBatchRequest request) {
        return Result.ok(hexWorldService.updateTiles(worldId, request));
    }

    /** 按种子重新生成整张世界 */
    @PostMapping("/worlds/{worldId}/generate")
    public Result<Integer> generate(@PathVariable Long worldId, @RequestBody HexGenerateRequest request) {
        return Result.ok(hexWorldService.generate(worldId, request));
    }

    /** 统计 */
    @GetMapping("/worlds/{worldId}/stats")
    public Result<Map<String, Object>> stats(@PathVariable Long worldId) {
        return Result.ok(hexWorldService.stats(worldId));
    }

    // ---------------- 行省 ----------------

    /** 行省列表（含成员地块数） */
    @GetMapping("/worlds/{worldId}/provinces")
    public Result<List<HexProvince>> listProvinces(@PathVariable Long worldId) {
        return Result.ok(hexProvinceService.listProvinces(worldId));
    }

    /** 新建行省，立即落库 */
    @PostMapping("/worlds/{worldId}/provinces")
    public Result<HexProvince> createProvince(@PathVariable Long worldId, @RequestBody HexProvince province) {
        return Result.ok(hexProvinceService.createProvince(worldId, province));
    }

    /** 行省详情 */
    @GetMapping("/worlds/{worldId}/provinces/{provinceId}")
    public Result<HexProvince> getProvince(@PathVariable Long worldId, @PathVariable Long provinceId) {
        return Result.ok(hexProvinceService.getProvince(worldId, provinceId));
    }

    /** 局部更新行省属性 */
    @PutMapping("/worlds/{worldId}/provinces/{provinceId}")
    public Result<HexProvince> updateProvince(@PathVariable Long worldId, @PathVariable Long provinceId,
                                              @RequestBody HexProvince province) {
        return Result.ok(hexProvinceService.updateProvince(worldId, provinceId, province));
    }

    /** 删除行省，只清空成员归属，不删除地块 */
    @DeleteMapping("/worlds/{worldId}/provinces/{provinceId}")
    public Result<Void> deleteProvince(@PathVariable Long worldId, @PathVariable Long provinceId) {
        hexProvinceService.deleteProvince(worldId, provinceId);
        return Result.ok();
    }

    /** 批量划入/移出成员地块 */
    @PutMapping("/worlds/{worldId}/provinces/{provinceId}/tiles")
    public Result<Integer> updateProvinceTiles(@PathVariable Long worldId, @PathVariable Long provinceId,
                                               @RequestBody HexProvinceTilesRequest request) {
        return Result.ok(hexProvinceService.updateProvinceTiles(worldId, provinceId, request));
    }

    /** 行省统计 */
    @GetMapping("/worlds/{worldId}/provinces/{provinceId}/stats")
    public Result<Map<String, Object>> provinceStats(@PathVariable Long worldId, @PathVariable Long provinceId) {
        return Result.ok(hexProvinceService.stats(worldId, provinceId));
    }

    // ---------------- 定居点 ----------------

    /** 定居点列表（含成员地块数） */
    @GetMapping("/worlds/{worldId}/settlements")
    public Result<List<HexSettlement>> listSettlements(@PathVariable Long worldId) {
        return Result.ok(hexSettlementService.listSettlements(worldId));
    }

    /** 新建定居点，立即落库 */
    @PostMapping("/worlds/{worldId}/settlements")
    public Result<HexSettlement> createSettlement(@PathVariable Long worldId, @RequestBody HexSettlement settlement) {
        return Result.ok(hexSettlementService.createSettlement(worldId, settlement));
    }

    /** 定居点详情 */
    @GetMapping("/worlds/{worldId}/settlements/{settlementId}")
    public Result<HexSettlement> getSettlement(@PathVariable Long worldId, @PathVariable Long settlementId) {
        return Result.ok(hexSettlementService.getSettlement(worldId, settlementId));
    }

    /** 局部更新定居点属性 */
    @PutMapping("/worlds/{worldId}/settlements/{settlementId}")
    public Result<HexSettlement> updateSettlement(@PathVariable Long worldId, @PathVariable Long settlementId,
                                                  @RequestBody HexSettlement settlement) {
        return Result.ok(hexSettlementService.updateSettlement(worldId, settlementId, settlement));
    }

    /** 删除定居点，只清空成员归属，不删除地块 */
    @DeleteMapping("/worlds/{worldId}/settlements/{settlementId}")
    public Result<Void> deleteSettlement(@PathVariable Long worldId, @PathVariable Long settlementId) {
        hexSettlementService.deleteSettlement(worldId, settlementId);
        return Result.ok();
    }

    /** 批量划入 / 移出成员地块 */
    @PutMapping("/worlds/{worldId}/settlements/{settlementId}/tiles")
    public Result<Integer> updateSettlementTiles(@PathVariable Long worldId, @PathVariable Long settlementId,
                                                 @RequestBody HexSettlementTilesRequest request) {
        return Result.ok(hexSettlementService.updateSettlementTiles(worldId, settlementId, request));
    }

    /** 定居点统计 */
    @GetMapping("/worlds/{worldId}/settlements/{settlementId}/stats")
    public Result<Map<String, Object>> settlementStats(@PathVariable Long worldId, @PathVariable Long settlementId) {
        return Result.ok(hexSettlementService.stats(worldId, settlementId));
    }
}
