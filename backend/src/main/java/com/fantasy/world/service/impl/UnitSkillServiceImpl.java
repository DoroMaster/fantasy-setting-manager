package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.entity.Blueprint;
import com.fantasy.world.entity.Drill;
import com.fantasy.world.entity.FactionUnit;
import com.fantasy.world.entity.Unit;
import com.fantasy.world.entity.UnitSkill;
import com.fantasy.world.mapper.BlueprintMapper;
import com.fantasy.world.mapper.DrillMapper;
import com.fantasy.world.mapper.FactionUnitMapper;
import com.fantasy.world.mapper.UnitMapper;
import com.fantasy.world.mapper.UnitSkillMapper;
import com.fantasy.world.service.UnitSkillService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UnitSkillServiceImpl implements UnitSkillService {

    private final UnitSkillMapper mapper;
    private final DrillMapper drillMapper;
    private final BlueprintMapper blueprintMapper;
    private final UnitMapper unitMapper;
    private final FactionUnitMapper factionUnitMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<UnitSkill> list() {
        return mapper.selectList(Wrappers.lambdaQuery(UnitSkill.class)
                .orderByAsc(UnitSkill::getSortOrder).orderByAsc(UnitSkill::getId));
    }

    @Override
    public UnitSkill get(Long id) {
        UnitSkill skill = mapper.selectById(id);
        if (skill == null) throw new IllegalArgumentException("单位技能不存在，ID: " + id);
        return skill;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UnitSkill create(UnitSkill skill) {
        if (skill == null) skill = new UnitSkill();
        skill.setId(null);
        validate(skill, null);
        if (skill.getSortOrder() == null) {
            UnitSkill last = mapper.selectList(Wrappers.lambdaQuery(UnitSkill.class)
                    .orderByDesc(UnitSkill::getSortOrder).last("LIMIT 1")).stream().findFirst().orElse(null);
            skill.setSortOrder(last == null || last.getSortOrder() == null ? 10 : last.getSortOrder() + 10);
        }
        mapper.insert(skill);
        return get(skill.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UnitSkill update(Long id, UnitSkill skill) {
        UnitSkill existing = get(id);
        if (skill == null) skill = new UnitSkill();
        skill.setId(id);
        validate(skill, id);
        mapper.updateById(skill);
        if (!Objects.equals(existing.getName(), skill.getName())) {
            replaceName(existing.getName(), skill.getName());
        }
        return get(id);
    }

    /** 删除技能时同步摘除操典 / 图纸 / 全局单位 / 阵营单位上的引用（ID 与历史名称） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        UnitSkill skill = get(id);
        forEachSkillIds(json -> removeId(json, id));
        forEachSkillNames(json -> removeName(json, skill.getName()));
        mapper.deleteById(id);
    }

    @Override
    public void validateSkillIds(String json) {
        if (!StringUtils.hasText(json)) return;
        Set<Long> unique = new LinkedHashSet<>(parseIds(json));
        if (unique.isEmpty()) return;
        List<UnitSkill> found = mapper.selectBatchIds(unique);
        if (found == null || found.size() != unique.size()) {
            throw new IllegalArgumentException("单位技能ID存在无效项");
        }
    }

    @Override
    public String resolveNamesJson(String json) {
        if (!StringUtils.hasText(json)) return null;
        List<Long> ids = parseIds(json);
        if (ids.isEmpty()) return "[]";
        Map<Long, UnitSkill> byId = mapper.selectBatchIds(new LinkedHashSet<>(ids)).stream()
                .collect(Collectors.toMap(UnitSkill::getId, Function.identity(), (a, b) -> a));
        List<String> names = new ArrayList<>();
        for (Long id : ids) {
            UnitSkill skill = byId.get(id);
            if (skill != null && !names.contains(skill.getName())) names.add(skill.getName());
        }
        return writeNames(names);
    }

    private void validate(UnitSkill skill, Long excludeId) {
        if (!StringUtils.hasText(skill.getName())) throw new IllegalArgumentException("单位技能名称不能为空");
        skill.setName(skill.getName().trim());
        if (!StringUtils.hasText(skill.getCode())) {
            skill.setCode("US" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
        }
        if (!StringUtils.hasText(skill.getColor())) skill.setColor("#8b5cf6");
        var query = Wrappers.lambdaQuery(UnitSkill.class).eq(UnitSkill::getName, skill.getName());
        if (excludeId != null) query.ne(UnitSkill::getId, excludeId);
        if (mapper.selectCount(query) > 0) throw new IllegalArgumentException("单位技能名称已存在：" + skill.getName());
        var codeQuery = Wrappers.lambdaQuery(UnitSkill.class).eq(UnitSkill::getCode, skill.getCode());
        if (excludeId != null) codeQuery.ne(UnitSkill::getId, excludeId);
        if (mapper.selectCount(codeQuery) > 0) throw new IllegalArgumentException("单位技能代码已存在：" + skill.getCode());
    }

    private List<Long> parseIds(String json) {
        try {
            List<Long> ids = objectMapper.readValue(json, new TypeReference<List<Long>>() {});
            return ids == null ? new ArrayList<>() : ids;
        } catch (Exception e) {
            throw new IllegalArgumentException("单位技能数据格式错误，须为 JSON 数组");
        }
    }

    private List<String> parseNames(String json) {
        try {
            List<String> names = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            return names == null ? new ArrayList<>() : names;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String writeNames(List<String> names) {
        try {
            return objectMapper.writeValueAsString(names);
        } catch (Exception e) {
            throw new IllegalStateException("序列化单位技能失败");
        }
    }

    private String removeId(String json, Long id) {
        List<Long> ids = parseIds(json);
        if (!ids.remove(id)) return json;
        return writeIds(ids);
    }

    private String writeIds(List<Long> ids) {
        try {
            return objectMapper.writeValueAsString(ids);
        } catch (Exception e) {
            throw new IllegalStateException("序列化单位技能失败");
        }
    }

    private String removeName(String json, String name) {
        List<String> names = parseNames(json);
        if (!names.remove(name)) return json;
        return writeNames(names);
    }

    private void replaceName(String oldName, String newName) {
        if (!StringUtils.hasText(oldName)) return;
        forEachSkillNames(json -> {
            List<String> names = parseNames(json);
            boolean changed = false;
            for (int i = 0; i < names.size(); i++) {
                if (Objects.equals(names.get(i), oldName)) {
                    names.set(i, newName);
                    changed = true;
                }
            }
            return changed ? writeNames(names) : json;
        });
    }

    /** 对四类来源的 skill_ids 统一应用转换（未变化时不写库） */
    private void forEachSkillIds(Function<String, String> converter) {
        for (Drill row : drillMapper.selectList(Wrappers.lambdaQuery(Drill.class).isNotNull(Drill::getSkillIds))) {
            String next = converter.apply(row.getSkillIds());
            if (!Objects.equals(next, row.getSkillIds())) {
                row.setSkillIds(next);
                drillMapper.updateById(row);
            }
        }
        for (Blueprint row : blueprintMapper.selectList(Wrappers.lambdaQuery(Blueprint.class).isNotNull(Blueprint::getSkillIds))) {
            String next = converter.apply(row.getSkillIds());
            if (!Objects.equals(next, row.getSkillIds())) {
                row.setSkillIds(next);
                blueprintMapper.updateById(row);
            }
        }
        for (Unit row : unitMapper.selectList(Wrappers.lambdaQuery(Unit.class).isNotNull(Unit::getSkillIds))) {
            String next = converter.apply(row.getSkillIds());
            if (!Objects.equals(next, row.getSkillIds())) {
                row.setSkillIds(next);
                unitMapper.updateById(row);
            }
        }
        for (FactionUnit row : factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class).isNotNull(FactionUnit::getSkillIds))) {
            String next = converter.apply(row.getSkillIds());
            if (!Objects.equals(next, row.getSkillIds())) {
                row.setSkillIds(next);
                factionUnitMapper.updateById(row);
            }
        }
        for (Unit row : unitMapper.selectList(Wrappers.lambdaQuery(Unit.class).isNotNull(Unit::getAbilitySkillIds))) {
            String next = converter.apply(row.getAbilitySkillIds());
            if (!Objects.equals(next, row.getAbilitySkillIds())) {
                row.setAbilitySkillIds(next);
                unitMapper.updateById(row);
            }
        }
        for (FactionUnit row : factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class).isNotNull(FactionUnit::getAbilitySkillIds))) {
            String next = converter.apply(row.getAbilitySkillIds());
            if (!Objects.equals(next, row.getAbilitySkillIds())) {
                row.setAbilitySkillIds(next);
                factionUnitMapper.updateById(row);
            }
        }
    }

    /** 对四类来源的 skills 名称数组统一应用转换（未变化时不写库） */
    private void forEachSkillNames(Function<String, String> converter) {
        for (Drill row : drillMapper.selectList(Wrappers.lambdaQuery(Drill.class).isNotNull(Drill::getSkills))) {
            String next = converter.apply(row.getSkills());
            if (!Objects.equals(next, row.getSkills())) {
                row.setSkills(next);
                drillMapper.updateById(row);
            }
        }
        for (Blueprint row : blueprintMapper.selectList(Wrappers.lambdaQuery(Blueprint.class).isNotNull(Blueprint::getSkills))) {
            String next = converter.apply(row.getSkills());
            if (!Objects.equals(next, row.getSkills())) {
                row.setSkills(next);
                blueprintMapper.updateById(row);
            }
        }
        for (Unit row : unitMapper.selectList(Wrappers.lambdaQuery(Unit.class).isNotNull(Unit::getSkills))) {
            String next = converter.apply(row.getSkills());
            if (!Objects.equals(next, row.getSkills())) {
                row.setSkills(next);
                unitMapper.updateById(row);
            }
        }
        for (FactionUnit row : factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class).isNotNull(FactionUnit::getSkills))) {
            String next = converter.apply(row.getSkills());
            if (!Objects.equals(next, row.getSkills())) {
                row.setSkills(next);
                factionUnitMapper.updateById(row);
            }
        }
        for (Unit row : unitMapper.selectList(Wrappers.lambdaQuery(Unit.class).isNotNull(Unit::getAbilities))) {
            String next = converter.apply(row.getAbilities());
            if (!Objects.equals(next, row.getAbilities())) {
                row.setAbilities(next);
                unitMapper.updateById(row);
            }
        }
        for (FactionUnit row : factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class).isNotNull(FactionUnit::getAbilities))) {
            String next = converter.apply(row.getAbilities());
            if (!Objects.equals(next, row.getAbilities())) {
                row.setAbilities(next);
                factionUnitMapper.updateById(row);
            }
        }
    }
}
