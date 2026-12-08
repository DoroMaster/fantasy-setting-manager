package com.fantasy.world.service;

import com.fantasy.world.dto.BuildingRequest;
import com.fantasy.world.dto.BuildingUnlockStatus;
import com.fantasy.world.entity.Building;

import java.util.List;

/** 建筑全局库与阵营解锁判定 */
public interface BuildingService {

    /** 全部建筑（含解锁条件） */
    List<Building> listAll();

    /** 单座建筑（含解锁条件） */
    Building getById(Long id);

    /** 新建建筑 */
    Building create(BuildingRequest request);

    /** 更新建筑；conditions 为 null 不修改，空数组清空 */
    Building update(Long id, BuildingRequest request);

    /** 删除建筑及其条件 */
    void delete(Long id);

    /** 某阵营对全部建筑的解锁结果（条件全部满足才解锁） */
    List<BuildingUnlockStatus> unlockStatus(Long factionId);
}
