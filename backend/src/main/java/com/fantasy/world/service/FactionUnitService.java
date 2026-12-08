package com.fantasy.world.service;

import com.fantasy.world.dto.EquipmentCraftRequest;
import com.fantasy.world.dto.FactionResourceUpdate;
import com.fantasy.world.dto.UnitCraftRequest;
import com.fantasy.world.dto.UnitDeriveRequest;
import com.fantasy.world.entity.Blueprint;
import com.fantasy.world.entity.FactionEquipment;
import com.fantasy.world.entity.FactionResource;
import com.fantasy.world.entity.FactionUnit;

import java.util.List;

/** 阵营单位库 / 装备库 / 资源库存，及操典派生、图纸制造业务 */
public interface FactionUnitService {

    // ==================== 资源库存 ====================
    List<FactionResource> listResources(Long factionId);

    List<FactionResource> saveResources(Long factionId, FactionResourceUpdate update);

    // ==================== 图纸 ====================

    /** 当前阵营已满足时代与单节点解锁需求的图纸 ID（制造弹窗使用） */
    List<Long> listAvailableBlueprintIds(Long factionId, String type);

    /** 当前阵营已满足科技 / 文化解锁需求的装备强化 ID（装备编辑使用） */
    List<Long> listAvailableEnhancementIds(Long factionId, String category);

    // ==================== 装备库 ====================
    List<FactionEquipment> listEquipments(Long factionId);

    FactionEquipment updateEquipment(Long factionId, Long equipmentId, FactionEquipment equipment);

    void deleteEquipment(Long factionId, Long equipmentId);

    /** 由装备图纸消耗资源制造装备 */
    FactionEquipment craftEquipment(Long factionId, EquipmentCraftRequest request);

    // ==================== 单位库 ====================
    List<FactionUnit> listUnits(Long factionId);

    FactionUnit createUnit(Long factionId, FactionUnit unit);

    FactionUnit updateUnit(Long factionId, Long unitId, FactionUnit unit);

    void deleteUnit(Long factionId, Long unitId);

    /** 由训练操典 + 种族 + 装备派生操典单位 */
    FactionUnit deriveUnit(Long factionId, UnitDeriveRequest request);

    /** 由单位制造图纸 + 资源 + 装备产出制造单位 */
    FactionUnit craftUnit(Long factionId, UnitCraftRequest request);

    /** 从全局单位列表导入符合时代/科技/种族需求的单位 */
    FactionUnit importUnit(Long factionId, Long unitId);
}
