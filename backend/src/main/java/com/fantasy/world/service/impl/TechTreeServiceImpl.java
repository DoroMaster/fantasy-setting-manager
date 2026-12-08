package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.entity.TechNode;
import com.fantasy.world.entity.TechTree;
import com.fantasy.world.mapper.TechTreeMapper;
import com.fantasy.world.service.TechNodeService;
import com.fantasy.world.service.TechTreeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 科技树标签卡业务实现：名称唯一、展示顺序、删除时迁移节点归属。
 */
@Service
@RequiredArgsConstructor
public class TechTreeServiceImpl implements TechTreeService {

    private final TechTreeMapper mapper;
    private final TechNodeService techNodeService;

    @Override
    public List<TechTree> listAll() {
        return mapper.selectList(Wrappers.lambdaQuery(TechTree.class)
                .orderByAsc(TechTree::getSortOrder)
                .orderByAsc(TechTree::getId));
    }

    @Override
    public TechTree getById(Long id) {
        return mapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TechTree create(TechTree tree) {
        tree.setId(null);
        validate(tree);
        if (tree.getSortOrder() == null) {
            tree.setSortOrder(0);
        }
        if (!StringUtils.hasText(tree.getColor())) {
            tree.setColor("#d8b45a");
        }
        mapper.insert(tree);
        return mapper.selectById(tree.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TechTree update(Long id, TechTree tree) {
        if (mapper.selectById(id) == null) {
            throw new IllegalArgumentException("科技树标签卡不存在，ID: " + id);
        }
        tree.setId(id);
        validate(tree);
        mapper.updateById(tree);
        return mapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long targetTreeId) {
        if (mapper.selectById(id) == null) {
            return;
        }
        List<TechTree> all = listAll();
        if (all.size() <= 1) {
            throw new IllegalArgumentException("至少需要保留一张科技树标签卡");
        }
        if (targetTreeId == null) {
            throw new IllegalArgumentException("请选择节点迁移的目标标签卡");
        }
        if (targetTreeId.equals(id)) {
            throw new IllegalArgumentException("目标标签卡不能是被删除的标签卡");
        }
        if (mapper.selectById(targetTreeId) == null) {
            throw new IllegalArgumentException("目标标签卡不存在，ID: " + targetTreeId);
        }
        // 迁移该卡下的节点到目标卡，并清理跨卡前置引用
        techNodeService.migrateTree(id, targetTreeId);
        mapper.deleteById(id);
    }

    /** 名称必填且同名字卡至多一个 */
    private void validate(TechTree tree) {
        if (!StringUtils.hasText(tree.getName())) {
            throw new IllegalArgumentException("科技树标签卡名称不能为空");
        }
        Long duplicate = mapper.selectCount(Wrappers.lambdaQuery(TechTree.class)
                .eq(TechTree::getName, tree.getName())
                .ne(tree.getId() != null, TechTree::getId, tree.getId()));
        if (duplicate != null && duplicate > 0) {
            throw new IllegalArgumentException("科技树标签卡名称已存在: " + tree.getName());
        }
    }
}
