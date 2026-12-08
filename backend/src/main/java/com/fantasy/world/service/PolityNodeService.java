package com.fantasy.world.service;

import com.fantasy.world.entity.PolityNode;

import java.util.List;

/**
 * 政体节点业务接口（DAG 发展路线）
 */
public interface PolityNodeService {

    /** 按类型查询全部节点 */
    List<PolityNode> listByType(String type);

    /** 按 ID 查询节点 */
    PolityNode getById(Long id);

    /** 新增节点 */
    PolityNode create(PolityNode node);

    /** 更新节点 */
    PolityNode update(Long id, PolityNode node);

    /** 删除节点（同时清理相关边与阵营引用） */
    void delete(Long id);
}
