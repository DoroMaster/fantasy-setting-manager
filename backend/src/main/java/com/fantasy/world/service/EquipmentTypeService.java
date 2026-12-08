package com.fantasy.world.service;

import com.fantasy.world.entity.EquipmentType;

import java.util.List;

public interface EquipmentTypeService {

    /** 平铺列表（回填父名称与子节点数，供下拉与编辑使用） */
    List<EquipmentType> list();

    /** 树形列表：装备类型 -> 装备类别 */
    List<EquipmentType> listTree();

    EquipmentType get(Long id);

    EquipmentType create(EquipmentType node);

    EquipmentType update(Long id, EquipmentType node);

    /** 删除装备类别；删除装备类型时一并删除其下类别 */
    void delete(Long id);
}
