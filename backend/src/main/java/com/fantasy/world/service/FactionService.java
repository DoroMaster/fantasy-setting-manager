package com.fantasy.world.service;

import com.fantasy.world.dto.FactionCultureConfig;
import com.fantasy.world.dto.FactionCultureUpdate;
import com.fantasy.world.dto.FactionFaithConfig;
import com.fantasy.world.dto.FactionFaithUpdate;
import com.fantasy.world.entity.Faction;

import java.util.List;

/**
 * 阵营业务接口
 */
public interface FactionService {

    /** 查询全部阵营 */
    List<Faction> listAll();

    /** 按 ID 查询阵营 */
    Faction getById(Long id);

    /** 新增阵营 */
    Faction create(Faction faction);

    /** 更新阵营 */
    Faction update(Long id, Faction faction);

    /** 删除阵营 */
    void delete(Long id);

    /** 设置阵营已研发科技（校验前置与理念限制后落库） */
    Faction setTechs(Long id, List<Long> techIds);

    /** 设置阵营价值观选择（每条可用轴必须且只能选择一档尺度） */
    Faction setValues(Long id, List<Long> optionIds);

    /** 查询阵营文化配置：主流 / 次要 / 官方文化 */
    FactionCultureConfig getCultures(Long id);

    /** 保存阵营文化配置，并清理因文化变更而失效的价值观选择 */
    FactionCultureConfig saveCultures(Long id, FactionCultureUpdate input);

    /** 查询阵营信仰配置（多项信仰 + 占比 + 态度 + 派生主流信仰） */
    FactionFaithConfig getFaithConfig(Long id);

    /** 保存阵营信仰配置，并清理失效轴与越界选择 */
    FactionFaithConfig saveFaithConfig(Long id, FactionFaithUpdate input);
}
