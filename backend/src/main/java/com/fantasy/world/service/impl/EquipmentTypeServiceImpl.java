package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.entity.EquipmentType;
import com.fantasy.world.mapper.EquipmentTypeMapper;
import com.fantasy.world.service.EquipmentEnhancementService;
import com.fantasy.world.service.EquipmentTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EquipmentTypeServiceImpl implements EquipmentTypeService {

    private static final String TYPE = "TYPE";
    private static final String CATEGORY = "CATEGORY";

    private final EquipmentTypeMapper mapper;
    private final EquipmentEnhancementService equipmentEnhancementService;

    @Override
    public List<EquipmentType> list() {
        List<EquipmentType> all = sortedNodes();
        Map<Long, String> names = new LinkedHashMap<>();
        Map<Long, Integer> childCounts = new LinkedHashMap<>();
        for (EquipmentType node : all) {
            names.put(node.getId(), node.getName());
            childCounts.put(node.getId(), 0);
        }
        for (EquipmentType node : all) {
            if (node.getParentId() != null) {
                childCounts.merge(node.getParentId(), 1, Integer::sum);
            }
        }
        for (EquipmentType node : all) {
            node.setParentName(node.getParentId() == null ? null : names.get(node.getParentId()));
            node.setChildCount(childCounts.getOrDefault(node.getId(), 0));
        }
        return all;
    }

    @Override
    public List<EquipmentType> listTree() {
        List<EquipmentType> all = sortedNodes();
        Map<Long, EquipmentType> byId = new LinkedHashMap<>();
        for (EquipmentType node : all) {
            node.setChildren(new ArrayList<>());
            byId.put(node.getId(), node);
        }
        List<EquipmentType> roots = new ArrayList<>();
        for (EquipmentType node : all) {
            if (node.getParentId() == null) {
                roots.add(node);
                continue;
            }
            EquipmentType parent = byId.get(node.getParentId());
            if (parent == null) {
                // 数据异常：父节点缺失时提升到根，保证前端仍可见
                node.setParentId(null);
                roots.add(node);
            } else {
                parent.getChildren().add(node);
                parent.setChildCount(parent.getChildren().size());
            }
        }
        for (EquipmentType node : all) {
            node.setParentName(node.getParentId() == null ? null : byId.get(node.getParentId()).getName());
            if (node.getChildCount() == null) node.setChildCount(0);
        }
        return roots;
    }

    @Override
    public EquipmentType get(Long id) {
        return require(id);
    }

    @Override
    public EquipmentType create(EquipmentType node) {
        node.setId(null);
        validate(node, null);
        if (node.getSortOrder() == null) node.setSortOrder(nextSortOrder(node.getParentId()));
        mapper.insert(node);
        return require(node.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EquipmentType update(Long id, EquipmentType node) {
        EquipmentType existing = require(id);
        node.setId(id);
        validate(node, id);
        mapper.updateById(node);
        if (CATEGORY.equals(existing.getNodeType()) && CATEGORY.equals(node.getNodeType())
                && !Objects.equals(existing.getName(), node.getName())) {
            equipmentEnhancementService.renameCategory(existing.getName(), node.getName());
        }
        return require(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        EquipmentType node = require(id);
        List<String> removedNames = new ArrayList<>();
        if (TYPE.equals(node.getNodeType())) {
            List<Long> childIds = new ArrayList<>();
            for (EquipmentType child : mapper.selectList(Wrappers.lambdaQuery(EquipmentType.class)
                    .eq(EquipmentType::getParentId, id))) {
                childIds.add(child.getId());
                removedNames.add(child.getName());
            }
            if (!childIds.isEmpty()) mapper.deleteBatchIds(childIds);
        }
        removedNames.add(node.getName());
        mapper.deleteById(id);
        equipmentEnhancementService.removeCategories(removedNames);
    }

    private List<EquipmentType> sortedNodes() {
        return mapper.selectList(Wrappers.lambdaQuery(EquipmentType.class)
                .orderByAsc(EquipmentType::getSortOrder)
                .orderByAsc(EquipmentType::getId));
    }

    private EquipmentType require(Long id) {
        if (id == null) throw new IllegalArgumentException("缺少节点ID");
        EquipmentType node = mapper.selectById(id);
        if (node == null) throw new IllegalArgumentException("装备类型节点不存在");
        return node;
    }

    private void validate(EquipmentType node, Long excludeId) {
        if (!StringUtils.hasText(node.getName())) throw new IllegalArgumentException("节点名称不能为空");
        node.setName(node.getName().trim());
        String type = node.getNodeType();
        if (!TYPE.equals(type) && !CATEGORY.equals(type)) {
            throw new IllegalArgumentException("节点层级只能为装备类型或装备类别");
        }
        if (TYPE.equals(type)) {
            node.setParentId(null);
            if (excludeId != null) {
                EquipmentType existing = mapper.selectById(excludeId);
                if (existing != null && CATEGORY.equals(existing.getNodeType()) && mapper.countChildren(excludeId) > 0) {
                    throw new IllegalArgumentException("该装备类别下仍有子节点，不能直接改为装备类型");
                }
            }
        } else {
            if (node.getParentId() == null) throw new IllegalArgumentException("装备类别必须选择所属装备类型");
            if (excludeId != null && excludeId.equals(node.getParentId())) {
                throw new IllegalArgumentException("装备类别不能隶属于自身");
            }
            EquipmentType parent = mapper.selectById(node.getParentId());
            if (parent == null || !TYPE.equals(parent.getNodeType())) {
                throw new IllegalArgumentException("上级节点必须是装备类型");
            }
            ensureNotDescendant(node.getParentId(), excludeId);
        }
        LambdaQueryWrapper<EquipmentType> query = Wrappers.lambdaQuery(EquipmentType.class)
                .eq(EquipmentType::getName, node.getName());
        if (node.getParentId() == null) query.isNull(EquipmentType::getParentId);
        else query.eq(EquipmentType::getParentId, node.getParentId());
        if (excludeId != null) query.ne(EquipmentType::getId, excludeId);
        if (mapper.selectCount(query) > 0) {
            throw new IllegalArgumentException("同级下已存在同名节点：「" + node.getName() + "」");
        }
    }

    /** 防止把父节点设为自身后代，避免形成环 */
    private void ensureNotDescendant(Long parentId, Long selfId) {
        if (selfId == null) return;
        Long cursor = parentId;
        Set<Long> visited = new HashSet<>();
        while (cursor != null && visited.add(cursor)) {
            if (cursor.equals(selfId)) throw new IllegalArgumentException("上级节点不能是自身后代");
            EquipmentType parent = mapper.selectById(cursor);
            cursor = parent == null ? null : parent.getParentId();
        }
    }

    private int nextSortOrder(Long parentId) {
        LambdaQueryWrapper<EquipmentType> query = Wrappers.lambdaQuery(EquipmentType.class)
                .orderByDesc(EquipmentType::getSortOrder)
                .last("LIMIT 1");
        if (parentId == null) query.isNull(EquipmentType::getParentId);
        else query.eq(EquipmentType::getParentId, parentId);
        EquipmentType last = mapper.selectOne(query);
        return last == null || last.getSortOrder() == null ? 10 : last.getSortOrder() + 10;
    }
}
