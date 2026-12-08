package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.common.Era;
import com.fantasy.world.entity.TechNode;
import com.fantasy.world.entity.TechTree;
import com.fantasy.world.mapper.BlueprintMapper;
import com.fantasy.world.mapper.DrillMapper;
import com.fantasy.world.mapper.EquipmentEnhancementMapper;
import com.fantasy.world.mapper.FactionTechMapper;
import com.fantasy.world.mapper.TechNodeMapper;
import com.fantasy.world.mapper.TechTreeMapper;
import com.fantasy.world.service.TechNodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 科技树节点业务实现：DAG 无环校验、产出非负校验、选择下限校验
 */
@Service
@RequiredArgsConstructor
public class TechNodeServiceImpl implements TechNodeService {

    private static final String[] IDEOLOGY_LABELS = {"毁灭", "融合", "秩序", "理性", "自然"};

    private final TechNodeMapper mapper;
    private final FactionTechMapper factionTechMapper;
    private final DrillMapper drillMapper;
    private final BlueprintMapper blueprintMapper;
    private final EquipmentEnhancementMapper equipmentEnhancementMapper;
    private final TechTreeMapper techTreeMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<TechNode> listAll() {
        List<TechNode> nodes = mapper.selectList(Wrappers.lambdaQuery(TechNode.class).orderByAsc(TechNode::getId));
        fillTreeName(nodes);
        return nodes;
    }

    @Override
    public List<TechNode> listByTree(Long treeId) {
        if (treeId == null) {
            return listAll();
        }
        List<TechNode> nodes = mapper.selectList(Wrappers.lambdaQuery(TechNode.class)
                .eq(TechNode::getTreeId, treeId)
                .orderByAsc(TechNode::getId));
        fillTreeName(nodes);
        return nodes;
    }

    /** 为节点填充所属标签卡名称（仅展示用） */
    private void fillTreeName(List<TechNode> nodes) {
        for (TechNode node : nodes) {
            TechTree tree = node.getTreeId() == null ? null : techTreeMapper.selectById(node.getTreeId());
            node.setTreeName(tree == null ? null : tree.getName());
        }
    }

