package com.fantasy.world.service;

import com.fantasy.world.entity.EquipmentEnhancement;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/** 装备强化全局库：主要 / 次要强化、适用装备类别与科技 / 文化解锁需求。 */
public interface EquipmentEnhancementService {

    List<EquipmentEnhancement> list();

    EquipmentEnhancement get(Long id);

    EquipmentEnhancement create(EquipmentEnhancement enhancement);

    EquipmentEnhancement update(Long id, EquipmentEnhancement enhancement);

    void delete(Long id);

    /** 稳定代码是否已存在（亚文化复制时生成唯一 code 使用） */
    boolean existsCode(String code);

    /** 强化是否适用于指定装备类别 */
    boolean isApplicable(EquipmentEnhancement enhancement, String equipmentCategory);

    /**
     * 校验装备上选择的强化：主要强化为单值且须 PRIMARY，次要强化须 SECONDARY，
     * 两类都必须适用于装备类别、已满足解锁需求且互不重复。
     */
    List<EquipmentEnhancement> validateSelection(Long primaryId, String secondaryIdsJson,
                                                 String equipmentCategory,
                                                 Predicate<EquipmentEnhancement> unlocked);

    /** 装备类别删除后，从所有强化适用范围中移除这些类别 */
    void removeCategories(Collection<String> categoryNames);

    /** 装备类别改名后，同步更新所有强化的适用范围 */
    void renameCategory(String oldName, String newName);
}
