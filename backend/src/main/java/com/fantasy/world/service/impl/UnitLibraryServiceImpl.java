package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.common.Era;
import com.fantasy.world.common.UnlockType;
import com.fantasy.world.common.UnitRank;
import com.fantasy.world.dto.UnlockReference;
import com.fantasy.world.entity.Blueprint;
import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.Drill;
import com.fantasy.world.entity.EquipmentEnhancement;
import com.fantasy.world.entity.FactionUnit;
import com.fantasy.world.entity.PolityNode;
import com.fantasy.world.entity.TechNode;
import com.fantasy.world.entity.Race;
import com.fantasy.world.entity.Unit;
import com.fantasy.world.mapper.BlueprintMapper;
import com.fantasy.world.mapper.CultureMapper;
import com.fantasy.world.mapper.DrillMapper;
import com.fantasy.world.mapper.FactionUnitMapper;
import com.fantasy.world.mapper.PolityNodeMapper;
import com.fantasy.world.mapper.RaceMapper;
import com.fantasy.world.mapper.TechNodeMapper;
import com.fantasy.world.mapper.UnitMapper;
import com.fantasy.world.service.EquipmentEnhancementService;
import com.fantasy.world.service.UnitLibraryService;
import com.fantasy.world.service.UnitSkillService;
import com.fantasy.world.service.UnitTagService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 单位全局库业务实现：操典/图纸校验，JSON 字段格式校验，删除时清理阵营引用。 */
@Service
@RequiredArgsConstructor
public class UnitLibraryServiceImpl implements UnitLibraryService {

    private final DrillMapper drillMapper;
    private final BlueprintMapper blueprintMapper;
    private final CultureMapper cultureMapper;
    private final FactionUnitMapper factionUnitMapper;
    private final TechNodeMapper techNodeMapper;
    private final PolityNodeMapper polityNodeMapper;
    private final RaceMapper raceMapper;
    private final UnitMapper unitMapper;
    private final UnitTagService unitTagService;
    private final UnitSkillService unitSkillService;
    private final EquipmentEnhancementService equipmentEnhancementService;
    private final ObjectMapper objectMapper;

    @Override
    public List<Drill> listDrills() {
        return drillMapper.selectList(Wrappers.lambdaQuery(Drill.class)
                .orderByAsc(Drill::getSortOrder).orderByAsc(Drill::getId));
    }