    @Override
    public TechNode getById(Long id) {
        TechNode node = mapper.selectById(id);
        if (node != null) {
            fillTreeName(java.util.Collections.singletonList(node));
        }
        return node;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TechNode create(TechNode node) {
        node.setId(null);
        // 未指定时代时默认部落，兼容旧客户端
        if (node.getEra() == null) {
            node.setEra(Era.TRIBE);
        }
        // 未指定归属时放入首张标签卡，兼容旧客户端
        if (node.getTreeId() == null) {
            List<TechTree> trees = techTreeMapper.selectList(Wrappers.lambdaQuery(TechTree.class)
                    .orderByAsc(TechTree::getSortOrder).orderByAsc(TechTree::getId));
            if (trees.isEmpty()) {
                throw new IllegalArgumentException("请先创建一张科技树标签卡");
            }
            node.setTreeId(trees.get(0).getId());
        }
        validate(node);
        mapper.insert(node);
        return getById(node.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TechNode update(Long id, TechNode node) {
        TechNode existing = mapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("科技节点不存在，ID: " + id);
        }
        if (node.getTreeId() == null) {
            node.setTreeId(existing.getTreeId());
        }
        if (node.getEra() == null) {
            node.setEra(existing.getEra() == null ? Era.TRIBE : existing.getEra());
        }
        node.setId(id);
        // 节点换了标签卡：先落库新归属并清理跨卡前置边，再做完整校验
        boolean treeChanged = !node.getTreeId().equals(existing.getTreeId());
        mapper.updateById(node);
        if (treeChanged) {
            pruneCrossTreeEdges();
            // 前置边已被摘除，用库中最新记录校验，避免用前端的旧 preIds 误判跨卡
            validate(mapper.selectById(id));
        } else {
            validate(node);
        }
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        TechNode node = mapper.selectById(id);
        if (node == null) {
            return;
        }
        // 从其他节点的 pre_ids 中摘除该节点，保持 DAG 连通
        for (TechNode other : listAll()) {
            List<Long> preIds = parseIds(other.getPreIds());
            if (preIds.remove(id)) {
                other.setPreIds(toJson(preIds));
                mapper.updateById(other);
            }
        }
        factionTechMapper.deleteByTechId(id);
        // 摘除操典 / 图纸 / 装备强化以该科技为解锁需求的引用，保留内容本身
        drillMapper.clearTechUnlock(id);
        blueprintMapper.clearTechUnlock(id);
        equipmentEnhancementMapper.clearTechUnlock(id);
        mapper.deleteById(id);
    }

    /**
     * 将某标签卡下的所有节点迁移到目标标签卡，并清理跨卡前置引用：
     * 被迁移节点若引用了其他卡的节点，或被引用的节点不在同一卡内，均摘除对应边。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void migrateTree(Long fromTreeId, Long toTreeId) {
        for (TechNode node : mapper.selectList(Wrappers.lambdaQuery(TechNode.class)
                .eq(TechNode::getTreeId, fromTreeId))) {
            node.setTreeId(toTreeId);
            mapper.updateById(node);
        }
        pruneCrossTreeEdges();
    }

    /** 摘除所有指向非同卡节点的前置边，保证每张卡内部 DAG 自洽 */
    private void pruneCrossTreeEdges() {
        for (TechNode node : mapper.selectList(null)) {
            List<Long> preIds = parseIds(node.getPreIds());
            boolean changed = false;
            for (Long preId : new ArrayList<>(preIds)) {
                TechNode pre = mapper.selectById(preId);
                if (pre == null || !pre.getTreeId().equals(node.getTreeId())) {
                    preIds.remove(preId);
                    changed = true;
                }
            }
            if (changed) {
                node.setPreIds(toJson(preIds));
                mapper.updateById(node);
            }
        }
    }

    /** 校验：名称、产出非负、选择下限、前置存在性、同卡归属与 DAG 无环 */
    private void validate(TechNode node) {
        if (!StringUtils.hasText(node.getName())) {
            throw new IllegalArgumentException("科技名称不能为空");
        }
        if (node.getTreeId() == null || techTreeMapper.selectById(node.getTreeId()) == null) {
            throw new IllegalArgumentException("科技树标签卡不存在，请重新选择标签卡");
        }
        if (!Era.isValid(node.getEra())) {
            throw new IllegalArgumentException("时代设置无效，请选择部落 / 城邦 / 帝国 / 工业 / 界域之一");
        }

        for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
            int effect = node.effect(i);
            if (effect < 0 || effect > 10) {
                throw new IllegalArgumentException(IDEOLOGY_LABELS[i] + "产出必须在 0 到 10 之间");
            }
            checkLimit(IDEOLOGY_LABELS[i], node.minLimit(i));
        }
        List<Long> preIds = parseIds(node.getPreIds());
        for (Long preId : preIds) {
            TechNode pre = mapper.selectById(preId);
            if (pre == null) {
                throw new IllegalArgumentException("前置科技不存在: " + preId);
            }
            if (!node.getTreeId().equals(pre.getTreeId())) {
                throw new IllegalArgumentException("前置科技必须属于同一张科技树标签卡");
            }
        }
        checkAcyclic(node.getId(), preIds);
    }

    private void checkLimit(String label, Integer min) {
        if (min != null && (min < 0 || min > 200)) {
            throw new IllegalArgumentException(label + "下限必须在 0 到 200 之间");
        }
    }

    /** 沿前置链向上追溯，若回到自身则说明成环 */
    private void checkAcyclic(Long selfId, List<Long> preIds) {
        Set<Long> visited = new HashSet<>();
        Deque<Long> stack = new ArrayDeque<>(preIds);
        while (!stack.isEmpty()) {
            Long current = stack.pop();
            if (selfId != null && selfId.equals(current)) {
                throw new IllegalArgumentException("前置科技会造成循环依赖，已阻止保存");
            }
            if (!visited.add(current)) {
                continue;
            }
            TechNode node = mapper.selectById(current);
            if (node != null && StringUtils.hasText(node.getPreIds())) {
                stack.addAll(parseIds(node.getPreIds()));
            }
        }
    }

    /** 解析 JSON 数组字符串为 ID 列表 */
    private List<Long> parseIds(String json) {
        if (!StringUtils.hasText(json)) {
            return new ArrayList<>();
        }
        try {
            List<Long> ids = objectMapper.readValue(json, new TypeReference<List<Long>>() {});
            return ids == null ? new ArrayList<>() : new ArrayList<>(ids);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("前置科技数据格式错误，必须是 JSON 数组");
        }
    }

    /** 序列化 ID 列表为 JSON 数组字符串 */
    private String toJson(List<Long> ids) {
        try {
            return objectMapper.writeValueAsString(ids);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("序列化前置科技失败", e);
        }
    }
}
