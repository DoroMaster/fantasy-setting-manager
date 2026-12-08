package com.fantasy.world.service;

import com.fantasy.world.entity.TechTree;

import java.util.List;

/**
 * 科技树标签卡业务接口
 */
public interface TechTreeService {

    /** 全部标签卡（按展示顺序） */
    List<TechTree> listAll();

    /** 标签卡详情 */
    TechTree getById(Long id);

    /** 新增标签卡 */
    TechTree create(TechTree tree);

    /** 更新标签卡 */
    TechTree update(Long id, TechTree tree);

    /**
     * 删除标签卡。若卡下仍有科技节点，默认将节点迁移到目标标签卡；
     * 目标标签卡缺失时抛错，避免节点失去归属。
     */
    void delete(Long id, Long targetTreeId);
}