    @Override
    public Drill getDrill(Long id) {
        Drill drill = drillMapper.selectById(id);
        if (drill == null) throw new IllegalArgumentException("训练操典不存在，ID: " + id);
        return drill;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Drill createDrill(Drill drill) {
        drill.setId(null);
        validateDrill(drill);
        if (drill.getSortOrder() == null) drill.setSortOrder(nextDrillOrder());
        drillMapper.insert(drill);
        return getDrill(drill.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Drill updateDrill(Long id, Drill drill) {
        Drill existing = getDrill(id);
        Set<Long> oldTags = tagSet(existing.getTagIds());
        Set<Long> oldSkills = skillSet(existing.getSkillIds());
        drill.setId(id);
        validateDrill(drill);
        drillMapper.updateById(drill);
        Set<Long> newTags = tagSet(drill.getTagIds());
        if (!oldTags.equals(newTags)) {
            syncSourceTagChanges(
                    unitMapper.selectList(Wrappers.lambdaQuery(Unit.class).eq(Unit::getDrillId, id)),
                    factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class).eq(FactionUnit::getDrillId, id)),
                    oldTags, newTags);
        }
        Set<Long> newSkills = skillSet(drill.getSkillIds());
        if (!oldSkills.equals(newSkills)) {
            syncSourceSkillChanges(
                    unitMapper.selectList(Wrappers.lambdaQuery(Unit.class).eq(Unit::getDrillId, id)),
                    factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class).eq(FactionUnit::getDrillId, id)),
                    oldSkills, newSkills);
        }
        return getDrill(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDrill(Long id) {
        if (drillMapper.selectById(id) == null) return;
        // 显式 SET NULL：updateById 默认忽略 null 字段，必须用 UpdateWrapper 才能真正摘除引用
        factionUnitMapper.update(null, Wrappers.lambdaUpdate(FactionUnit.class)
                .eq(FactionUnit::getDrillId, id).set(FactionUnit::getDrillId, null));
        unitMapper.update(null, Wrappers.lambdaUpdate(Unit.class)
                .eq(Unit::getDrillId, id).set(Unit::getDrillId, null));
        drillMapper.deleteById(id);
    }

    @Override
    public List<Blueprint> listBlueprints(String type) {
        return blueprintMapper.selectList(Wrappers.lambdaQuery(Blueprint.class)
                .eq(StringUtils.hasText(type), Blueprint::getType, type)
                .orderByAsc(Blueprint::getSortOrder).orderByAsc(Blueprint::getId));
    }

    @Override
    public Blueprint getBlueprint(Long id) {
        Blueprint blueprint = blueprintMapper.selectById(id);
        if (blueprint == null) throw new IllegalArgumentException("制造图纸不存在，ID: " + id);
        return blueprint;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Blueprint createBlueprint(Blueprint blueprint) {
        blueprint.setId(null);
        validateBlueprint(blueprint);
        if (blueprint.getSortOrder() == null) blueprint.setSortOrder(nextBlueprintOrder());
        blueprintMapper.insert(blueprint);
        return getBlueprint(blueprint.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Blueprint updateBlueprint(Long id, Blueprint blueprint) {
        Blueprint existing = getBlueprint(id);
        Set<Long> oldTags = tagSet(existing.getTagIds());
        Set<Long> oldSkills = skillSet(existing.getSkillIds());
        blueprint.setId(id);
        validateBlueprint(blueprint);
        blueprintMapper.updateById(blueprint);
        Set<Long> newTags = tagSet(blueprint.getTagIds());
        if (!oldTags.equals(newTags)) {
            syncSourceTagChanges(
                    unitMapper.selectList(Wrappers.lambdaQuery(Unit.class).eq(Unit::getBlueprintId, id)),
                    factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class).eq(FactionUnit::getBlueprintId, id)),
                    oldTags, newTags);
        }
        Set<Long> newSkills = skillSet(blueprint.getSkillIds());
        if (!oldSkills.equals(newSkills)) {
            syncSourceSkillChanges(
                    unitMapper.selectList(Wrappers.lambdaQuery(Unit.class).eq(Unit::getBlueprintId, id)),
                    factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class).eq(FactionUnit::getBlueprintId, id)),
                    oldSkills, newSkills);
        }
        return getBlueprint(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBlueprint(Long id) {
        if (blueprintMapper.selectById(id) == null) return;
        factionUnitMapper.update(null, Wrappers.lambdaUpdate(FactionUnit.class)
                .eq(FactionUnit::getBlueprintId, id).set(FactionUnit::getBlueprintId, null));
        unitMapper.update(null, Wrappers.lambdaUpdate(Unit.class)
                .eq(Unit::getBlueprintId, id).set(Unit::getBlueprintId, null));
        blueprintMapper.deleteById(id);
    }

    // ==================== 来源标签联动 ====================

    private Set<Long> tagSet(String json) {
        if (!StringUtils.hasText(json)) return new LinkedHashSet<>();
        return new LinkedHashSet<>(parseLongArray(json, "单位标签"));
    }

    /** 单位当前来源（操典/图纸）携带的标签 */
    private Set<Long> sourceTagSet(Unit unit) {
        if (Unit.TYPE_DRILL.equals(unit.getType()) && unit.getDrillId() != null) {
            Drill drill = drillMapper.selectById(unit.getDrillId());
            return drill == null ? new LinkedHashSet<>() : tagSet(drill.getTagIds());
        }
        if (Unit.TYPE_CRAFTED.equals(unit.getType()) && unit.getBlueprintId() != null) {
            Blueprint blueprint = blueprintMapper.selectById(unit.getBlueprintId());
            return blueprint == null ? new LinkedHashSet<>() : tagSet(blueprint.getTagIds());
        }
        return new LinkedHashSet<>();
    }

    /** 移除旧来源标签、补入新来源标签，单位自有标签保持原顺序 */
    private String replaceSourceTags(String json, Set<Long> oldTags, Set<Long> newTags) {
        List<Long> current = StringUtils.hasText(json) ? parseLongArray(json, "单位标签") : new ArrayList<>();
        List<Long> next = new ArrayList<>();
        for (Long id : current) {
            if (id != null && !oldTags.contains(id) && !next.contains(id)) next.add(id);
        }
        for (Long id : newTags) {
            if (id != null && !next.contains(id)) next.add(id);
        }
        try {
            return objectMapper.writeValueAsString(next);
        } catch (Exception e) {
            throw new IllegalStateException("序列化单位标签失败");
        }
    }

    /** 同步关联单位：全局单位、直接关联阵营单位、经 source_unit_id 导入的阵营单位 */
    private void syncSourceTagChanges(List<Unit> units, List<FactionUnit> factionUnits,
                                      Set<Long> oldTags, Set<Long> newTags) {
        Map<Long, FactionUnit> linked = new LinkedHashMap<>();
        for (FactionUnit unit : factionUnits) linked.put(unit.getId(), unit);
        List<Long> unitIds = units.stream().map(Unit::getId).filter(Objects::nonNull).collect(Collectors.toList());
        if (!unitIds.isEmpty()) {
            for (FactionUnit imported : factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class)
                    .in(FactionUnit::getSourceUnitId, unitIds))) {
                linked.putIfAbsent(imported.getId(), imported);
            }
        }
        for (Unit unit : units) {
            String next = replaceSourceTags(unit.getTagIds(), oldTags, newTags);
            if (!Objects.equals(next, unit.getTagIds())) {
                unitMapper.update(null, Wrappers.lambdaUpdate(Unit.class)
                        .eq(Unit::getId, unit.getId()).set(Unit::getTagIds, next));
            }
        }
        for (FactionUnit unit : linked.values()) {
            String next = replaceSourceTags(unit.getTagIds(), oldTags, newTags);
            if (!Objects.equals(next, unit.getTagIds())) {
                factionUnitMapper.update(null, Wrappers.lambdaUpdate(FactionUnit.class)
                        .eq(FactionUnit::getId, unit.getId()).set(FactionUnit::getTagIds, next));
            }
        }
    }

