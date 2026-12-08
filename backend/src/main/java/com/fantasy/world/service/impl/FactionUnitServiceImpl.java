package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.common.Era;
import com.fantasy.world.common.UnlockType;
import com.fantasy.world.common.UnitRank;
import com.fantasy.world.dto.EquipmentCraftRequest;
import com.fantasy.world.dto.FactionResourceUpdate;
import com.fantasy.world.dto.UnitCraftRequest;
import com.fantasy.world.dto.UnitDeriveRequest;
import com.fantasy.world.dto.UnitImportRequest;
import com.fantasy.world.entity.Blueprint;
import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.CultureReference;
import com.fantasy.world.entity.Drill;
import com.fantasy.world.entity.EquipmentEnhancement;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.FactionEquipment;
import com.fantasy.world.entity.FactionRace;
import com.fantasy.world.entity.FactionResource;
import com.fantasy.world.entity.FactionTech;
import com.fantasy.world.entity.FactionUnit;
import com.fantasy.world.entity.PolityNode;
import com.fantasy.world.entity.Race;
import com.fantasy.world.entity.TechNode;
import com.fantasy.world.entity.Unit;
import com.fantasy.world.mapper.BlueprintMapper;
import com.fantasy.world.mapper.CultureMapper;
import com.fantasy.world.mapper.CultureReferenceMapper;
import com.fantasy.world.mapper.DrillMapper;
import com.fantasy.world.mapper.FactionEquipmentMapper;
import com.fantasy.world.mapper.FactionRaceMapper;
import com.fantasy.world.mapper.FactionResourceMapper;
import com.fantasy.world.mapper.FactionTechMapper;
import com.fantasy.world.mapper.FactionUnitMapper;
import com.fantasy.world.mapper.PolityNodeMapper;
import com.fantasy.world.mapper.RaceMapper;
import com.fantasy.world.mapper.TechNodeMapper;
import com.fantasy.world.mapper.UnitMapper;
import com.fantasy.world.service.EquipmentEnhancementService;
import com.fantasy.world.service.FactionService;
import com.fantasy.world.service.FactionUnitService;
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

/**
 * 阵营单位业务实现：
 * - 资源库存整体重写，制造按图纸 resources 扣除且不得使库存为负；
 * - 操典派生校验单节点解锁需求（科技 / 政体节点 / 文化）、种族归属与装备归属，时代取操典时代；
 * - 图纸制造校验单节点解锁需求、时代与资源充足，产出记入装备库/单位库；文化解锁要求阵营官方或认可该文化。
 */
@Service
@RequiredArgsConstructor
public class FactionUnitServiceImpl implements FactionUnitService {

    private final FactionService factionService;
    private final FactionResourceMapper resourceMapper;
    private final FactionEquipmentMapper equipmentMapper;
    private final FactionUnitMapper unitMapper;
    private final FactionRaceMapper factionRaceMapper;
    private final FactionTechMapper factionTechMapper;
    private final RaceMapper raceMapper;
    private final TechNodeMapper techNodeMapper;
    private final PolityNodeMapper polityNodeMapper;
    private final CultureMapper cultureMapper;
    private final CultureReferenceMapper cultureReferenceMapper;
    private final DrillMapper drillMapper;
    private final BlueprintMapper blueprintMapper;
    private final UnitMapper globalUnitMapper;
    private final UnitTagService unitTagService;
    private final UnitSkillService unitSkillService;
    private final EquipmentEnhancementService equipmentEnhancementService;
    private final ObjectMapper objectMapper;

    // ==================== 资源库存 ====================

