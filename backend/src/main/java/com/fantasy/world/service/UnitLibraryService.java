package com.fantasy.world.service;

import com.fantasy.world.dto.UnlockReference;
import com.fantasy.world.entity.Blueprint;
import com.fantasy.world.entity.Drill;
import com.fantasy.world.entity.Unit;

import java.util.List;
import java.util.Map;

/** 单位模块全局库：训练操典、制造图纸与单位列表的增删改查 */
public interface UnitLibraryService {

    List<Drill> listDrills();

    Drill getDrill(Long id);

    Drill createDrill(Drill drill);

    Drill updateDrill(Long id, Drill drill);

    void deleteDrill(Long id);

    List<Blueprint> listBlueprints(String type);

    Blueprint getBlueprint(Long id);

    Blueprint createBlueprint(Blueprint blueprint);

    Blueprint updateBlueprint(Long id, Blueprint blueprint);

    void deleteBlueprint(Long id);

    // ==================== 单位列表 ====================

    List<Unit> listUnits();

    Unit getUnit(Long id);

    Unit createUnit(Unit unit);

    Unit updateUnit(Long id, Unit unit);

    void deleteUnit(Long id);

    /**
     * 按解锁需求节点汇总可解锁的操典、图纸与装备强化，供科技 / 政体 / 文化节点回显。
     */
    List<UnlockReference> listUnlockReferences();

    /**
     * 查询以指定文化为解锁需求的训练操典、制造图纸与装备强化，供文化编辑页维护。
     */
    Map<String, Object> listCultureContent(Long cultureId);

    /**
     * 亚文化从主文化复制训练操典、制造图纸与装备强化（复制为新条目，解锁需求指向亚文化）。
     */
    Map<String, Object> copyCultureContentFromParent(Long cultureId);
}
