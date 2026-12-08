package com.fantasy.world.service;

import com.fantasy.world.dto.SettlementBuildingRequest;
import com.fantasy.world.dto.SettlementCellsRequest;
import com.fantasy.world.entity.SettlementBuilding;
import com.fantasy.world.entity.SettlementDistrict;
import com.fantasy.world.entity.SettlementMap;
import com.fantasy.world.entity.SettlementMapCell;

import java.util.List;
import java.util.Map;

/** 定居点地图业务：六边形地图，可编辑地形/地貌/区划，并放置一格一座的全局/自定义建筑实例。 */
public interface SettlementMapService {

    /** 列出某世界所有定居点地图（不存在则按需初始化由前端 ensure 触发） */
    List<SettlementMap> listMaps(Long worldId);

    /** 获取/初始化某个定居点的地图：优先按世界地图占格与地形地貌预设 */
    SettlementMap ensureMap(Long worldId, Long settlementId);

    /** 世界地图占格变化后重建本地形状，保留仍存在的建筑归属 */
    SettlementMap resyncMap(Long mapId);

    SettlementMap getMap(Long mapId);

    List<SettlementMapCell> listCells(Long mapId);

    /** 更新格子上的建筑归属 */
    int updateCells(Long mapId, SettlementCellsRequest request);

    /** 建筑实例列表（含占格坐标与全局建筑信息） */
    List<SettlementBuilding> listBuildings(Long mapId);

    SettlementBuilding createBuilding(Long mapId, SettlementBuildingRequest request);

    SettlementBuilding updateBuilding(Long mapId, Long instanceId, SettlementBuildingRequest request);

    void deleteBuilding(Long mapId, Long instanceId);

    /** 区划列表（含成员格数） */
    List<SettlementDistrict> listDistricts(Long mapId);

    SettlementDistrict getDistrict(Long mapId, Long districtId);

    SettlementDistrict createDistrict(Long mapId, SettlementDistrict input);

    SettlementDistrict updateDistrict(Long mapId, Long districtId, SettlementDistrict input);

    void deleteDistrict(Long mapId, Long districtId);

    Map<String, Object> stats(Long mapId);
}
