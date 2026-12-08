package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.BuildingConditionType;
import com.fantasy.world.common.Era;
import com.fantasy.world.dto.BuildingRequest;
import com.fantasy.world.dto.BuildingUnlockStatus;
import com.fantasy.world.entity.Building;
import com.fantasy.world.entity.BuildingCondition;
import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.CultureReference;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.FactionFaithReference;
import com.fantasy.world.entity.FactionTech;
import com.fantasy.world.entity.Faith;
import com.fantasy.world.entity.PolityNode;
import com.fantasy.world.entity.TechNode;
import com.fantasy.world.mapper.BuildingConditionMapper;
import com.fantasy.world.mapper.BuildingMapper;
import com.fantasy.world.mapper.CultureMapper;
import com.fantasy.world.mapper.CultureReferenceMapper;
import com.fantasy.world.mapper.FactionFaithMapper;
import com.fantasy.world.mapper.FactionTechMapper;
import com.fantasy.world.mapper.FaithMapper;
import com.fantasy.world.mapper.PolityNodeMapper;
import com.fantasy.world.mapper.TechNodeMapper;
import com.fantasy.world.service.BuildingService;
import com.fantasy.world.service.FactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 建筑模块业务实现。
 *
 * <p>建筑为全局内容库；解锁条件为多条「且」关系，实际是否解锁由阵营的时代、政体选择、
 * 已研发科技、文化态度与信仰态度共同决定。</p>
 */
@Service
@RequiredArgsConstructor
public class BuildingServiceImpl implements BuildingService {

    private final BuildingMapper buildingMapper;
    private final BuildingConditionMapper buildingConditionMapper;
    private final FactionService factionService;
    private final FactionTechMapper factionTechMapper;
    private final CultureReferenceMapper cultureReferenceMapper;
    private final FactionFaithMapper factionFaithMapper;
    private final TechNodeMapper techNodeMapper;
    private final PolityNodeMapper polityNodeMapper;
    private final CultureMapper cultureMapper;
    private final FaithMapper faithMapper;

    @Override
    public List<Building> listAll() {
        List<Building> buildings = buildingMapper.selectList(
                Wrappers.lambdaQuery(Building.class).orderByAsc(Building::getId));
        for (Building building : buildings) {
            attachConditions(building);
        }
        return buildings;
    }

