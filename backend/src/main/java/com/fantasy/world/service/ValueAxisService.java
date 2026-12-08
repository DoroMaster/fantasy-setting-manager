package com.fantasy.world.service;

import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.entity.ValueOption;

import java.util.List;

/**
 * 价值观模块业务接口
 */
public interface ValueAxisService {

    /** 全部价值观轴（含五个尺度），管理页使用 */
    List<ValueAxis> listAll();

    /** 某阵营可用的轴：通用轴 + 主流文化特有轴 + 官方文化特有轴 */
    List<ValueAxis> listForFaction(Long factionId);

    /** 轴详情（含尺度） */
    ValueAxis getById(Long id);

    /** 新建轴；未提交尺度时自动生成五档零值尺度 */
    ValueAxis create(ValueAxis axis);

    /** 更新轴基本信息 */
    ValueAxis update(Long id, ValueAxis axis);

    /** 删除轴，并清理其尺度与阵营、文化的选择 */
    void delete(Long id);

    /** 更新某一档尺度的名称与五项理念增减 */
    ValueOption updateOption(Long axisId, Long optionId, ValueOption option);
}