    @Override
    public List<FactionResource> listResources(Long factionId) {
        requireFaction(factionId);
        return resourceMapper.selectList(Wrappers.lambdaQuery(FactionResource.class)
                .eq(FactionResource::getFactionId, factionId)
                .orderByAsc(FactionResource::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<FactionResource> saveResources(Long factionId, FactionResourceUpdate update) {
        requireFaction(factionId);
        resourceMapper.deleteByFactionId(factionId);
        List<FactionResource> saved = new ArrayList<>();
        if (update != null && update.getResources() != null) {
            Set<String> seen = new LinkedHashSet<>();
            for (FactionResourceUpdate.Item item : update.getResources()) {
                if (item == null || !StringUtils.hasText(item.getResourceCode())) {
                    throw new IllegalArgumentException("资源代码不能为空");
                }
                String code = item.getResourceCode().trim();
                if (!seen.add(code)) throw new IllegalArgumentException("资源代码重复：" + code);
                int amount = item.getAmount() == null ? 0 : item.getAmount();
                if (amount < 0) throw new IllegalArgumentException("资源数量不能为负：" + code);
                FactionResource row = new FactionResource();
                row.setFactionId(factionId);
                row.setResourceCode(code);
                row.setResourceName(StringUtils.hasText(item.getResourceName()) ? item.getResourceName().trim() : code);
                row.setAmount(amount);
                resourceMapper.insert(row);
                saved.add(row);
            }
        }
        return saved;
    }

    // ==================== 图纸 ====================

    @Override
    public List<Long> listAvailableBlueprintIds(Long factionId, String type) {
        Faction faction = requireFaction(factionId);
        List<Blueprint> rows = blueprintMapper.selectList(Wrappers.lambdaQuery(Blueprint.class)
                .eq(StringUtils.hasText(type), Blueprint::getType, type)
                .orderByAsc(Blueprint::getId));
        List<Long> ids = new ArrayList<>();
        for (Blueprint blueprint : rows) {
            if (isContentUnlocked(faction, blueprint.getEra(),
                    blueprint.getUnlockType(), blueprint.getUnlockNodeId())) {
                ids.add(blueprint.getId());
            }
        }
        return ids;
    }

    @Override
    public List<Long> listAvailableEnhancementIds(Long factionId, String category) {
        Faction faction = requireFaction(factionId);
        List<Long> ids = new ArrayList<>();
        for (EquipmentEnhancement enhancement : equipmentEnhancementService.list()) {
            if (StringUtils.hasText(category) && !equipmentEnhancementService.isApplicable(enhancement, category)) continue;
            if (isContentUnlocked(faction, null, enhancement.getUnlockType(), enhancement.getUnlockNodeId())) {
                ids.add(enhancement.getId());
            }
        }
        return ids;
    }

    // ==================== 装备库 ====================

    @Override
    public List<FactionEquipment> listEquipments(Long factionId) {
        requireFaction(factionId);
        return equipmentMapper.selectList(Wrappers.lambdaQuery(FactionEquipment.class)
                .eq(FactionEquipment::getFactionId, factionId)
                .orderByAsc(FactionEquipment::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionEquipment updateEquipment(Long factionId, Long equipmentId, FactionEquipment equipment) {
        Faction faction = requireFaction(factionId);
        FactionEquipment existing = requireEquipment(factionId, equipmentId);
        validateEquipment(equipment);
        Long primaryId = equipment.getPrimaryEnhancementId();
        String secondaryJson = equipment.getSecondaryEnhancementIds();
        // 旧客户端未提交强化字段时保留原值，避免误清空
        if (primaryId == null && secondaryJson == null) {
            primaryId = existing.getPrimaryEnhancementId();
            secondaryJson = existing.getSecondaryEnhancementIds();
        }
        equipmentEnhancementService.validateSelection(primaryId, secondaryJson, equipment.getCategory(),
                enhancement -> isContentUnlocked(faction, null,
                        enhancement.getUnlockType(), enhancement.getUnlockNodeId()));
        String secondary = StringUtils.hasText(secondaryJson) ? secondaryJson : "[]";
        equipment.setId(equipmentId);
        equipment.setFactionId(factionId);
        // 装备只能由图纸制造生成，编辑不改变来源与图纸引用
        equipment.setSource(existing.getSource());
        equipment.setBlueprintId(existing.getBlueprintId());
        equipment.setPrimaryEnhancementId(primaryId);
        equipment.setSecondaryEnhancementIds(secondary);
        equipmentMapper.updateById(equipment);
        // updateById 会忽略 null，显式写回以支持清空主要强化
        equipmentMapper.update(null, Wrappers.lambdaUpdate(FactionEquipment.class)
                .eq(FactionEquipment::getId, equipmentId)
                .set(FactionEquipment::getPrimaryEnhancementId, primaryId)
                .set(FactionEquipment::getSecondaryEnhancementIds, secondary));
        return equipmentMapper.selectById(equipmentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteEquipment(Long factionId, Long equipmentId) {
        requireEquipment(factionId, equipmentId);
        equipmentMapper.deleteById(equipmentId);
        // 从单位配备列表中摘除
        List<FactionUnit> units = unitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class)
                .eq(FactionUnit::getFactionId, factionId));
        for (FactionUnit unit : units) {
            List<Long> ids = parseLongArray(unit.getEquipmentIds());
            if (ids.remove(equipmentId)) {
                unit.setEquipmentIds(toJson(ids));
                unitMapper.updateById(unit);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionEquipment craftEquipment(Long factionId, EquipmentCraftRequest request) {
        Faction faction = requireFaction(factionId);
        if (request == null || request.getBlueprintId() == null) {
            throw new IllegalArgumentException("请选择装备制造图纸");
        }
        Blueprint blueprint = blueprintMapper.selectById(request.getBlueprintId());
        if (blueprint == null || !Blueprint.TYPE_EQUIPMENT.equals(blueprint.getType())) {
            throw new IllegalArgumentException("装备图纸不存在，ID: " + request.getBlueprintId());
        }
        validateContentUnlock(faction, blueprint.getEra(), blueprint.getUnlockType(), blueprint.getUnlockNodeId(), "装备图纸");

        List<Map<String, Object>> costs = parseResources(blueprint.getResources());
        consumeResources(factionId, costs);

        FactionEquipment equipment = new FactionEquipment();
        equipment.setFactionId(factionId);
        equipment.setName(StringUtils.hasText(request.getName()) ? request.getName().trim() : defaultString(blueprint.getOutputName(), blueprint.getName()));
        equipment.setCategory(blueprint.getOutputCategory());
        equipment.setSlot(null);
        String material = StringUtils.hasText(request.getMaterial()) ? request.getMaterial().trim() : inferPrimaryMaterial(costs);
        equipment.setMaterial(material);
        equipment.setQuality(StringUtils.hasText(request.getQuality()) ? request.getQuality().trim() : "普通");
        equipment.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription() : blueprint.getDescription());
        equipment.setSource(FactionEquipment.SOURCE_BLUEPRINT);
        equipment.setBlueprintId(blueprint.getId());
        // 新制造的装备不带强化，由阵营在装备库中自行选择
        equipment.setPrimaryEnhancementId(null);
        equipment.setSecondaryEnhancementIds("[]");
        equipmentMapper.insert(equipment);
        return equipmentMapper.selectById(equipment.getId());
    }

    // ==================== 单位库 ====================

    @Override
    public List<FactionUnit> listUnits(Long factionId) {
        requireFaction(factionId);
        List<FactionUnit> rows = unitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class)
                .eq(FactionUnit::getFactionId, factionId)
                // 按位阶由低到高排序：核心 → 精英 → 冠军 → 传奇 → 神话；同位阶保持原顺序
                .last("ORDER BY FIELD(unit_rank, 'CORE','ELITE','CHAMPION','LEGENDARY','MYTHIC') ASC, id ASC"));
        for (FactionUnit unit : rows) unit.setInheritedTagIds(inheritedTagIds(unit));
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionUnit createUnit(Long factionId, FactionUnit unit) {
        requireFaction(factionId);
        validateUnit(unit);
        Long raceId = unit.getRaceId();
        if (raceId != null) requireFactionRace(factionId, raceId);
        List<Long> equipIds = normalizeIds(parseLongArray(unit.getEquipmentIds()));
        requireFactionEquipments(factionId, equipIds);
        unit.setId(null);
        unit.setFactionId(factionId);
        unit.setEquipmentIds(toJson(equipIds));
        unit.setTagIds(toJson(normalizeIds(parseLongArray(unit.getTagIds()))));
        unitMapper.insert(unit);
        return withInherited(unitMapper.selectById(unit.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionUnit updateUnit(Long factionId, Long unitId, FactionUnit unit) {
        FactionUnit existing = requireUnit(factionId, unitId);
        // 旧客户端未提交位阶时保留原值，避免误降级为核心
        if (unit.getUnitRank() == null) unit.setUnitRank(existing.getUnitRank());
        validateUnit(unit);
        if (unit.getRaceId() != null) requireFactionRace(factionId, unit.getRaceId());
        List<Long> equipIds = normalizeIds(parseLongArray(unit.getEquipmentIds()));
        List<FactionEquipment> equipped = requireFactionEquipments(factionId, equipIds);
        if (FactionUnit.TYPE_DRILL.equals(existing.getType()) && existing.getDrillId() != null) {
            Drill drill = drillMapper.selectById(existing.getDrillId());
            if (drill != null) validateDrillEquipments(drill, equipped);
        }
        if (FactionUnit.TYPE_CRAFTED.equals(existing.getType()) && existing.getBlueprintId() != null) {
            Blueprint blueprint = blueprintMapper.selectById(existing.getBlueprintId());
            if (blueprint != null) validateBlueprintEquipments(blueprint, equipped);
        }
        unit.setId(unitId);
        unit.setFactionId(factionId);
        unit.setEquipmentIds(toJson(equipIds));
        unit.setTagIds(toJson(normalizeIds(parseLongArray(unit.getTagIds()))));
        // 派生/制造来源不因手动编辑而改变；继承标签由来源动态合并，不写入自有标签
        unit.setDrillId(existing.getDrillId());
        unit.setBlueprintId(existing.getBlueprintId());
        unitMapper.updateById(unit);
        // MyBatis-Plus 更新会跳过 null，制造单位需显式清空历史 race_id
        if (FactionUnit.TYPE_CRAFTED.equals(existing.getType())) {
            unitMapper.update(null, Wrappers.lambdaUpdate(FactionUnit.class)
                    .set(FactionUnit::getRaceId, null)
                    .eq(FactionUnit::getId, unitId));
        }
        return withInherited(unitMapper.selectById(unitId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUnit(Long factionId, Long unitId) {
        requireUnit(factionId, unitId);
        unitMapper.deleteById(unitId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionUnit deriveUnit(Long factionId, UnitDeriveRequest request) {
        Faction faction = requireFaction(factionId);
        if (request == null || request.getDrillId() == null) {
            throw new IllegalArgumentException("请选择训练操典");
        }
        Drill drill = drillMapper.selectById(request.getDrillId());
        if (drill == null) throw new IllegalArgumentException("训练操典不存在，ID: " + request.getDrillId());
        validateContentUnlock(faction, drill.getEra(), drill.getUnlockType(), drill.getUnlockNodeId(), "训练操典");

        if (request.getRaceId() == null) throw new IllegalArgumentException("请选择派生种族");
        Long raceId = request.getRaceId();
        requireFactionRace(factionId, raceId);
        Race race = raceMapper.selectById(raceId);
        if (race == null) throw new IllegalArgumentException("种族不存在，ID: " + raceId);

        List<Long> equipIds = normalizeIds(request.getEquipmentIds());
        List<FactionEquipment> equipped = requireFactionEquipments(factionId, equipIds);
        validateDrillEquipments(drill, equipped);

        FactionUnit unit = new FactionUnit();
        unit.setFactionId(factionId);
        unit.setType(FactionUnit.TYPE_DRILL);
        // 操典不携带位阶，派生单位默认核心，创建后可在阵营单位库调整
        unit.setUnitRank(UnitRank.normalize(request.getRank()));
        unit.setRaceId(raceId);
        unit.setDrillId(drill.getId());
        unit.setEra(drill.getEra());
        unit.setName(StringUtils.hasText(request.getName())
                ? request.getName().trim()
                : race.getName() + defaultString(drill.getName(), "操典单位"));
        unit.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription() : drill.getDescription());
        unit.setSkills(drill.getSkills());
        unit.setSkillIds(drill.getSkillIds());
        unit.setEquipmentIds(toJson(equipIds));
        unit.setTagIds("[]");
        unit.setAbilities("[]");
        unit.setAbilitySkillIds("[]");
        unit.setModel(null);
        unit.setEnergy(null);
        unit.setMaterial(null);
        unitMapper.insert(unit);
        return withInherited(unitMapper.selectById(unit.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionUnit craftUnit(Long factionId, UnitCraftRequest request) {
        Faction faction = requireFaction(factionId);
        if (request == null || request.getBlueprintId() == null) {
            throw new IllegalArgumentException("请选择单位制造图纸");
        }
        Blueprint blueprint = blueprintMapper.selectById(request.getBlueprintId());
        if (blueprint == null || !Blueprint.TYPE_UNIT.equals(blueprint.getType())) {
            throw new IllegalArgumentException("单位图纸不存在，ID: " + request.getBlueprintId());
        }
        validateContentUnlock(faction, blueprint.getEra(), blueprint.getUnlockType(), blueprint.getUnlockNodeId(), "单位图纸");

        List<Map<String, Object>> costs = parseResources(blueprint.getResources());
        consumeResources(factionId, costs);

        List<Long> equipIds = normalizeIds(request.getEquipmentIds());
        List<FactionEquipment> equipped = requireFactionEquipments(factionId, equipIds);
        validateBlueprintEquipments(blueprint, equipped);

        String model = StringUtils.hasText(request.getModel()) ? request.getModel().trim() : blueprint.getOutputName();
        FactionUnit unit = new FactionUnit();
        unit.setFactionId(factionId);
        unit.setType(FactionUnit.TYPE_CRAFTED);
        // 图纸不携带位阶，制造单位默认核心，创建后可在阵营单位库调整
        unit.setUnitRank(UnitRank.normalize(request.getRank()));
        unit.setBlueprintId(blueprint.getId());
        // 图纸制造的单位不设所属种族
        unit.setRaceId(null);
        unit.setEra(blueprint.getEra());
        unit.setModel(model);
        unit.setName(StringUtils.hasText(request.getName())
                ? request.getName().trim()
                : (StringUtils.hasText(model) ? model : defaultString(blueprint.getOutputName(), blueprint.getName())));
        unit.setEnergy(blueprint.getEnergy());
        unit.setMaterial(StringUtils.hasText(blueprint.getMaterial()) ? blueprint.getMaterial() : inferPrimaryMaterial(costs));
        unit.setSkills(blueprint.getSkills());
        unit.setSkillIds(blueprint.getSkillIds());
        unit.setEquipmentIds(toJson(equipIds));
        unit.setTagIds("[]");
        unit.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription() : blueprint.getDescription());
        unit.setAbilities("[]");
        unit.setAbilitySkillIds("[]");
        unit.setDrillId(null);
        unitMapper.insert(unit);
        return withInherited(unitMapper.selectById(unit.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionUnit importUnit(Long factionId, Long unitId) {
        Faction faction = requireFaction(factionId);
        if (unitId == null) throw new IllegalArgumentException("请选择要导入的单位");
        Unit template = globalUnitMapper.selectById(unitId);
        if (template == null) throw new IllegalArgumentException("单位不存在，ID: " + unitId);

        // 时代 + 科技需求
        validateUnlock(factionId, faction, template.getEra(), template.getReqTechIds(), "单位");

        // 种族需求：满足其一即可；选取阵营拥有的第一个种族作为单位归属
        Long raceId = null;
        List<Long> reqRaces = parseLongArray(template.getReqRaceIds());
        if (!reqRaces.isEmpty()) {
            List<FactionRace> owned = factionRaceMapper.selectList(Wrappers.lambdaQuery(FactionRace.class)
                    .eq(FactionRace::getFactionId, factionId));
            Set<Long> ownedIds = new LinkedHashSet<>();
            for (FactionRace link : owned) ownedIds.add(link.getRaceId());
            for (Long candidate : reqRaces) {
                if (ownedIds.contains(candidate)) { raceId = candidate; break; }
            }
            if (raceId == null) {
                List<Race> races = raceMapper.selectBatchIds(reqRaces);
                List<String> names = new ArrayList<>();
                if (races != null) for (Race race : races) names.add(race.getName());
                throw new IllegalArgumentException("阵营未拥有单位要求的种族：" + String.join("、", names));
            }
        }

        // 防止同一单位重复导入
        FactionUnit duplicate = unitMapper.selectOne(Wrappers.lambdaQuery(FactionUnit.class)
                .eq(FactionUnit::getFactionId, factionId)
                .eq(FactionUnit::getSourceUnitId, unitId));
        if (duplicate != null) throw new IllegalArgumentException("该单位已在阵营单位库中，请勿重复导入");

        FactionUnit unit = new FactionUnit();
        unit.setFactionId(factionId);
        unit.setSourceUnitId(template.getId());
        unit.setName(template.getName());
        unit.setType(StringUtils.hasText(template.getType()) ? template.getType() : FactionUnit.TYPE_NATIVE);
        // 位阶随全局单位模板导入，之后可在阵营单位库单独调整
        unit.setUnitRank(UnitRank.normalize(template.getUnitRank()));
        unit.setDescription(template.getDescription());
        unit.setEra(StringUtils.hasText(template.getEra()) ? template.getEra() : Era.TRIBE);
        // 制造单位不设所属种族；全局模板的所需种族仅作为加入需求校验
        unit.setRaceId(FactionUnit.TYPE_CRAFTED.equals(unit.getType()) ? null : raceId);
        unit.setSkills(template.getSkills());
        unit.setSkillIds(template.getSkillIds());
        unit.setAbilities(template.getAbilities());
        unit.setAbilitySkillIds(template.getAbilitySkillIds());
        unit.setModel(template.getModel());
        unit.setEnergy(template.getEnergy());
        unit.setMaterial(template.getMaterial());
        unit.setEquipmentIds("[]");
        unit.setTagIds(StringUtils.hasText(template.getTagIds()) ? template.getTagIds() : "[]");
        // 全局单位的来源关联随导入带入阵营单位库，操典/图纸的固定标签由此自动继承
        unit.setDrillId(template.getDrillId());
        unit.setBlueprintId(template.getBlueprintId());
        unitMapper.insert(unit);
        return withInherited(unitMapper.selectById(unit.getId()));
    }

    // ==================== 校验与工具 ====================

    private Faction requireFaction(Long factionId) {
        if (factionId == null) throw new IllegalArgumentException("阵营ID不能为空");
        // 必须用 FactionService.getById：它会回填政体/科技/价值观贡献，getEra() 才能推导出正确时代。
        // 直接 selectById 只会拿到原始列，计算字段为空导致时代恒为部落。
        Faction faction = factionService.getById(factionId);
        if (faction == null) throw new IllegalArgumentException("阵营不存在，ID: " + factionId);
        return faction;
    }

    private FactionUnit requireUnit(Long factionId, Long unitId) {
        FactionUnit unit = unitMapper.selectById(unitId);
        if (unit == null || !Objects.equals(unit.getFactionId(), factionId)) {
            throw new IllegalArgumentException("单位不存在，ID: " + unitId);
        }
        return unit;
    }

    private FactionEquipment requireEquipment(Long factionId, Long equipmentId) {
        FactionEquipment equipment = equipmentMapper.selectById(equipmentId);
        if (equipment == null || !Objects.equals(equipment.getFactionId(), factionId)) {
            throw new IllegalArgumentException("装备不存在，ID: " + equipmentId);
        }
        return equipment;
    }

    private void validateEquipment(FactionEquipment equipment) {
        if (equipment == null || !StringUtils.hasText(equipment.getName())) {
            throw new IllegalArgumentException("装备名称不能为空");
        }
        equipment.setName(equipment.getName().trim());
    }

    private void validateUnit(FactionUnit unit) {
        if (unit == null || !StringUtils.hasText(unit.getName())) {
            throw new IllegalArgumentException("单位名称不能为空");
        }
        unit.setName(unit.getName().trim());
        String type = unit.getType();
        if (!FactionUnit.TYPE_DRILL.equals(type) && !FactionUnit.TYPE_CRAFTED.equals(type)
                && !FactionUnit.TYPE_NATIVE.equals(type)) {
            throw new IllegalArgumentException("单位类型须为 DRILL / CRAFTED / NATIVE");
        }
        // 图纸制造单位不设所属种族，避免旧客户端提交 race_id
        if (FactionUnit.TYPE_CRAFTED.equals(type)) unit.setRaceId(null);
        if (!StringUtils.hasText(unit.getEra())) unit.setEra(Era.TRIBE);
        if (!Era.isValid(unit.getEra())) throw new IllegalArgumentException("无效的时代：" + unit.getEra());
        unit.setUnitRank(UnitRank.normalize(unit.getUnitRank()));
        unitSkillService.validateSkillIds(unit.getSkillIds());
        String names = unitSkillService.resolveNamesJson(unit.getSkillIds());
        if (names != null) unit.setSkills(names);
        unitSkillService.validateSkillIds(unit.getAbilitySkillIds());
        String abilityNames = unitSkillService.resolveNamesJson(unit.getAbilitySkillIds());
        if (abilityNames != null) unit.setAbilities(abilityNames);
        unitTagService.validateTagIds(unit.getTagIds());
    }

    /** 操典单位 / 制造单位在查询时动态获得来源的固定标签，不写入自有 tag_ids */
    private FactionUnit withInherited(FactionUnit unit) {
        if (unit != null) unit.setInheritedTagIds(inheritedTagIds(unit));
        return unit;
    }

    private List<Long> inheritedTagIds(FactionUnit unit) {
        String json = null;
        if (unit.getDrillId() != null) {
            Drill drill = drillMapper.selectById(unit.getDrillId());
            if (drill != null) json = drill.getTagIds();
        } else if (unit.getBlueprintId() != null) {
            Blueprint blueprint = blueprintMapper.selectById(unit.getBlueprintId());
            if (blueprint != null) json = blueprint.getTagIds();
        }
        return normalizeIds(parseLongArray(json));
    }

    /** 时代 + 科技需求校验：用于全局单位模板的加入需求 */
    private void validateUnlock(Long factionId, Faction faction, String era, String reqTechIds, String label) {
        validateEra(faction, era, label);
        List<Long> required = parseLongArray(reqTechIds);
        if (required.isEmpty()) return;
        List<FactionTech> researched = factionTechMapper.selectList(Wrappers.lambdaQuery(FactionTech.class)
                .eq(FactionTech::getFactionId, factionId));
        Set<Long> owned = new LinkedHashSet<>();
        for (FactionTech link : researched) owned.add(link.getTechId());
        List<Long> missing = new ArrayList<>();
        for (Long id : required) if (!owned.contains(id)) missing.add(id);
        if (!missing.isEmpty()) {
            List<TechNode> nodes = techNodeMapper.selectBatchIds(missing);
            List<String> names = new ArrayList<>();
            for (TechNode node : nodes) names.add(node.getName());
            throw new IllegalArgumentException(label + "尚未解锁，需先研发科技：" + String.join("、", names));
        }
    }

    /** 时代校验：阵营时代须不低于内容时代 */
    private void validateEra(Faction faction, String era, String label) {
        int factionEraIndex = Era.indexOf(faction.getEra());
        int requiredEraIndex = Era.indexOf(StringUtils.hasText(era) ? era : Era.TRIBE);
        if (factionEraIndex < requiredEraIndex) {
            throw new IllegalArgumentException("阵营当前时代（" + Era.nameOf(faction.getEra())
                    + "）尚未达到" + label + "要求的" + Era.nameOf(era) + "时代");
        }
    }

    /** 与制造校验一致的无异常判定：时代达标且单节点解锁需求已满足 */
    private boolean isContentUnlocked(Faction faction, String era, String unlockType, Long unlockNodeId) {
        int factionEraIndex = Era.indexOf(faction.getEra());
        int requiredEraIndex = Era.indexOf(StringUtils.hasText(era) ? era : Era.TRIBE);
        if (factionEraIndex < requiredEraIndex) return false;
        if (!StringUtils.hasText(unlockType) || unlockNodeId == null) return true;

        if (UnlockType.TECH.equals(unlockType)) {
            return factionTechMapper.selectOne(Wrappers.lambdaQuery(FactionTech.class)
                    .eq(FactionTech::getFactionId, faction.getId())
                    .eq(FactionTech::getTechId, unlockNodeId)) != null;
        }
        if (UnlockType.CULTURE.equals(unlockType)) {
            return isCultureUnlocked(faction, unlockNodeId);
        }
        if (UnlockType.isPolity(unlockType)) {
            PolityNode node = polityNodeMapper.selectById(unlockNodeId);
            return node != null && unlockType.equals(node.getType())
                    && isPolityAdopted(faction, unlockType, unlockNodeId, node.getName());
        }
        return false;
    }

    /** 训练操典 / 制造图纸的单节点解锁需求校验：科技已研发、政体已采用或文化为官方/认可 */
    private void validateContentUnlock(Faction faction, String era, String unlockType, Long unlockNodeId, String label) {
        validateEra(faction, era, label);
        if (!StringUtils.hasText(unlockType) || unlockNodeId == null) return;

        if (UnlockType.TECH.equals(unlockType)) {
            FactionTech link = factionTechMapper.selectOne(Wrappers.lambdaQuery(FactionTech.class)
                    .eq(FactionTech::getFactionId, faction.getId())
                    .eq(FactionTech::getTechId, unlockNodeId));
            if (link == null) {
                TechNode tech = techNodeMapper.selectById(unlockNodeId);
                throw new IllegalArgumentException(label + "尚未解锁，需先研发科技："
                        + (tech == null ? "#" + unlockNodeId : tech.getName()));
            }
            return;
        }

        if (UnlockType.CULTURE.equals(unlockType)) {
            Culture culture = cultureMapper.selectById(unlockNodeId);
            if (culture == null) {
                throw new IllegalArgumentException(label + "的解锁文化不存在，ID: " + unlockNodeId);
            }
            if (!isCultureUnlocked(faction, unlockNodeId)) {
                throw new IllegalArgumentException(label + "尚未解锁，需阵营将该文化设为官方文化或认可："
                        + culture.getName());
            }
            return;
        }

        if (UnlockType.isPolity(unlockType)) {
            PolityNode node = polityNodeMapper.selectById(unlockNodeId);
            if (node == null || !unlockType.equals(node.getType())) {
                throw new IllegalArgumentException(label + "的解锁政体节点不存在或类型不符，ID: " + unlockNodeId);
            }
            if (!isPolityAdopted(faction, unlockType, unlockNodeId, node.getName())) {
                throw new IllegalArgumentException(label + "尚未解锁，需先采用"
                        + UnlockType.labelOf(unlockType) + "：" + node.getName());
            }
            return;
        }
        throw new IllegalArgumentException(label + "的解锁需求类型无效：" + unlockType);
    }

    /** 文化解锁判定：阵营引用该文化，且态度为官方文化或认可 */
    private boolean isCultureUnlocked(Faction faction, Long cultureId) {
        if (faction == null || faction.getId() == null || cultureId == null) return false;
        CultureReference ref = cultureReferenceMapper.selectOne(Wrappers.lambdaQuery(CultureReference.class)
                .eq(CultureReference::getFactionId, faction.getId())
                .eq(CultureReference::getCultureId, cultureId));
        if (ref == null) return false;
        String attitude = ref.getAttitude();
        return "OFFICIAL".equals(attitude) || "RECOGNIZED".equals(attitude);
    }

    /** 政体节点采用判定：优先按节点 ID，兼容仅保存文本名称的历史阵营数据 */
    private boolean isPolityAdopted(Faction faction, String unlockType, Long nodeId, String nodeName) {
        Long adoptedId;
        String adoptedName;
        if (UnlockType.ORGANIZATION_FORM.equals(unlockType)) {
            adoptedId = faction.getOrganizationFormId();
            adoptedName = faction.getOrganizationForm();
        } else if (UnlockType.POWER_SYSTEM.equals(unlockType)) {
            adoptedId = faction.getPowerSystemId();
            adoptedName = faction.getPowerSystem();
        } else {
            adoptedId = faction.getCouncilSystemId();
            adoptedName = faction.getCouncilSystem();
        }
        if (adoptedId != null) return adoptedId.equals(nodeId);
        return StringUtils.hasText(adoptedName) && adoptedName.equals(nodeName);
    }

    private void requireFactionRace(Long factionId, Long raceId) {
        FactionRace link = factionRaceMapper.selectOne(Wrappers.lambdaQuery(FactionRace.class)
                .eq(FactionRace::getFactionId, factionId).eq(FactionRace::getRaceId, raceId));
        if (link == null) throw new IllegalArgumentException("该种族不在阵营种族构成中，ID: " + raceId);
    }

    private List<FactionEquipment> requireFactionEquipments(Long factionId, List<Long> equipmentIds) {
        if (equipmentIds.isEmpty()) return new ArrayList<>();
        List<FactionEquipment> found = equipmentMapper.selectList(Wrappers.lambdaQuery(FactionEquipment.class)
                .eq(FactionEquipment::getFactionId, factionId).in(FactionEquipment::getId, equipmentIds));
        if (found.size() != equipmentIds.size()) {
            throw new IllegalArgumentException("配备的装备存在不属于该阵营的项目");
        }
        return found;
    }

    /** 按可配置装备类型汇总「类型 -> 类别」映射；legacy 用于兼容操典历史武器/护甲字段 */
    private Set<String> allowedCategories(String equipSlots, String equipCategoryMap, Map<String, Object> legacy) {
        Map<String, Object> categoryMap = new LinkedHashMap<>();
        if (StringUtils.hasText(equipCategoryMap)) {
            try {
                Map<String, Object> parsed = objectMapper.readValue(
                        equipCategoryMap, new TypeReference<Map<String, Object>>() {});
                if (parsed != null) categoryMap.putAll(parsed);
            } catch (Exception ignored) {
                // 保存时已校验格式，此处按空映射处理
            }
        }
        if (legacy != null) {
            legacy.forEach((key, value) -> { if (!categoryMap.containsKey(key)) categoryMap.put(key, value); });
        }
        Set<String> slots = new LinkedHashSet<>(parseStringList(equipSlots));
        Set<String> allowed = new LinkedHashSet<>();
        for (Map.Entry<String, Object> entry : categoryMap.entrySet()) {
            if (!slots.isEmpty() && !slots.contains(entry.getKey())) continue;
            Object value = entry.getValue();
            if (value instanceof List<?>) {
                for (Object item : (List<?>) value) {
                    if (item != null && StringUtils.hasText(String.valueOf(item))) {
                        allowed.add(String.valueOf(item).trim());
                    }
                }
            } else if (value instanceof String && StringUtils.hasText((String) value)) {
                String raw = ((String) value).trim();
                if (raw.startsWith("[")) allowed.addAll(parseStringList(raw));
                else allowed.add(raw);
            }
        }
        return allowed;
    }

    /** 操典可用装备类别：按可配置装备类型汇总，兼容历史武器/护甲字段 */
    private Set<String> allowedDrillCategories(Drill drill) {
        Map<String, Object> legacy = new LinkedHashMap<>();
        if (StringUtils.hasText(drill.getWeaponType())) legacy.put("武器", drill.getWeaponType());
        if (StringUtils.hasText(drill.getArmorType())) legacy.put("护甲", drill.getArmorType());
        return allowedCategories(drill.getEquipSlots(), drill.getEquipCategoryMap(), legacy);
    }

    /** 单位图纸可用装备类别：按图纸的可配置装备类型汇总 */
    private Set<String> allowedBlueprintCategories(Blueprint blueprint) {
        return allowedCategories(blueprint.getEquipSlots(), blueprint.getEquipCategoryMap(), null);
    }

    /** 校验配备装备是否落在给定来源的可用类别内 */
    private void validateSourceEquipments(String sourceLabel, Set<String> allowed, List<FactionEquipment> equipped) {
        if (equipped.isEmpty()) return;
        if (allowed.isEmpty()) {
            throw new IllegalArgumentException(sourceLabel + "未配置可用装备类别，不能配备装备");
        }
        for (FactionEquipment equipment : equipped) {
            String category = equipment.getCategory() == null ? "" : equipment.getCategory().trim();
            if (!allowed.contains(category)) {
                throw new IllegalArgumentException("装备「" + equipment.getName() + "」的类别「"
                        + (StringUtils.hasText(category) ? category : "未分类") + "」不在" + sourceLabel + "的可用装备类别中");
            }
        }
    }

    /** 操典单位配备装备须属于操典已配置的可用类别 */
    private void validateDrillEquipments(Drill drill, List<FactionEquipment> equipped) {
        validateSourceEquipments("操典「" + defaultString(drill.getName(), "未命名操典") + "」",
                allowedDrillCategories(drill), equipped);
    }

    /** 制造单位配备装备须属于单位图纸已配置的可用类别 */
    private void validateBlueprintEquipments(Blueprint blueprint, List<FactionEquipment> equipped) {
        validateSourceEquipments("图纸「" + defaultString(blueprint.getName(), "未命名图纸") + "」",
                allowedBlueprintCategories(blueprint), equipped);
    }

    /** 解析字符串数组（JSON 数组或历史单值） */
    private List<String> parseStringList(String json) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            List<String> values = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            if (values == null) return new ArrayList<>();
            List<String> result = new ArrayList<>();
            for (String value : values) if (StringUtils.hasText(value)) result.add(value.trim());
            return result;
        } catch (Exception e) {
            return List.of(json.trim());
        }
    }

    /** 按图纸资源清单扣除库存，库存不足整体回滚 */
    private void consumeResources(Long factionId, List<Map<String, Object>> costs) {
        if (costs.isEmpty()) return;
        Map<String, Integer> required = new LinkedHashMap<>();
        Map<String, String> names = new LinkedHashMap<>();
        for (Map<String, Object> row : costs) {
            String code = String.valueOf(row.get("code"));
            int amount = ((Number) row.get("amount")).intValue();
            required.merge(code, amount, Integer::sum);
            if (row.get("name") != null) names.put(code, String.valueOf(row.get("name")));
        }
        List<FactionResource> stock = resourceMapper.selectList(Wrappers.lambdaQuery(FactionResource.class)
                .eq(FactionResource::getFactionId, factionId));
        Map<String, FactionResource> byCode = new LinkedHashMap<>();
        for (FactionResource row : stock) byCode.put(row.getResourceCode(), row);
        for (Map.Entry<String, Integer> entry : required.entrySet()) {
            FactionResource row = byCode.get(entry.getKey());
            int available = row == null ? 0 : (row.getAmount() == null ? 0 : row.getAmount());
            if (available < entry.getValue()) {
                String label = names.getOrDefault(entry.getKey(), entry.getKey());
                throw new IllegalArgumentException("资源不足：" + label + "需要 " + entry.getValue()
                        + "，当前 " + available + "，请先补充阵营资源库存");
            }
        }
        for (Map.Entry<String, Integer> entry : required.entrySet()) {
            FactionResource row = byCode.get(entry.getKey());
            row.setAmount(row.getAmount() - entry.getValue());
            resourceMapper.updateById(row);
        }
    }

    private List<Map<String, Object>> parseResources(String json) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            List<Map<String, Object>> rows = objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
            return rows == null ? new ArrayList<>() : rows;
        } catch (Exception e) {
            throw new IllegalStateException("图纸消耗资源数据格式错误");
        }
    }

    private List<Long> parseLongArray(String json) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            List<Long> ids = objectMapper.readValue(json, new TypeReference<List<Long>>() {});
            return ids == null ? new ArrayList<>() : new ArrayList<>(ids);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String toJson(List<?> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (Exception e) {
            throw new IllegalStateException("序列化数据失败");
        }
    }

    private List<Long> normalizeIds(List<Long> ids) {
        if (ids == null) return new ArrayList<>();
        return new ArrayList<>(new LinkedHashSet<>(ids));
    }

    private String inferPrimaryMaterial(List<Map<String, Object>> costs) {
        if (costs.isEmpty()) return null;
        Object name = costs.get(0).get("name");
        return name == null ? null : String.valueOf(name);
    }

    private String defaultString(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }
}
