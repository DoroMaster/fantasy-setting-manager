package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.common.Era;
import com.fantasy.world.common.PolityType;
import com.fantasy.world.entity.PolityNode;
import com.fantasy.world.mapper.BlueprintMapper;
import com.fantasy.world.mapper.DrillMapper;
import com.fantasy.world.mapper.PolityNodeMapper;
import com.fantasy.world.service.PolityNodeService;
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
 * 政体节点业务实现：含 DAG 无环校验与引用清理
 */
@Service
@RequiredArgsConstructor
public class PolityNodeServiceImpl implements PolityNodeService {

    private final PolityNodeMapper mapper;
    private final DrillMapper drillMapper;
    private final BlueprintMapper blueprintMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<PolityNode> listByType(String type) {
        if (!PolityType.isValid(type)) {
            throw new IllegalArgumentException("未知的政体类型: " + type);
        }
        return mapper.selectList(Wrappers.lambdaQuery(PolityNode.class)
                .eq(PolityNode::getType, type)
                .orderByAsc(PolityNode::getId));
    }

    @Override
    public PolityNode getById(Long id) {
        return mapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PolityNode create(PolityNode node) {
        node.setId(null);
        if (node.getEra() == null) {
            node.setEra(Era.TRIBE);
        }
        validate(node);
        mapper.insert(node);
        return mapper.selectById(node.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PolityNode update(Long id, PolityNode node) {
        PolityNode existing = mapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("政体节点不存在，ID: " + id);
        }
        if (node.getEra() == null) {
            node.setEra(existing.getEra() == null ? Era.TRIBE : existing.getEra());
        }
        node.setId(id);
        validate(node);
        mapper.updateById(node);
        return mapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        PolityNode node = mapper.selectById(id);
        if (node == null) {
            return;
        }

        // 1. 从同类型其他节点的前置列表中摘除该节点，保持 DAG 连通
        for (PolityNode other : listByType(node.getType())) {
            List<Long> preIds = parseIds(other.getPreIds());
            if (preIds.remove(id)) {
                other.setPreIds(toJson(preIds));
                mapper.updateById(other);
            }
        }

        // 2. 清空阵营对该节点的引用 ID（文本字段保留，兼容历史数据）
        if (PolityType.ORGANIZATION_FORM.equals(node.getType())) {
            mapper.clearOrganizationFormRef(id);
        } else if (PolityType.POWER_SYSTEM.equals(node.getType())) {
            mapper.clearPowerSystemRef(id);
        } else if (PolityType.COUNCIL_SYSTEM.equals(node.getType())) {
            mapper.clearCouncilSystemRef(id);
        }

        // 3. 清空操典 / 图纸以该政体节点为解锁需求的引用
        drillMapper.clearPolityUnlock(node.getType(), id);
        blueprintMapper.clearPolityUnlock(node.getType(), id);

        mapper.deleteById(id);
    }

    /** 校验节点合法性：类型、名称、理念值、前置节点存在性与同类型、DAG 无环 */
    private void validate(PolityNode node) {
        if (!StringUtils.hasText(node.getName())) {
            throw new IllegalArgumentException("节点名称不能为空");
        }
        if (!PolityType.isValid(node.getType())) {
            throw new IllegalArgumentException("未知的政体类型: " + node.getType());
        }
        if (!Era.isValid(node.getEra())) {
            throw new IllegalArgumentException("时代设置无效，请选择部落 / 城邦 / 帝国 / 工业 / 界域之一");
        }
        // 所需科技 ID 必须是 JSON 数组（空串视为不限）
        List<Long> requiredTechIds = parseIds(node.getReqTechIds());
        if (!requiredTechIds.isEmpty()) {
            node.setReqTechIds(toJson(requiredTechIds));
        }
        checkRange("毁灭", node.getDestruction());
        checkRange("融合", node.getFusion());
        checkRange("秩序", node.getOrder());
        checkRange("理性", node.getReason());
        checkRange("自然", node.getNature());
        // 选择下限：允许 null（不限），范围为 0~200
        checkLimit("毁灭", node.getMinDestruction());
        checkLimit("融合", node.getMinFusion());
        checkLimit("秩序", node.getMinOrder());
        checkLimit("理性", node.getMinReason());
        checkLimit("自然", node.getMinNature());

        List<Long> preIds = parseIds(node.getPreIds());
        for (Long preId : preIds) {
            PolityNode pre = mapper.selectById(preId);
            if (pre == null) {
                throw new IllegalArgumentException("前置节点不存在: " + preId);
            }
            if (!node.getType().equals(pre.getType())) {
                throw new IllegalArgumentException("前置节点类型不一致: " + preId);
            }
        }
        checkAcyclic(node.getId(), preIds);
    }

    /** 沿前置链向上追溯，若回到自身则说明成环 */
    private void checkAcyclic(Long selfId, List<Long> preIds) {
        Set<Long> visited = new HashSet<>();
        Deque<Long> stack = new ArrayDeque<>(preIds);
        while (!stack.isEmpty()) {
            Long current = stack.pop();
            if (selfId != null && selfId.equals(current)) {
                throw new IllegalArgumentException("前置节点会造成循环依赖，已阻止保存");
            }
            if (!visited.add(current)) {
                continue;
            }
            PolityNode node = mapper.selectById(current);
            if (node != null && StringUtils.hasText(node.getPreIds())) {
                stack.addAll(parseIds(node.getPreIds()));
            }
        }
    }

    private void checkRange(String label, Integer value) {
        // 社会理念允许负数，表示对该理念的逆向倾向；区间为 -10 ~ 10
        if (value != null && (value < -10 || value > 10)) {
            throw new IllegalArgumentException(label + "值必须在 -10 到 10 之间");
        }
    }

    private void checkLimit(String label, Integer value) {
        if (value != null && (value < 0 || value > 200)) {
            throw new IllegalArgumentException(label + "下限必须在 0 到 200 之间");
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
            throw new IllegalArgumentException("前置节点数据格式错误，必须是 JSON 数组");
        }
    }

    /** 序列化 ID 列表为 JSON 数组字符串 */
    private String toJson(List<Long> ids) {
        try {
            return objectMapper.writeValueAsString(ids);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("序列化前置节点失败", e);
        }
    }
}