    // ==================== 单位技能联动 ====================

    private Set<Long> skillSet(String json) {
        if (!StringUtils.hasText(json)) return new LinkedHashSet<>();
        return new LinkedHashSet<>(parseLongArray(json, "单位技能"));
    }

    /** skill_ids 变更时同步历史 skills 名称列；旧客户端未提交 skill_ids 时保留原值 */
    private void syncSkillNames(String skillIds, java.util.function.Consumer<String> setter) {
        String names = unitSkillService.resolveNamesJson(skillIds);
        if (names != null) setter.accept(names);
    }

    /** 来源技能变更时同步尚未单独改动的关联单位（全局单位 / 阵营单位 / 导入单位） */
    private void syncSourceSkillChanges(List<Unit> units, List<FactionUnit> factionUnits,
                                        Set<Long> oldSkills, Set<Long> newSkills) {
        String idsJson;
        try {
            idsJson = objectMapper.writeValueAsString(new ArrayList<>(newSkills));
        } catch (Exception e) {
            throw new IllegalStateException("序列化单位技能失败");
        }
        String namesJson = unitSkillService.resolveNamesJson(idsJson);
        List<FactionUnit> linked = new ArrayList<>(factionUnits);
        List<Long> unitIds = units.stream().map(Unit::getId).filter(Objects::nonNull).collect(Collectors.toList());
        if (!unitIds.isEmpty()) {
            for (FactionUnit imported : factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class)
                    .in(FactionUnit::getSourceUnitId, unitIds))) {
                if (linked.stream().noneMatch((u) -> Objects.equals(u.getId(), imported.getId()))) linked.add(imported);
            }
        }
        for (Unit unit : units) {
            if (skillSet(unit.getSkillIds()).equals(oldSkills)) {
                unitMapper.update(null, Wrappers.lambdaUpdate(Unit.class).eq(Unit::getId, unit.getId())
                        .set(Unit::getSkillIds, idsJson).set(Unit::getSkills, namesJson));
            }
        }
        for (FactionUnit unit : linked) {
            if (skillSet(unit.getSkillIds()).equals(oldSkills)) {
                factionUnitMapper.update(null, Wrappers.lambdaUpdate(FactionUnit.class).eq(FactionUnit::getId, unit.getId())
                        .set(FactionUnit::getSkillIds, idsJson).set(FactionUnit::getSkills, namesJson));
            }
        }
    }

    // ==================== 解锁需求反查 ====================

    @Override
    public List<UnlockReference> listUnlockReferences() {
        Map<String, UnlockReference> grouped = new LinkedHashMap<>();
        for (Drill drill : listDrills()) {
            addReference(grouped, drill.getUnlockType(), drill.getUnlockNodeId(),
                    new UnlockReference.Item(drill.getId(), drill.getName()), "drill");
        }
        for (Blueprint blueprint : listBlueprints(null)) {
            addReference(grouped, blueprint.getUnlockType(), blueprint.getUnlockNodeId(),
                    new UnlockReference.Item(blueprint.getId(), blueprint.getName()), "blueprint");
        }
        for (EquipmentEnhancement enhancement : equipmentEnhancementService.list()) {
            addReference(grouped, enhancement.getUnlockType(), enhancement.getUnlockNodeId(),
                    new UnlockReference.Item(enhancement.getId(), enhancement.getName()), "enhancement");
        }
        return new ArrayList<>(grouped.values());
    }

    private void addReference(Map<String, UnlockReference> grouped, String unlockType, Long unlockNodeId,
                              UnlockReference.Item item, String kind) {
        if (!StringUtils.hasText(unlockType) || unlockNodeId == null || !UnlockType.isValid(unlockType)) return;
        String key = unlockType + "#" + unlockNodeId;
        UnlockReference ref = grouped.computeIfAbsent(key, k -> new UnlockReference(unlockType, unlockNodeId));
        if ("drill".equals(kind)) ref.getDrills().add(item);
        else if ("blueprint".equals(kind)) ref.getBlueprints().add(item);
        else if ("enhancement".equals(kind)) ref.getEnhancements().add(item);
    }

    // ==================== 文化解锁内容 ====================

    @Override
    public Map<String, Object> listCultureContent(Long cultureId) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("drills", cultureDrills(cultureId));
        result.put("blueprints", cultureBlueprints(cultureId));
        result.put("enhancements", cultureEnhancements(cultureId));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> copyCultureContentFromParent(Long cultureId) {
        Culture culture = requireCulture(cultureId);
        if (culture.getParentId() == null) {
            throw new IllegalArgumentException("主文化没有可复制的上级文化");
        }
        Culture parent = requireCulture(culture.getParentId());
        List<Drill> sourceDrills = cultureDrills(parent.getId());
        List<Blueprint> sourceBlueprints = cultureBlueprints(parent.getId());
        List<EquipmentEnhancement> sourceEnhancements = cultureEnhancements(parent.getId());

        for (Drill source : sourceDrills) createDrill(copyDrillForCulture(source, culture));
        for (Blueprint source : sourceBlueprints) createBlueprint(copyBlueprintForCulture(source, culture));
        for (EquipmentEnhancement source : sourceEnhancements) {
            equipmentEnhancementService.create(copyEnhancementForCulture(source, culture));
        }

        Map<String, Object> result = listCultureContent(cultureId);
        result.put("copiedDrills", sourceDrills.size());
        result.put("copiedBlueprints", sourceBlueprints.size());
        result.put("copiedEnhancements", sourceEnhancements.size());
        return result;
    }

    private List<Drill> cultureDrills(Long cultureId) {
        if (cultureId == null) return new ArrayList<>();
        return drillMapper.selectList(Wrappers.lambdaQuery(Drill.class)
                .eq(Drill::getUnlockType, UnlockType.CULTURE)
                .eq(Drill::getUnlockNodeId, cultureId)
                .orderByAsc(Drill::getSortOrder).orderByAsc(Drill::getId));
    }

    private List<Blueprint> cultureBlueprints(Long cultureId) {
        if (cultureId == null) return new ArrayList<>();
        return blueprintMapper.selectList(Wrappers.lambdaQuery(Blueprint.class)
                .eq(Blueprint::getUnlockType, UnlockType.CULTURE)
                .eq(Blueprint::getUnlockNodeId, cultureId)
                .orderByAsc(Blueprint::getSortOrder).orderByAsc(Blueprint::getId));
    }

    private List<EquipmentEnhancement> cultureEnhancements(Long cultureId) {
        if (cultureId == null) return new ArrayList<>();
        return equipmentEnhancementService.list().stream()
                .filter(e -> UnlockType.CULTURE.equals(e.getUnlockType())
                        && cultureId.equals(e.getUnlockNodeId()))
                .collect(Collectors.toList());
    }

    private Culture requireCulture(Long cultureId) {
        if (cultureId == null) throw new IllegalArgumentException("文化ID不能为空");
        Culture culture = cultureMapper.selectById(cultureId);
        if (culture == null) throw new IllegalArgumentException("文化不存在，ID: " + cultureId);
        return culture;
    }

    private Drill copyDrillForCulture(Drill source, Culture culture) {
        Drill copy = new Drill();
        copy.setCode(uniqueCode("CULTURE_" + culture.getId() + "_DRILL"));
        copy.setName(copyName(source.getName(), culture.getName()));
        copy.setDescription(source.getDescription());
        copy.setEra(source.getEra());
        copy.setWeaponType(source.getWeaponType());
        copy.setArmorType(source.getArmorType());
        copy.setEquipCategoryMap(source.getEquipCategoryMap());
        copy.setSkills(source.getSkills());
        copy.setSkillIds(source.getSkillIds());
        copy.setEquipSlots(source.getEquipSlots());
        copy.setTagIds(source.getTagIds());
        copy.setUnlockType(UnlockType.CULTURE);
        copy.setUnlockNodeId(culture.getId());
        return copy;
    }

    private Blueprint copyBlueprintForCulture(Blueprint source, Culture culture) {
        Blueprint copy = new Blueprint();
        copy.setCode(uniqueCode("CULTURE_" + culture.getId() + "_BLUEPRINT"));
        copy.setName(copyName(source.getName(), culture.getName()));
        copy.setType(source.getType());
        copy.setDescription(source.getDescription());
        copy.setEra(source.getEra());
        copy.setOutputName(source.getOutputName());
        copy.setOutputCategory(source.getOutputCategory());
        copy.setEnergy(source.getEnergy());
        copy.setMaterial(source.getMaterial());
        copy.setEquipSlots(source.getEquipSlots());
        copy.setEquipCategoryMap(source.getEquipCategoryMap());
        copy.setSkills(source.getSkills());
        copy.setSkillIds(source.getSkillIds());
        copy.setResources(source.getResources());
        copy.setTagIds(source.getTagIds());
        copy.setUnlockType(UnlockType.CULTURE);
        copy.setUnlockNodeId(culture.getId());
        return copy;
    }

    private EquipmentEnhancement copyEnhancementForCulture(EquipmentEnhancement source, Culture culture) {
        EquipmentEnhancement copy = new EquipmentEnhancement();
        copy.setCode(uniqueCode("CULTURE_" + culture.getId() + "_ENHANCEMENT"));
        copy.setName(copyName(source.getName(), culture.getName()));
        copy.setDescription(source.getDescription());
        copy.setEnhancementType(source.getEnhancementType());
        copy.setColor(source.getColor());
        copy.setAllowedCategories(source.getAllowedCategories());
        copy.setUnlockType(UnlockType.CULTURE);
        copy.setUnlockNodeId(culture.getId());
        return copy;
    }

    private String copyName(String sourceName, String cultureName) {
        String base = StringUtils.hasText(sourceName) ? sourceName.trim() : "未命名";
        String full = base + " · " + (cultureName == null ? "文化" : cultureName);
        return full.length() <= 100 ? full : full.substring(0, 100);
    }

    private String uniqueCode(String prefix) {
        String code = prefix;
        int index = 1;
        while (drillMapper.selectCount(Wrappers.lambdaQuery(Drill.class).eq(Drill::getCode, code)) > 0
                || blueprintMapper.selectCount(Wrappers.lambdaQuery(Blueprint.class).eq(Blueprint::getCode, code)) > 0
                || equipmentEnhancementService.existsCode(code)) {
            code = prefix + "_" + index++;
        }
        return code;
    }

    // ==================== 单位列表 ====================

    @Override
    public List<Unit> listUnits() {
        List<Unit> rows = unitMapper.selectList(Wrappers.lambdaQuery(Unit.class)
                .orderByAsc(Unit::getSortOrder).orderByAsc(Unit::getId));
        for (Unit unit : rows) unit.setInheritedTagIds(inheritedTagIds(unit));
        return rows;
    }

    @Override
    public Unit getUnit(Long id) {
        Unit unit = unitMapper.selectById(id);
        if (unit == null) throw new IllegalArgumentException("单位不存在，ID: " + id);
        unit.setInheritedTagIds(inheritedTagIds(unit));
        return unit;
    }

    /** 操典单位/制造单位的固定标签由来源操典/图纸动态解析，始终反映来源的最新配置 */
    private List<Long> inheritedTagIds(Unit unit) {
        String json = null;
        if (Unit.TYPE_DRILL.equals(unit.getType()) && unit.getDrillId() != null) {
            Drill drill = drillMapper.selectById(unit.getDrillId());
            if (drill != null) json = drill.getTagIds();
        } else if (Unit.TYPE_CRAFTED.equals(unit.getType()) && unit.getBlueprintId() != null) {
            Blueprint blueprint = blueprintMapper.selectById(unit.getBlueprintId());
            if (blueprint != null) json = blueprint.getTagIds();
        }
        return new ArrayList<>(tagSet(json));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Unit createUnit(Unit unit) {
        unit.setId(null);
        validateUnitTemplate(unit);
        if (unit.getSortOrder() == null) unit.setSortOrder(nextUnitOrder());
        unitMapper.insert(unit);
        return getUnit(unit.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Unit updateUnit(Long id, Unit unit) {
        Unit existing = getUnit(id);
        Set<Long> oldSourceTags = sourceTagSet(existing);
        unit.setId(id);
        // 旧客户端未提交位阶时保留原值，避免误降级为核心
        if (unit.getUnitRank() == null) unit.setUnitRank(existing.getUnitRank());
        validateUnitTemplate(unit);
        Set<Long> newSourceTags = sourceTagSet(unit);
        boolean sourceChanged = !oldSourceTags.equals(newSourceTags);
        if (sourceChanged) unit.setTagIds(replaceSourceTags(unit.getTagIds(), oldSourceTags, newSourceTags));
        unitMapper.updateById(unit);
        // 切换单位类型时显式清空另一种来源：updateById 默认跳过 null 字段
        if (Unit.TYPE_DRILL.equals(unit.getType())) {
            unitMapper.update(null, Wrappers.lambdaUpdate(Unit.class)
                    .eq(Unit::getId, id).set(Unit::getBlueprintId, null));
        } else if (Unit.TYPE_CRAFTED.equals(unit.getType())) {
            unitMapper.update(null, Wrappers.lambdaUpdate(Unit.class)
                    .eq(Unit::getId, id).set(Unit::getDrillId, null));
        } else {
            unitMapper.update(null, Wrappers.lambdaUpdate(Unit.class)
                    .eq(Unit::getId, id)
                    .set(Unit::getDrillId, null).set(Unit::getBlueprintId, null));
        }
        if (sourceChanged) {
            List<FactionUnit> imported = factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class)
                    .eq(FactionUnit::getSourceUnitId, id));
            for (FactionUnit linked : imported) {
                String next = replaceSourceTags(linked.getTagIds(), oldSourceTags, newSourceTags);
                if (!Objects.equals(next, linked.getTagIds())) {
                    factionUnitMapper.update(null, Wrappers.lambdaUpdate(FactionUnit.class)
                            .eq(FactionUnit::getId, linked.getId()).set(FactionUnit::getTagIds, next));
                }
            }
        }
        return getUnit(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUnit(Long id) {
        if (unitMapper.selectById(id) == null) return;
        // 摘除阵营单位对全局单位的来源引用，保留已导入的单位本身
        factionUnitMapper.update(null, Wrappers.lambdaUpdate(FactionUnit.class)
                .eq(FactionUnit::getSourceUnitId, id).set(FactionUnit::getSourceUnitId, null));
        unitMapper.deleteById(id);
    }

    private void validateUnitTemplate(Unit unit) {
        if (!StringUtils.hasText(unit.getName())) {
            throw new IllegalArgumentException("单位名称不能为空");
        }
        unit.setName(unit.getName().trim());
        String type = unit.getType();
        if (!Unit.TYPE_DRILL.equals(type) && !Unit.TYPE_CRAFTED.equals(type) && !Unit.TYPE_NATIVE.equals(type)) {
            throw new IllegalArgumentException("单位类型须为 DRILL / CRAFTED / NATIVE");
        }
        // 操典单位必须关联操典，制造单位必须关联单位图纸，原生单位不保留来源
        if (Unit.TYPE_DRILL.equals(type)) {
            if (unit.getDrillId() == null) {
                throw new IllegalArgumentException("操典单位须选择来源训练操典");
            }
            if (drillMapper.selectById(unit.getDrillId()) == null) {
                throw new IllegalArgumentException("来源训练操典不存在，ID: " + unit.getDrillId());
            }
            unit.setBlueprintId(null);
        } else if (Unit.TYPE_CRAFTED.equals(type)) {
            if (unit.getBlueprintId() == null) {
                throw new IllegalArgumentException("制造单位须选择来源单位图纸");
            }
            Blueprint blueprint = blueprintMapper.selectById(unit.getBlueprintId());
            if (blueprint == null || !Blueprint.TYPE_UNIT.equals(blueprint.getType())) {
                throw new IllegalArgumentException("来源须为 UNIT 类型的单位图纸，ID: " + unit.getBlueprintId());
            }
            unit.setDrillId(null);
        } else {
            unit.setDrillId(null);
            unit.setBlueprintId(null);
        }
        if (!StringUtils.hasText(unit.getEra())) unit.setEra(Era.TRIBE);
        if (!Era.isValid(unit.getEra())) throw new IllegalArgumentException("无效的时代：" + unit.getEra());
        unit.setUnitRank(UnitRank.normalize(unit.getUnitRank()));
        validateTechIds(unit.getReqTechIds());
        validateRaceIds(unit.getReqRaceIds());
        unitSkillService.validateSkillIds(unit.getSkillIds());
        syncSkillNames(unit.getSkillIds(), unit::setSkills);
        validateStringArray(unit.getSkills(), "固有技能");
        unitSkillService.validateSkillIds(unit.getAbilitySkillIds());
        syncSkillNames(unit.getAbilitySkillIds(), unit::setAbilities);
        if (StringUtils.hasText(unit.getAbilitySkillIds())) validateStringArray(unit.getAbilities(), "特有能力");
        unitTagService.validateTagIds(unit.getTagIds());
    }

    private void validateRaceIds(String json) {
        if (!StringUtils.hasText(json)) return;
        List<Long> ids = parseLongArray(json, "所需种族");
        if (ids.isEmpty()) return;
        List<Race> found = raceMapper.selectBatchIds(ids);
        if (found == null || found.size() != new java.util.LinkedHashSet<>(ids).size()) {
            throw new IllegalArgumentException("所需种族ID存在无效项");
        }
    }

    private void validateDrill(Drill drill) {
        if (!StringUtils.hasText(drill.getName())) {
            throw new IllegalArgumentException("训练操典名称不能为空");
        }
        drill.setName(drill.getName().trim());
        if (!StringUtils.hasText(drill.getEra())) drill.setEra(Era.TRIBE);
        if (!Era.isValid(drill.getEra())) {
            throw new IllegalArgumentException("无效的时代：" + drill.getEra());
        }
        validateUnlockRequirement(drill.getUnlockType(), drill.getUnlockNodeId(), "训练操典");
        // 旧科技列表不再参与解锁判定，避免与新解锁需求并存造成歧义
        drill.setReqTechIds(null);
        unitSkillService.validateSkillIds(drill.getSkillIds());
        syncSkillNames(drill.getSkillIds(), drill::setSkills);
        validateStringArray(drill.getSkills(), "技能");
        validateStringArray(drill.getEquipSlots(), "可配置装备类型");
        validateCategoryArray(drill.getWeaponType(), "使用武器类别");
        validateCategoryArray(drill.getArmorType(), "使用护甲类别");
        validateEquipCategoryMap(drill.getEquipCategoryMap());
        syncLegacyCategoryFields(drill);
        unitTagService.validateTagIds(drill.getTagIds());
    }

    private void validateBlueprint(Blueprint blueprint) {
        if (!StringUtils.hasText(blueprint.getName())) {
            throw new IllegalArgumentException("制造图纸名称不能为空");
        }
        blueprint.setName(blueprint.getName().trim());
        String type = blueprint.getType();
        if (!Blueprint.TYPE_EQUIPMENT.equals(type) && !Blueprint.TYPE_UNIT.equals(type)) {
            throw new IllegalArgumentException("图纸类型须为 EQUIPMENT 或 UNIT");
        }
        if (!StringUtils.hasText(blueprint.getEra())) blueprint.setEra(Era.TRIBE);
        if (!Era.isValid(blueprint.getEra())) {
            throw new IllegalArgumentException("无效的时代：" + blueprint.getEra());
        }
        validateUnlockRequirement(blueprint.getUnlockType(), blueprint.getUnlockNodeId(), "制造图纸");
        // 旧科技列表不再参与解锁判定，避免与新解锁需求并存造成歧义
        blueprint.setReqTechIds(null);
        validateStringArray(blueprint.getEquipSlots(), "可配置装备类型");
        unitSkillService.validateSkillIds(blueprint.getSkillIds());
        syncSkillNames(blueprint.getSkillIds(), blueprint::setSkills);
        validateStringArray(blueprint.getSkills(), "固有技能");
        validateEquipCategoryMap(blueprint.getEquipCategoryMap());
        validateResources(blueprint.getResources());
        unitTagService.validateTagIds(blueprint.getTagIds());
    }

    private void validateTechIds(String json) {
        if (!StringUtils.hasText(json)) return;
        List<Long> ids = parseLongArray(json, "解锁科技");
        if (ids.isEmpty()) return;
        List<TechNode> found = techNodeMapper.selectBatchIds(ids);
        if (found.size() != ids.size()) {
            throw new IllegalArgumentException("解锁科技ID存在无效项");
        }
    }

    /** 解锁需求必须是「类型 + 节点ID」成对出现，且节点真实存在、类型匹配 */
    private void validateUnlockRequirement(String unlockType, Long unlockNodeId, String label) {
        boolean hasType = StringUtils.hasText(unlockType);
        boolean hasNode = unlockNodeId != null;
        if (!hasType && !hasNode) return;
        if (!hasType || !hasNode) {
            throw new IllegalArgumentException(label + "的解锁需求须同时选择节点类型与节点");
        }
        if (!UnlockType.isValid(unlockType)) {
            throw new IllegalArgumentException(label + "的解锁需求类型无效：" + unlockType);
        }
        if (UnlockType.TECH.equals(unlockType)) {
            if (techNodeMapper.selectById(unlockNodeId) == null) {
                throw new IllegalArgumentException(label + "的解锁科技节点不存在，ID: " + unlockNodeId);
            }
            return;
        }
        if (UnlockType.CULTURE.equals(unlockType)) {
            if (cultureMapper.selectById(unlockNodeId) == null) {
                throw new IllegalArgumentException(label + "的解锁文化不存在，ID: " + unlockNodeId);
            }
            return;
        }
        PolityNode node = polityNodeMapper.selectById(unlockNodeId);
        if (node == null || !unlockType.equals(node.getType())) {
            throw new IllegalArgumentException(label + "的解锁政体节点不存在或类型不符，ID: " + unlockNodeId);
        }
    }

    private void validateStringArray(String json, String label) {
        if (!StringUtils.hasText(json)) return;
        try {
            List<String> values = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            if (values == null) return;
            for (String v : values) {
                if (v == null || !StringUtils.hasText(v)) {
                    throw new IllegalArgumentException(label + "列表不能包含空项");
                }
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException(label + "数据格式错误，须为 JSON 字符串数组");
        }
    }

    /** 类别多选字段为 JSON 字符串数组；兼容尚未迁移的历史单值文本 */
    private void validateCategoryArray(String json, String label) {
        if (!StringUtils.hasText(json)) return;
        if (json.trim().startsWith("[")) validateStringArray(json, label);
    }

    /** 类别映射须为 JSON 对象，每个键对应字符串数组（可为空数组） */
    private void validateEquipCategoryMap(String json) {
        if (!StringUtils.hasText(json)) return;
        Map<String, Object> map;
        try {
            map = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new IllegalArgumentException("类别映射数据格式错误，须为 JSON 对象");
        }
        if (map == null) return;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String typeName = entry.getKey();
            if (!StringUtils.hasText(typeName)) {
                throw new IllegalArgumentException("类别映射不能包含空的装备类型名");
            }
            Object value = entry.getValue();
            if (!(value instanceof List<?>)) {
                throw new IllegalArgumentException("装备类型「" + typeName + "」的类别须为 JSON 字符串数组");
            }
            for (Object item : (List<?>) value) {
                if (!(item instanceof String) || !StringUtils.hasText((String) item)) {
                    throw new IllegalArgumentException("装备类型「" + typeName + "」的类别列表不能包含空项");
                }
            }
        }
    }

    /** 映射中的武器/护甲类别同步回历史字段，兼容只读这两列的旧调用方 */
    private void syncLegacyCategoryFields(Drill drill) {
        if (!StringUtils.hasText(drill.getEquipCategoryMap())) return;
        try {
            Map<String, Object> map = objectMapper.readValue(
                    drill.getEquipCategoryMap(), new TypeReference<Map<String, Object>>() {});
            Object weapon = map == null ? null : map.get("武器");
            Object armor = map == null ? null : map.get("护甲");
            drill.setWeaponType(weapon == null ? "[]" : objectMapper.writeValueAsString(weapon));
            drill.setArmorType(armor == null ? "[]" : objectMapper.writeValueAsString(armor));
        } catch (Exception ignored) {
            // 格式已由 validateEquipCategoryMap 校验
        }
    }

    private void validateResources(String json) {
        if (!StringUtils.hasText(json)) return;
        try {
            List<Map<String, Object>> rows = objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
            if (rows == null) return;
            for (Map<String, Object> row : rows) {
                Object code = row.get("code");
                Object amount = row.get("amount");
                if (!(code instanceof String) || !StringUtils.hasText((String) code)) {
                    throw new IllegalArgumentException("消耗资源缺少有效的 code");
                }
                if (!(amount instanceof Number) || ((Number) amount).intValue() < 0) {
                    throw new IllegalArgumentException("消耗资源 amount 须为非负整数");
                }
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("消耗资源数据格式错误，须为 JSON 数组");
        }
    }

    private List<Long> parseLongArray(String json, String label) {
        try {
            List<Long> ids = objectMapper.readValue(json, new TypeReference<List<Long>>() {});
            return ids == null ? new ArrayList<>() : new ArrayList<>(ids);
        } catch (Exception e) {
            throw new IllegalArgumentException(label + "数据格式错误，须为 JSON 数组");
        }
    }

    private int nextDrillOrder() {
        List<Drill> all = drillMapper.selectList(null);
        return all.stream().map(Drill::getSortOrder).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(0) + 10;
    }

    private int nextBlueprintOrder() {
        List<Blueprint> all = blueprintMapper.selectList(null);
        return all.stream().map(Blueprint::getSortOrder).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(0) + 10;
    }

    private int nextUnitOrder() {
        List<Unit> all = unitMapper.selectList(null);
        return all.stream().map(Unit::getSortOrder).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(0) + 10;
    }
}
