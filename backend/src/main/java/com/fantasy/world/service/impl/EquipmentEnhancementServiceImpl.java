package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.common.UnlockType;
import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.EquipmentEnhancement;
import com.fantasy.world.entity.EquipmentType;
import com.fantasy.world.entity.FactionEquipment;
import com.fantasy.world.entity.TechNode;
import com.fantasy.world.mapper.CultureMapper;
import com.fantasy.world.mapper.EquipmentEnhancementMapper;
import com.fantasy.world.mapper.EquipmentTypeMapper;
import com.fantasy.world.mapper.FactionEquipmentMapper;
import com.fantasy.world.mapper.TechNodeMapper;
import com.fantasy.world.service.EquipmentEnhancementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EquipmentEnhancementServiceImpl implements EquipmentEnhancementService {

    private final EquipmentEnhancementMapper mapper;
    private final FactionEquipmentMapper factionEquipmentMapper;
    private final EquipmentTypeMapper equipmentTypeMapper;
    private final TechNodeMapper techNodeMapper;
    private final CultureMapper cultureMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<EquipmentEnhancement> list() {
        return mapper.selectList(Wrappers.lambdaQuery(EquipmentEnhancement.class)
                .orderByAsc(EquipmentEnhancement::getSortOrder)
                .orderByAsc(EquipmentEnhancement::getId));
    }

    @Override
    public EquipmentEnhancement get(Long id) {
        EquipmentEnhancement enhancement = mapper.selectById(id);
        if (enhancement == null) throw new IllegalArgumentException("装备强化不存在，ID: " + id);
        return enhancement;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EquipmentEnhancement create(EquipmentEnhancement enhancement) {
        if (enhancement == null) enhancement = new EquipmentEnhancement();
        enhancement.setId(null);
        validate(enhancement, null);
        if (enhancement.getSortOrder() == null) {
            EquipmentEnhancement last = mapper.selectList(Wrappers.lambdaQuery(EquipmentEnhancement.class)
                    .orderByDesc(EquipmentEnhancement::getSortOrder).last("LIMIT 1"))
                    .stream().findFirst().orElse(null);
            enhancement.setSortOrder(last == null || last.getSortOrder() == null ? 10 : last.getSortOrder() + 10);
        }
        mapper.insert(enhancement);
        return get(enhancement.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EquipmentEnhancement update(Long id, EquipmentEnhancement enhancement) {
        get(id);
        if (enhancement == null) enhancement = new EquipmentEnhancement();
        enhancement.setId(id);
        validate(enhancement, id);
        mapper.updateById(enhancement);
        return get(id);
    }

    /** 删除强化时同步摘除阵营装备上的主要 / 次要引用 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        get(id);
        factionEquipmentMapper.update(null, Wrappers.lambdaUpdate(FactionEquipment.class)
                .eq(FactionEquipment::getPrimaryEnhancementId, id)
                .set(FactionEquipment::getPrimaryEnhancementId, null));
        for (FactionEquipment row : factionEquipmentMapper.selectList(Wrappers.lambdaQuery(FactionEquipment.class)
                .isNotNull(FactionEquipment::getSecondaryEnhancementIds))) {
            List<Long> ids = parseIds(row.getSecondaryEnhancementIds());
            if (!ids.remove(id)) continue;
            row.setSecondaryEnhancementIds(writeIds(ids));
            factionEquipmentMapper.updateById(row);
        }
        mapper.deleteById(id);
    }

    @Override
    public boolean existsCode(String code) {
        return StringUtils.hasText(code) && mapper.selectCount(
                Wrappers.lambdaQuery(EquipmentEnhancement.class).eq(EquipmentEnhancement::getCode, code)) > 0;
    }

    @Override
    public boolean isApplicable(EquipmentEnhancement enhancement, String equipmentCategory) {
        if (enhancement == null || !StringUtils.hasText(equipmentCategory)) return false;
        return parseStrings(enhancement.getAllowedCategories()).contains(equipmentCategory.trim());
    }

    @Override
    public List<EquipmentEnhancement> validateSelection(Long primaryId, String secondaryIdsJson,
                                                         String equipmentCategory,
                                                         Predicate<EquipmentEnhancement> unlocked) {
        Map<Long, EquipmentEnhancement> byId = list().stream()
                .collect(Collectors.toMap(EquipmentEnhancement::getId, e -> e, (a, b) -> a));
        List<EquipmentEnhancement> selected = new ArrayList<>();
        if (primaryId != null) {
            selected.add(requireSelectable(byId.get(primaryId), EquipmentEnhancement.TYPE_PRIMARY,
                    equipmentCategory, unlocked, "主要强化"));
        }
        for (Long id : parseIds(secondaryIdsJson)) {
            if (primaryId != null && primaryId.equals(id)) {
                throw new IllegalArgumentException("同一项装备强化不能同时作为主要强化和次要强化");
            }
            selected.add(requireSelectable(byId.get(id), EquipmentEnhancement.TYPE_SECONDARY,
                    equipmentCategory, unlocked, "次要强化"));
        }
        return selected;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeCategories(Collection<String> categoryNames) {
        if (categoryNames == null || categoryNames.isEmpty()) return;
        Set<String> removing = new LinkedHashSet<>(categoryNames);
        for (EquipmentEnhancement row : mapper.selectList(Wrappers.lambdaQuery(EquipmentEnhancement.class)
                .isNotNull(EquipmentEnhancement::getAllowedCategories))) {
            List<String> categories = parseStrings(row.getAllowedCategories());
            if (!categories.removeAll(removing)) continue;
            row.setAllowedCategories(writeStrings(categories));
            mapper.updateById(row);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void renameCategory(String oldName, String newName) {
        if (!StringUtils.hasText(oldName) || !StringUtils.hasText(newName) || oldName.equals(newName)) return;
        for (EquipmentEnhancement row : mapper.selectList(Wrappers.lambdaQuery(EquipmentEnhancement.class)
                .isNotNull(EquipmentEnhancement::getAllowedCategories))) {
            List<String> categories = parseStrings(row.getAllowedCategories());
            boolean changed = false;
            for (int i = 0; i < categories.size(); i++) {
                if (oldName.equals(categories.get(i))) {
                    categories.set(i, newName);
                    changed = true;
                }
            }
            if (changed) {
                row.setAllowedCategories(writeStrings(new LinkedHashSet<>(categories)));
                mapper.updateById(row);
            }
        }
    }

    private EquipmentEnhancement requireSelectable(EquipmentEnhancement enhancement, String expectedType,
                                                   String equipmentCategory,
                                                   Predicate<EquipmentEnhancement> unlocked,
                                                   String label) {
        if (enhancement == null) throw new IllegalArgumentException("装备强化ID存在无效项");
        if (!expectedType.equals(enhancement.getEnhancementType())) {
            throw new IllegalArgumentException("装备强化「" + enhancement.getName() + "」不是" + label);
        }
        if (!isApplicable(enhancement, equipmentCategory)) {
            throw new IllegalArgumentException("装备强化「" + enhancement.getName() + "」不适用于装备类别「"
                    + (StringUtils.hasText(equipmentCategory) ? equipmentCategory : "未分类") + "」");
        }
        if (unlocked != null && !unlocked.test(enhancement)) {
            throw new IllegalArgumentException("装备强化「" + enhancement.getName() + "」尚未解锁");
        }
        return enhancement;
    }

    private void validate(EquipmentEnhancement enhancement, Long excludeId) {
        if (!StringUtils.hasText(enhancement.getName())) {
            throw new IllegalArgumentException("装备强化名称不能为空");
        }
        enhancement.setName(enhancement.getName().trim());
        String type = enhancement.getEnhancementType();
        if (!EquipmentEnhancement.TYPE_PRIMARY.equals(type) && !EquipmentEnhancement.TYPE_SECONDARY.equals(type)) {
            throw new IllegalArgumentException("强化类型须为主要强化或次要强化");
        }
        if (!StringUtils.hasText(enhancement.getCode())) {
            enhancement.setCode("EE" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
        }
        if (!StringUtils.hasText(enhancement.getColor())) {
            enhancement.setColor(EquipmentEnhancement.TYPE_PRIMARY.equals(type) ? "#d8b45a" : "#38bdf8");
        }
        List<String> categories = parseStrings(enhancement.getAllowedCategories());
        if (StringUtils.hasText(enhancement.getAllowedCategories()) && !enhancement.getAllowedCategories().trim().startsWith("[")) {
            throw new IllegalArgumentException("适用装备类别须为 JSON 字符串数组");
        }
        for (String category : categories) {
            long count = equipmentTypeMapper.selectCount(Wrappers.lambdaQuery(EquipmentType.class)
                    .eq(EquipmentType::getNodeType, "CATEGORY")
                    .eq(EquipmentType::getName, category));
            if (count == 0) throw new IllegalArgumentException("适用装备类别不存在：" + category);
        }
        enhancement.setAllowedCategories(writeStrings(categories));
        validateUnlockRequirement(enhancement.getUnlockType(), enhancement.getUnlockNodeId());

        var nameQuery = Wrappers.lambdaQuery(EquipmentEnhancement.class).eq(EquipmentEnhancement::getName, enhancement.getName());
        var codeQuery = Wrappers.lambdaQuery(EquipmentEnhancement.class).eq(EquipmentEnhancement::getCode, enhancement.getCode());
        if (excludeId != null) {
            nameQuery.ne(EquipmentEnhancement::getId, excludeId);
            codeQuery.ne(EquipmentEnhancement::getId, excludeId);
        }
        if (mapper.selectCount(nameQuery) > 0) throw new IllegalArgumentException("装备强化名称已存在：" + enhancement.getName());
        if (mapper.selectCount(codeQuery) > 0) throw new IllegalArgumentException("装备强化代码已存在：" + enhancement.getCode());
    }

    /** 强化仅支持科技 / 文化单节点解锁需求 */
    private void validateUnlockRequirement(String unlockType, Long unlockNodeId) {
        boolean hasType = StringUtils.hasText(unlockType);
        boolean hasNode = unlockNodeId != null;
        if (!hasType && !hasNode) return;
        if (!hasType || !hasNode) throw new IllegalArgumentException("装备强化的解锁需求须同时选择节点类型与节点");
        if (!UnlockType.TECH.equals(unlockType) && !UnlockType.CULTURE.equals(unlockType)) {
            throw new IllegalArgumentException("装备强化仅支持科技或文化解锁，不支持：" + unlockType);
        }
        if (UnlockType.TECH.equals(unlockType)) {
            TechNode node = techNodeMapper.selectById(unlockNodeId);
            if (node == null) throw new IllegalArgumentException("装备强化的解锁科技不存在，ID: " + unlockNodeId);
            return;
        }
        Culture culture = cultureMapper.selectById(unlockNodeId);
        if (culture == null) throw new IllegalArgumentException("装备强化的解锁文化不存在，ID: " + unlockNodeId);
    }

    private List<String> parseStrings(String json) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            List<String> values = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            if (values == null) return new ArrayList<>();
            return new ArrayList<>(new LinkedHashSet<>(values.stream()
                    .filter(StringUtils::hasText).map(String::trim).collect(Collectors.toList())));
        } catch (Exception e) {
            throw new IllegalArgumentException("装备强化数据格式错误，须为 JSON 字符串数组");
        }
    }

    private List<Long> parseIds(String json) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            List<Long> ids = objectMapper.readValue(json, new TypeReference<List<Long>>() {});
            if (ids == null) return new ArrayList<>();
            return new ArrayList<>(new LinkedHashSet<>(ids));
        } catch (Exception e) {
            throw new IllegalArgumentException("次要强化数据格式错误，须为 JSON 数组");
        }
    }

    private String writeStrings(Collection<String> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (Exception e) {
            throw new IllegalStateException("序列化装备强化适用类别失败");
        }
    }

    private String writeIds(List<Long> ids) {
        try {
            return objectMapper.writeValueAsString(ids);
        } catch (Exception e) {
            throw new IllegalStateException("序列化装备强化ID失败");
        }
    }
}
