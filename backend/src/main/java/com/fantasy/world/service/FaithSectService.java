package com.fantasy.world.service;

import com.fantasy.world.entity.FaithSect;
import com.fantasy.world.entity.ValueAxis;

import java.util.List;

/** 信仰派系业务接口：基础设定、派系组织与价值观均由派系持有 */
public interface FaithSectService {

    /** 全部派系（含所属信仰名称与派系组织数量） */
    List<FaithSect> listAll();

    /** 某信仰下的派系（含派系组织数量） */
    List<FaithSect> listByFaith(Long faithId);

    /** 派系详情（派系组织、价值观选择、可用轴） */
    FaithSect getById(Long id);

    /**
     * 创建派系。sourceSectId 为空时复制所属信仰的第一个派系内容；
     * 有值时从指定派系复制派系组织与价值观。
     */
    FaithSect create(Long faithId, Long sourceSectId);

    /** 更新派系基础设定 */
    FaithSect update(Long id, FaithSect input);

    /** 删除派系并清理引用 */
    void delete(Long id);

    /** 设置 / 取消正统派系；同一信仰内自动清除其他派系的正统标记 */
    FaithSect setOrthodox(Long id, boolean orthodox);

    /** 重写某派系引用的派系组织（整体替换） */
    FaithSect saveDoctrines(Long id, List<Long> doctrineIds);

    /** 重写派系认可的经典（整体替换，可包含信仰未收录的经典） */
    FaithSect saveClassics(Long id, List<Long> classicIds);

    /** 重写派系的美德与罪恶（角色特质引用，各最多 7 个且互不重复） */
    FaithSect saveTraits(Long id, List<Long> virtueTraitIds, List<Long> viceTraitIds);

    /** 将派系认可经典重置为所属信仰当前的经典清单 */
    FaithSect resetClassics(Long id);

    /** 设置派系在一条价值观轴上的选择；optionId 为空表示清除 */
    FaithSect setValue(Long id, Long axisId, Long optionId);

    /** 派系可用轴：通用 + 所属信仰特有 */
    List<ValueAxis> listAvailableAxes(Long sectId);
}