    @Override
    public Building getById(Long id) {
        Building building = buildingMapper.selectById(id);
        if (building == null) {
            throw new IllegalArgumentException("建筑不存在，ID: " + id);
        }
        attachConditions(building);
        return building;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Building create(BuildingRequest request) {
        if (request == null) throw new IllegalArgumentException("请求体不能为空");
        validateBasic(request);
        if (StringUtils.hasText(request.getCode()) && existsCode(request.getCode(), null)) {
            throw new IllegalArgumentException("建筑标识已存在：" + request.getCode());
        }
        validateConditions(request.getConditions());

        Building building = new Building();
        applyBasic(building, request);
        LocalDateTime now = LocalDateTime.now();
        building.setCreatedAt(now);
        building.setUpdatedAt(now);
        buildingMapper.insert(building);
        replaceConditions(building.getId(), request.getConditions());
        return getById(building.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Building update(Long id, BuildingRequest request) {
        Building building = buildingMapper.selectById(id);
        if (building == null) {
            throw new IllegalArgumentException("建筑不存在，ID: " + id);
        }
        if (request == null) throw new IllegalArgumentException("请求体不能为空");
        if (StringUtils.hasText(request.getCode()) && existsCode(request.getCode(), id)) {
            throw new IllegalArgumentException("建筑标识已存在：" + request.getCode());
        }
        if (request.getConditions() != null) validateConditions(request.getConditions());

        applyBasic(building, request);
        building.setUpdatedAt(LocalDateTime.now());
        buildingMapper.updateById(building);
        if (request.getConditions() != null) {
            replaceConditions(id, request.getConditions());
        }
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (buildingMapper.selectById(id) == null) {
            throw new IllegalArgumentException("建筑不存在，ID: " + id);
        }
        buildingConditionMapper.delete(Wrappers.lambdaQuery(BuildingCondition.class)
                .eq(BuildingCondition::getBuildingId, id));
        buildingMapper.deleteById(id);
    }

    @Override
    public List<BuildingUnlockStatus> unlockStatus(Long factionId) {
        Faction faction = factionService.getById(factionId);
        if (faction == null) {
            throw new IllegalArgumentException("阵营不存在，ID: " + factionId);
        }
        List<BuildingUnlockStatus> result = new ArrayList<>();
        for (Building building : listAll()) {
            BuildingUnlockStatus status = new BuildingUnlockStatus();
            status.setBuildingId(building.getId());
            status.setBuildingName(building.getName());
            boolean unlocked = true;
            for (BuildingCondition condition : building.getConditions()) {
                BuildingUnlockStatus.ConditionStatus item = evaluate(faction, condition);
                status.getConditions().add(item);
                if (!item.isMet()) unlocked = false;
            }
            status.setUnlocked(unlocked);
            result.add(status);
        }
        return result;
    }

    // ==================== 条件求值 ====================

    private BuildingUnlockStatus.ConditionStatus evaluate(Faction faction, BuildingCondition condition) {
        BuildingUnlockStatus.ConditionStatus item = new BuildingUnlockStatus.ConditionStatus();
        item.setType(condition.getType());
        item.setLabel(BuildingConditionType.labelOf(condition.getType()));
        item.setName(condition.getNodeName());
        boolean met;
        if (BuildingConditionType.ERA.equals(condition.getType())) {
            met = Era.indexOf(faction.getEra()) >= Era.indexOf(condition.getEraCode());
        } else if (BuildingConditionType.TECH.equals(condition.getType())) {
            met = factionTechMapper.selectCount(Wrappers.lambdaQuery(FactionTech.class)
                    .eq(FactionTech::getFactionId, faction.getId())
                    .eq(FactionTech::getTechId, condition.getNodeId())) > 0;
        } else if (BuildingConditionType.CULTURE.equals(condition.getType())) {
            met = cultureReferenceMapper.selectCount(Wrappers.lambdaQuery(CultureReference.class)
                    .eq(CultureReference::getFactionId, faction.getId())
                    .eq(CultureReference::getCultureId, condition.getNodeId())
                    .in(CultureReference::getAttitude, "OFFICIAL", "RECOGNIZED")) > 0;
        } else if (BuildingConditionType.FAITH.equals(condition.getType())) {
            met = factionFaithMapper.selectCount(Wrappers.lambdaQuery(FactionFaithReference.class)
                    .eq(FactionFaithReference::getFactionId, faction.getId())
                    .eq(FactionFaithReference::getFaithId, condition.getNodeId())
                    .in(FactionFaithReference::getAttitude, "STATE", "RECOGNIZED")) > 0;
        } else if (BuildingConditionType.isPolity(condition.getType())) {
            met = isPolityAdopted(faction, condition);
        } else {
            met = false;
        }
        item.setMet(met);
        return item;
    }

    private boolean isPolityAdopted(Faction faction, BuildingCondition condition) {
        Long adoptedId;
        String adoptedName;
        if (BuildingConditionType.ORGANIZATION_FORM.equals(condition.getType())) {
            adoptedId = faction.getOrganizationFormId();
            adoptedName = faction.getOrganizationForm();
        } else if (BuildingConditionType.POWER_SYSTEM.equals(condition.getType())) {
            adoptedId = faction.getPowerSystemId();
            adoptedName = faction.getPowerSystem();
        } else {
            adoptedId = faction.getCouncilSystemId();
            adoptedName = faction.getCouncilSystem();
        }
        if (adoptedId != null) return adoptedId.equals(condition.getNodeId());
        return StringUtils.hasText(adoptedName) && adoptedName.equals(condition.getNodeName());
    }

    // ==================== 条件维护 ====================

    private void attachConditions(Building building) {
        List<BuildingCondition> conditions = buildingConditionMapper.selectList(
                Wrappers.lambdaQuery(BuildingCondition.class)
                        .eq(BuildingCondition::getBuildingId, building.getId())
                        .orderByAsc(BuildingCondition::getSortOrder)
                        .orderByAsc(BuildingCondition::getId));
        for (BuildingCondition condition : conditions) {
            condition.setNodeName(resolveConditionName(condition));
        }
        building.setConditions(conditions);
    }

    private String resolveConditionName(BuildingCondition condition) {
        String type = condition.getType();
        if (BuildingConditionType.ERA.equals(type)) {
            return Era.isValid(condition.getEraCode()) ? Era.nameOf(condition.getEraCode()) : condition.getEraCode();
        }
        Long id = condition.getNodeId();
        if (id == null) return null;
        if (BuildingConditionType.TECH.equals(type)) {
            TechNode node = techNodeMapper.selectById(id);
            return node == null ? null : node.getName();
        }
        if (BuildingConditionType.isPolity(type)) {
            PolityNode node = polityNodeMapper.selectById(id);
            return node == null ? null : node.getName();
        }
        if (BuildingConditionType.CULTURE.equals(type)) {
            Culture culture = cultureMapper.selectById(id);
            return culture == null ? null : culture.getName();
        }
        if (BuildingConditionType.FAITH.equals(type)) {
            Faith faith = faithMapper.selectById(id);
            return faith == null ? null : faith.getName();
        }
        return null;
    }

    private void replaceConditions(Long buildingId, List<BuildingCondition> conditions) {
        buildingConditionMapper.delete(Wrappers.lambdaQuery(BuildingCondition.class)
                .eq(BuildingCondition::getBuildingId, buildingId));
        List<BuildingCondition> rows = conditions == null ? Collections.emptyList() : conditions;
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < rows.size(); i++) {
            BuildingCondition source = rows.get(i);
            BuildingCondition row = new BuildingCondition();
            row.setBuildingId(buildingId);
            row.setType(source.getType());
            row.setEraCode(BuildingConditionType.usesEra(source.getType()) ? source.getEraCode() : null);
            row.setNodeId(BuildingConditionType.usesEra(source.getType()) ? null : source.getNodeId());
            row.setSortOrder(i);
            row.setCreatedAt(now);
            row.setUpdatedAt(now);
            buildingConditionMapper.insert(row);
        }
    }

    private void validateConditions(List<BuildingCondition> conditions) {
        if (conditions == null || conditions.isEmpty()) return;
        Set<String> keys = new HashSet<>();
        for (BuildingCondition condition : conditions) {
            if (condition == null || !StringUtils.hasText(condition.getType())
                    || !BuildingConditionType.isValid(condition.getType())) {
                throw new IllegalArgumentException("建筑解锁条件类型无效：" + (condition == null ? "空条件" : condition.getType()));
            }
            String type = condition.getType();
            String key;
            if (BuildingConditionType.usesEra(type)) {
                if (!Era.isValid(condition.getEraCode())) {
                    throw new IllegalArgumentException("建筑解锁条件的阵营时代无效：" + condition.getEraCode());
                }
                key = type + "#" + condition.getEraCode();
            } else {
                if (condition.getNodeId() == null) {
                    throw new IllegalArgumentException(BuildingConditionType.labelOf(type) + "解锁条件缺少节点");
                }
                requireNode(type, condition.getNodeId());
                key = type + "#" + condition.getNodeId();
            }
            if (!keys.add(key)) {
                throw new IllegalArgumentException("建筑解锁条件重复：" + key);
            }
        }
    }

    private void requireNode(String type, Long nodeId) {
        if (BuildingConditionType.TECH.equals(type)) {
            if (techNodeMapper.selectById(nodeId) == null) {
                throw new IllegalArgumentException("科技解锁节点不存在，ID: " + nodeId);
            }
            return;
        }
        if (BuildingConditionType.isPolity(type)) {
            PolityNode node = polityNodeMapper.selectById(nodeId);
            if (node == null || !type.equals(node.getType())) {
                throw new IllegalArgumentException("政体解锁节点不存在或类型不符，ID: " + nodeId);
            }
            return;
        }
        if (BuildingConditionType.CULTURE.equals(type)) {
            if (cultureMapper.selectById(nodeId) == null) {
                throw new IllegalArgumentException("文化解锁节点不存在，ID: " + nodeId);
            }
            return;
        }
        if (BuildingConditionType.FAITH.equals(type)) {
            if (faithMapper.selectById(nodeId) == null) {
                throw new IllegalArgumentException("信仰解锁节点不存在，ID: " + nodeId);
            }
        }
    }

    // ==================== 基础字段 ====================

    private void validateBasic(BuildingRequest request) {
        if (!StringUtils.hasText(request.getName())) {
            throw new IllegalArgumentException("建筑名称不能为空");
        }
    }

    private void applyBasic(Building building, BuildingRequest request) {
        if (StringUtils.hasText(request.getCode())) building.setCode(request.getCode().trim());
        if (StringUtils.hasText(request.getName())) building.setName(request.getName().trim());
        if (request.getDescription() != null) building.setDescription(request.getDescription());
        if (request.getCategory() != null) building.setCategory(request.getCategory());
        if (request.getEffect() != null) building.setEffect(request.getEffect());
    }

    private boolean existsCode(String code, Long excludeId) {
        Long count = buildingMapper.selectCount(Wrappers.lambdaQuery(Building.class)
                .eq(Building::getCode, code.trim())
                .ne(excludeId != null, Building::getId, excludeId));
        return count != null && count > 0;
    }
}
