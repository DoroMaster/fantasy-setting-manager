package com.fantasy.world.service;

import com.fantasy.world.entity.Faith;
import com.fantasy.world.entity.FaithClassic;
import com.fantasy.world.entity.FaithDoctrine;
import com.fantasy.world.entity.FaithDoctrineGroup;
import com.fantasy.world.entity.FaithIdeal;

import java.util.List;

/**
 * 信仰模块业务接口：信仰基础设定、派系组织库、经典库与理念库。
 *
 * <p>派系组织引用与价值观选择由派系（FaithSect）持有。</p>
 */
public interface FaithService {

    /** 全部信仰（列表含经典数量与派系列表） */
    List<Faith> listAll();

    /** 信仰详情（含经典与派系列表） */
    Faith getById(Long id);

    /** 新建信仰（自动生成默认派系） */
    Faith create();

    /** 更新信仰基本信息 */
    Faith update(Long id, Faith faith);

    /** 删除信仰及其全部派系，清理所有引用 */
    void delete(Long id);

    /** 派系组织分组列表（大类 → 分组，按大类与组内顺序） */
    List<FaithDoctrineGroup> listDoctrineGroups();

    /** 新建派系组织分组 */
    FaithDoctrineGroup createDoctrineGroup(FaithDoctrineGroup group);

    /** 更新派系组织分组（分类变更会同步子选项） */
    FaithDoctrineGroup updateDoctrineGroup(Long id, FaithDoctrineGroup group);

    /** 删除派系组织分组及其全部选项与派系引用 */
    void deleteDoctrineGroup(Long id);

    /** 同大类内上移 / 下移分组 */
    List<FaithDoctrineGroup> moveDoctrineGroup(Long id, String direction);

    /** 派系组织选项列表（含所属分组名称，按大类 → 分组 → 选项顺序） */
    List<FaithDoctrine> listDoctrines();

    /** 新建派系组织选项（须指定所属分组） */
    FaithDoctrine createDoctrine(FaithDoctrine doctrine);

    /** 更新派系组织 */
    FaithDoctrine updateDoctrine(Long id, FaithDoctrine doctrine);

    /** 删除派系组织并清理派系引用 */
    void deleteDoctrine(Long id);

    /** 在同分组内上移 / 下移派系组织选项（direction: up / down），返回重排后的选项库 */
    List<FaithDoctrine> moveDoctrine(Long id, String direction);

    /** 全局经典库列表 */
    List<FaithClassic> listClassics();

    /** 在经典库中新建经典 */
    FaithClassic createClassic(FaithClassic classic);

    /** 更新经典库中的经典 */
    FaithClassic updateClassic(Long id, FaithClassic classic);

    /** 删除经典并清理所有信仰对它的引用 */
    void deleteClassic(Long id);

    /** 重写某信仰引用的经典（经典库 ID 列表，整体替换） */
    Faith saveClassics(Long id, List<Long> classicIds);

    /** 全局理念库列表 */
    List<FaithIdeal> listIdeals();

    /** 在理念库中新建理念 */
    FaithIdeal createIdeal(FaithIdeal ideal);

    /** 更新理念库中的理念 */
    FaithIdeal updateIdeal(Long id, FaithIdeal ideal);

    /** 删除理念并清理所有经典对它的引用 */
    void deleteIdeal(Long id);

    /** 某部经典包含的理念列表（按引用顺序） */
    List<FaithIdeal> listClassicIdeals(Long classicId);

    /** 重写某部经典包含的理念（理念库 ID 列表，整体替换） */
    FaithClassic saveClassicIdeals(Long classicId, List<Long> idealIds);
}
