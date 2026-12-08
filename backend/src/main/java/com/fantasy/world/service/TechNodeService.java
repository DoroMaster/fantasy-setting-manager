package com.fantasy.world.service;

import com.fantasy.world.entity.TechNode;

import java.util.List;

/**
 * 科技树节点业务接口
 */
public interface TechNodeService {

    /** 全部科技节点（含所属标签卡名称） */
    List<TechNode> listAll();

    /** 按科技树标签卡过滤节点 */
    List<TechNode> listByTree(Long treeId);

    /** 节点详情 */
    TechNode getById(Long id);

    /** 新增节点 */
    TechNode create(TechNode node);

    /** 更新节点 */
    TechNode update(Long id, TechNode node);

    /** 删除节点（同时摘除 DAG 边与阵营引用） */
    void delete(Long id);

    /** 将某标签卡下的所有节点迁移到目标标签卡，并清理跨卡前置引用 */
    void migrateTree(Long fromTreeId, Long toTreeId);
}
