package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.entity.Character;
import com.fantasy.world.entity.CharacterAmbition;
import com.fantasy.world.entity.CharacterCareer;
import com.fantasy.world.entity.CharacterIdentity;
import com.fantasy.world.entity.CharacterLegend;
import com.fantasy.world.entity.CharacterPerk;
import com.fantasy.world.entity.CharacterSkillNode;
import com.fantasy.world.entity.CharacterTrait;
import com.fantasy.world.entity.Race;
import com.fantasy.world.mapper.CharacterAmbitionMapper;
import com.fantasy.world.mapper.CharacterCareerMapper;
import com.fantasy.world.mapper.CharacterIdentityMapper;
import com.fantasy.world.mapper.CharacterLegendMapper;
import com.fantasy.world.mapper.CharacterMapper;
import com.fantasy.world.mapper.CharacterPerkMapper;
import com.fantasy.world.mapper.CharacterSkillNodeMapper;
import com.fantasy.world.mapper.CharacterTraitMapper;
import com.fantasy.world.mapper.FaithSectTraitMapper;
import com.fantasy.world.mapper.RaceMapper;
import com.fantasy.world.service.CharacterLibraryService;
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
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 角色模块全局库：身份 / 特质 / 职业 / 传奇 / 理念特技 / 野心 / 技能树节点。 */
@Service
@RequiredArgsConstructor
public class CharacterLibraryServiceImpl implements CharacterLibraryService {

    private final CharacterIdentityMapper identityMapper;
    private final CharacterTraitMapper traitMapper;
    private final FaithSectTraitMapper faithSectTraitMapper;
    private final CharacterCareerMapper careerMapper;
    private final CharacterLegendMapper legendMapper;
    private final CharacterPerkMapper perkMapper;
    private final CharacterAmbitionMapper ambitionMapper;
    private final CharacterSkillNodeMapper skillNodeMapper;
    private final CharacterMapper characterMapper;
    private final RaceMapper raceMapper;
    private final ObjectMapper objectMapper;

    // ==================== 身份 ====================

    @Override
    public List<CharacterIdentity> listIdentities() {
        return identityMapper.selectList(Wrappers.query(CharacterIdentity.class)
                .orderByAsc("sort_order").orderByAsc("id"));
    }

    @Override
    public CharacterIdentity getIdentity(Long id) {
        CharacterIdentity row = identityMapper.selectById(id);
        if (row == null) throw new IllegalArgumentException("身份不存在，ID: " + id);
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterIdentity createIdentity(CharacterIdentity row) {
        if (row == null) row = new CharacterIdentity();
        row.setId(null);
        validateIdentity(row, null);
        if (row.getSortOrder() == null) row.setSortOrder(nextOrder(identityMapper, CharacterIdentity.class));
        identityMapper.insert(row);
        return getIdentity(row.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterIdentity updateIdentity(Long id, CharacterIdentity row) {
        getIdentity(id);
        if (row == null) row = new CharacterIdentity();
        row.setId(id);
        validateIdentity(row, id);
        identityMapper.updateById(row);
        return getIdentity(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteIdentity(Long id) {
        getIdentity(id);
        forEachCharacterJson("identityIds", json -> removeId(json, id), characterMapper::updateById);
        identityMapper.deleteById(id);
    }

    private void validateIdentity(CharacterIdentity row, Long excludeId) {
        prepareCommon(row, row.getName(), "身份", excludeId);
        ensureUnique(identityMapper, CharacterIdentity.class, row, excludeId, "身份");
        validateEffects(row.getEffectDestruction(), row.getEffectFusion(), row.getEffectOrder(),
                row.getEffectReason(), row.getEffectNature(), "身份");
        normalizeEffects(row.getEffectDestruction(), row.getEffectFusion(), row.getEffectOrder(),
                row.getEffectReason(), row.getEffectNature(),
                row::setEffectDestruction, row::setEffectFusion, row::setEffectOrder,
                row::setEffectReason, row::setEffectNature);
    }

    // ==================== 特质 ====================

    @Override
    public List<CharacterTrait> listTraits() {
        return traitMapper.selectList(Wrappers.query(CharacterTrait.class)
                .orderByAsc("sort_order").orderByAsc("id"));
    }

    @Override
    public CharacterTrait getTrait(Long id) {
        CharacterTrait row = traitMapper.selectById(id);
        if (row == null) throw new IllegalArgumentException("特质不存在，ID: " + id);
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterTrait createTrait(CharacterTrait row) {
        if (row == null) row = new CharacterTrait();
        row.setId(null);
        validateTrait(row, null);
        if (row.getSortOrder() == null) row.setSortOrder(nextOrder(traitMapper, CharacterTrait.class));
        traitMapper.insert(row);
        return getTrait(row.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterTrait updateTrait(Long id, CharacterTrait row) {
        getTrait(id);
        if (row == null) row = new CharacterTrait();
        row.setId(id);
        validateTrait(row, id);
        traitMapper.updateById(row);
        return getTrait(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTrait(Long id) {
        getTrait(id);
        forEachCharacterJson("traitIds", json -> removeId(json, id), characterMapper::updateById);
        for (CharacterTrait trait : traitMapper.selectList(null)) {
            String next = removeId(trait.getConflictIds(), id);
            if (!Objects.equals(next, trait.getConflictIds())) {
                trait.setConflictIds(next);
                traitMapper.updateById(trait);
            }
        }
        faithSectTraitMapper.deleteByTraitId(id);
        traitMapper.deleteById(id);
    }

    private void validateTrait(CharacterTrait row, Long excludeId) {
        prepareCommon(row, row.getName(), "特质", excludeId);
        ensureUnique(traitMapper, CharacterTrait.class, row, excludeId, "特质");
        String kind = StringUtils.hasText(row.getKind()) ? row.getKind().trim().toUpperCase() : CharacterTrait.KIND_NEUTRAL;
        if (!CharacterTrait.KIND_GOOD.equals(kind) && !CharacterTrait.KIND_BAD.equals(kind)
                && !CharacterTrait.KIND_NEUTRAL.equals(kind)) {
            throw new IllegalArgumentException("特质倾向须为 GOOD / BAD / NEUTRAL");
        }
        row.setKind(kind);
        if (row.getColor() == null) row.setColor("#94a3b8");
        List<Long> conflicts = parseIds(row.getConflictIds(), "互斥特质");
        if (excludeId != null && conflicts.contains(excludeId)) throw new IllegalArgumentException("特质不能与自己互斥");
        requireIds(traitMapper, CharacterTrait.class, conflicts, "互斥特质");
        row.setConflictIds(writeIds(new LinkedHashSet<>(conflicts)));
        validateEffects(row.getEffectDestruction(), row.getEffectFusion(), row.getEffectOrder(),
                row.getEffectReason(), row.getEffectNature(), "特质");
        normalizeEffects(row.getEffectDestruction(), row.getEffectFusion(), row.getEffectOrder(),
                row.getEffectReason(), row.getEffectNature(),
                row::setEffectDestruction, row::setEffectFusion, row::setEffectOrder,
                row::setEffectReason, row::setEffectNature);
    }

    // ==================== 职业 ====================

    @Override
    public List<CharacterCareer> listCareers() {
        return careerMapper.selectList(Wrappers.query(CharacterCareer.class)
                .orderByAsc("sort_order").orderByAsc("id"));
    }

    @Override
    public CharacterCareer getCareer(Long id) {
        CharacterCareer row = careerMapper.selectById(id);
        if (row == null) throw new IllegalArgumentException("职业不存在，ID: " + id);
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterCareer createCareer(CharacterCareer row) {
        if (row == null) row = new CharacterCareer();
        row.setId(null);
        validateCareer(row, null);
        if (row.getSortOrder() == null) row.setSortOrder(nextOrder(careerMapper, CharacterCareer.class));
        careerMapper.insert(row);
        return getCareer(row.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterCareer updateCareer(Long id, CharacterCareer row) {
        getCareer(id);
        if (row == null) row = new CharacterCareer();
        row.setId(id);
        validateCareer(row, id);
        careerMapper.updateById(row);
        return getCareer(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCareer(Long id) {
        getCareer(id);
        characterMapper.update(null, Wrappers.lambdaUpdate(Character.class)
                .eq(Character::getCareerId, id).set(Character::getCareerId, null));
        for (CharacterLegend legend : legendMapper.selectList(null)) {
            String next = removeId(legend.getAllowedCareerIds(), id);
            if (!Objects.equals(next, legend.getAllowedCareerIds())) {
                legend.setAllowedCareerIds(next);
                legendMapper.updateById(legend);
            }
        }
        for (CharacterPerk perk : perkMapper.selectList(null)) {
            String next = removeId(perk.getRequiredCareerIds(), id);
            if (!Objects.equals(next, perk.getRequiredCareerIds())) {
                perk.setRequiredCareerIds(next);
                perkMapper.updateById(perk);
            }
        }
        for (CharacterSkillNode node : skillNodeMapper.selectList(Wrappers.lambdaQuery(CharacterSkillNode.class)
                .eq(CharacterSkillNode::getOwnerType, CharacterSkillNode.OWNER_CAREER)
                .eq(CharacterSkillNode::getOwnerId, id))) {
            deleteSkillNodeReferences(node);
            skillNodeMapper.deleteById(node.getId());
        }
        careerMapper.deleteById(id);
    }

    private void validateCareer(CharacterCareer row, Long excludeId) {
        prepareCommon(row, row.getName(), "职业", excludeId);
        ensureUnique(careerMapper, CharacterCareer.class, row, excludeId, "职业");
    }

    // ==================== 传奇类型 ====================

    @Override
    public List<CharacterLegend> listLegends() {
        return legendMapper.selectList(Wrappers.query(CharacterLegend.class)
                .orderByAsc("sort_order").orderByAsc("id"));
    }

    @Override
    public CharacterLegend getLegend(Long id) {
        CharacterLegend row = legendMapper.selectById(id);
        if (row == null) throw new IllegalArgumentException("传奇类型不存在，ID: " + id);
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterLegend createLegend(CharacterLegend row) {
        if (row == null) row = new CharacterLegend();
        row.setId(null);
        validateLegend(row, null);
        if (row.getSortOrder() == null) row.setSortOrder(nextOrder(legendMapper, CharacterLegend.class));
        legendMapper.insert(row);
        return getLegend(row.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterLegend updateLegend(Long id, CharacterLegend row) {
        getLegend(id);
        if (row == null) row = new CharacterLegend();
        row.setId(id);
        validateLegend(row, id);
        legendMapper.updateById(row);
        return getLegend(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteLegend(Long id) {
        getLegend(id);
        characterMapper.update(null, Wrappers.lambdaUpdate(Character.class)
                .eq(Character::getLegendId, id).set(Character::getLegendId, null));
        for (CharacterPerk perk : perkMapper.selectList(null)) {
            String next = removeId(perk.getRequiredLegendIds(), id);
            if (!Objects.equals(next, perk.getRequiredLegendIds())) {
                perk.setRequiredLegendIds(next);
                perkMapper.updateById(perk);
            }
        }
        for (CharacterSkillNode node : skillNodeMapper.selectList(Wrappers.lambdaQuery(CharacterSkillNode.class)
                .eq(CharacterSkillNode::getOwnerType, CharacterSkillNode.OWNER_LEGEND)
                .eq(CharacterSkillNode::getOwnerId, id))) {
            deleteSkillNodeReferences(node);
            skillNodeMapper.deleteById(node.getId());
        }
        legendMapper.deleteById(id);
    }

    private void validateLegend(CharacterLegend row, Long excludeId) {
        prepareCommon(row, row.getName(), "传奇类型", excludeId);
        ensureUnique(legendMapper, CharacterLegend.class, row, excludeId, "传奇类型");
        requireIds(raceMapper, Race.class, parseIds(row.getAllowedRaceIds(), "限制种族"), "限制种族");
        requireIds(careerMapper, CharacterCareer.class, parseIds(row.getAllowedCareerIds(), "限制职业"), "限制职业");
        row.setAllowedRaceIds(writeIds(new LinkedHashSet<>(parseIds(row.getAllowedRaceIds(), "限制种族"))));
        row.setAllowedCareerIds(writeIds(new LinkedHashSet<>(parseIds(row.getAllowedCareerIds(), "限制职业"))));
        validateMins(row.getMinDestruction(), row.getMinFusion(), row.getMinOrder(), row.getMinReason(), row.getMinNature());
    }

    // ==================== 理念特技 ====================

    @Override
    public List<CharacterPerk> listPerks() {
        return perkMapper.selectList(Wrappers.query(CharacterPerk.class)
                .orderByAsc("sort_order").orderByAsc("id"));
    }

    @Override
    public CharacterPerk getPerk(Long id) {
        CharacterPerk row = perkMapper.selectById(id);
        if (row == null) throw new IllegalArgumentException("理念特技不存在，ID: " + id);
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterPerk createPerk(CharacterPerk row) {
        if (row == null) row = new CharacterPerk();
        row.setId(null);
        validatePerk(row, null);
        if (row.getSortOrder() == null) row.setSortOrder(nextOrder(perkMapper, CharacterPerk.class));
        perkMapper.insert(row);
        return getPerk(row.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterPerk updatePerk(Long id, CharacterPerk row) {
        getPerk(id);
        if (row == null) row = new CharacterPerk();
        row.setId(id);
        validatePerk(row, id);
        perkMapper.updateById(row);
        return getPerk(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePerk(Long id) {
        getPerk(id);
        forEachCharacterJson("perkIds", json -> removeId(json, id), characterMapper::updateById);
        perkMapper.deleteById(id);
    }

    private void validatePerk(CharacterPerk row, Long excludeId) {
        prepareCommon(row, row.getName(), "理念特技", excludeId);
        ensureUnique(perkMapper, CharacterPerk.class, row, excludeId, "理念特技");
        requireIds(raceMapper, Race.class, parseIds(row.getAllowedRaceIds(), "限制种族"), "限制种族");
        requireIds(careerMapper, CharacterCareer.class, parseIds(row.getRequiredCareerIds(), "限制职业"), "限制职业");
        requireIds(legendMapper, CharacterLegend.class, parseIds(row.getRequiredLegendIds(), "限制传奇类型"), "限制传奇类型");
        row.setAllowedRaceIds(writeIds(new LinkedHashSet<>(parseIds(row.getAllowedRaceIds(), "限制种族"))));
        row.setRequiredCareerIds(writeIds(new LinkedHashSet<>(parseIds(row.getRequiredCareerIds(), "限制职业"))));
        row.setRequiredLegendIds(writeIds(new LinkedHashSet<>(parseIds(row.getRequiredLegendIds(), "限制传奇类型"))));
        validateMins(row.getMinDestruction(), row.getMinFusion(), row.getMinOrder(), row.getMinReason(), row.getMinNature());
        validateEffects(row.getEffectDestruction(), row.getEffectFusion(), row.getEffectOrder(),
                row.getEffectReason(), row.getEffectNature(), "理念特技");
        normalizeEffects(row.getEffectDestruction(), row.getEffectFusion(), row.getEffectOrder(),
                row.getEffectReason(), row.getEffectNature(),
                row::setEffectDestruction, row::setEffectFusion, row::setEffectOrder,
                row::setEffectReason, row::setEffectNature);
    }

    // ==================== 野心 ====================

    @Override
    public List<CharacterAmbition> listAmbitions() {
        return ambitionMapper.selectList(Wrappers.query(CharacterAmbition.class)
                .orderByAsc("sort_order").orderByAsc("id"));
    }

    @Override
    public CharacterAmbition getAmbition(Long id) {
        CharacterAmbition row = ambitionMapper.selectById(id);
        if (row == null) throw new IllegalArgumentException("野心不存在，ID: " + id);
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterAmbition createAmbition(CharacterAmbition row) {
        if (row == null) row = new CharacterAmbition();
        row.setId(null);
        validateAmbition(row, null);
        if (row.getSortOrder() == null) row.setSortOrder(nextOrder(ambitionMapper, CharacterAmbition.class));
        ambitionMapper.insert(row);
        return getAmbition(row.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterAmbition updateAmbition(Long id, CharacterAmbition row) {
        getAmbition(id);
        if (row == null) row = new CharacterAmbition();
        row.setId(id);
        validateAmbition(row, id);
        ambitionMapper.updateById(row);
        return getAmbition(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAmbition(Long id) {
        getAmbition(id);
        characterMapper.update(null, Wrappers.lambdaUpdate(Character.class)
                .eq(Character::getAmbitionId, id).set(Character::getAmbitionId, null));
        ambitionMapper.deleteById(id);
    }

    private void validateAmbition(CharacterAmbition row, Long excludeId) {
        prepareCommon(row, row.getName(), "野心", excludeId);
        ensureUnique(ambitionMapper, CharacterAmbition.class, row, excludeId, "野心");
        if (!StringUtils.hasText(row.getSmallGoals())) row.setSmallGoals("[]");
        List<Map<String, Object>> goals = new ArrayList<>();
        for (Map<String, Object> goal : parseList(row.getSmallGoals(), "小目标")) {
            Map<String, Object> item = new LinkedHashMap<>(goal);
            item.put("experience", normalizeGoalExperience(item.get("experience"), "小目标"));
            goals.add(item);
        }
        row.setSmallGoals(writeValue(goals));
        if (!StringUtils.hasText(row.getFinalGoal())) row.setFinalGoal("{}");
        Map<String, Object> finalGoal = parseMap(row.getFinalGoal(), "终极目标");
        finalGoal.put("experience", normalizeGoalExperience(finalGoal.get("experience"), "终极目标"));
        row.setFinalGoal(writeValue(finalGoal));
        List<Map<String, Object>> levels = parseLevelEffects(row.getLevelEffects());
        for (Map<String, Object> level : levels) {
            for (String key : new String[]{"destruction", "fusion", "order", "reason", "nature"}) {
                validateEffect(asInt(level.get(key)), "野心等级理念影响");
            }
        }
        row.setLevelEffects(writeValue(levels));
    }

    private int normalizeGoalExperience(Object value, String label) {
        int experience = asInt(value);
        if (experience < 0) throw new IllegalArgumentException(label + "声望经验不能为负数");
        return Math.min(10000, experience);
    }

    // ==================== 技能树节点 ====================

    @Override
    public List<CharacterSkillNode> listSkillNodes(String ownerType, Long ownerId) {
        return skillNodeMapper.selectList(Wrappers.lambdaQuery(CharacterSkillNode.class)
                .eq(StringUtils.hasText(ownerType), CharacterSkillNode::getOwnerType, ownerType)
                .eq(ownerId != null, CharacterSkillNode::getOwnerId, ownerId)
                .orderByAsc(CharacterSkillNode::getSortOrder).orderByAsc(CharacterSkillNode::getId));
    }

    @Override
    public CharacterSkillNode getSkillNode(Long id) {
        CharacterSkillNode row = skillNodeMapper.selectById(id);
        if (row == null) throw new IllegalArgumentException("技能节点不存在，ID: " + id);
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterSkillNode createSkillNode(CharacterSkillNode row) {
        if (row == null) row = new CharacterSkillNode();
        row.setId(null);
        validateSkillNode(row);
        if (row.getSortOrder() == null) row.setSortOrder(nextSkillOrder(row.getOwnerType(), row.getOwnerId()));
        skillNodeMapper.insert(row);
        return getSkillNode(row.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterSkillNode updateSkillNode(Long id, CharacterSkillNode row) {
        getSkillNode(id);
        if (row == null) row = new CharacterSkillNode();
        row.setId(id);
        validateSkillNode(row);
        skillNodeMapper.updateById(row);
        return getSkillNode(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSkillNode(Long id) {
        CharacterSkillNode node = getSkillNode(id);
        deleteSkillNodeReferences(node);
        skillNodeMapper.deleteById(id);
    }

    private void validateSkillNode(CharacterSkillNode row) {
        if (!StringUtils.hasText(row.getName())) throw new IllegalArgumentException("技能节点名称不能为空");
        row.setName(row.getName().trim());
        String ownerType = StringUtils.hasText(row.getOwnerType()) ? row.getOwnerType().trim().toUpperCase() : null;
        if (!CharacterSkillNode.OWNER_CAREER.equals(ownerType) && !CharacterSkillNode.OWNER_LEGEND.equals(ownerType)) {
            throw new IllegalArgumentException("技能节点归属须为 CAREER 或 LEGEND");
        }
        row.setOwnerType(ownerType);
        if (row.getOwnerId() == null) throw new IllegalArgumentException("请选择技能节点所属职业或传奇类型");
        if (CharacterSkillNode.OWNER_CAREER.equals(ownerType)) getCareer(row.getOwnerId());
        else getLegend(row.getOwnerId());
        if (!StringUtils.hasText(row.getCode())) {
            row.setCode("SK" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
        }
        var query = Wrappers.lambdaQuery(CharacterSkillNode.class)
                .eq(CharacterSkillNode::getOwnerType, ownerType)
                .eq(CharacterSkillNode::getOwnerId, row.getOwnerId())
                .eq(CharacterSkillNode::getCode, row.getCode().trim());
        if (row.getId() != null) query.ne(CharacterSkillNode::getId, row.getId());
        if (skillNodeMapper.selectCount(query) > 0) throw new IllegalArgumentException("技能节点代码已存在：" + row.getCode());
        row.setCode(row.getCode().trim());
        if (!StringUtils.hasText(row.getDescription())) row.setDescription(row.getName() + "的效果与来源说明。");
        int maxLevel = row.getMaxLevel() == null ? 1 : row.getMaxLevel();
        if (maxLevel < 1 || maxLevel > 5) throw new IllegalArgumentException("技能节点最大等级须在 1~5 之间");
        row.setMaxLevel(maxLevel);
        if (row.getId() != null) {
            for (CharacterSkillNode other : skillNodeMapper.selectList(Wrappers.lambdaQuery(CharacterSkillNode.class)
                    .eq(CharacterSkillNode::getOwnerType, ownerType)
                    .eq(CharacterSkillNode::getOwnerId, row.getOwnerId()))) {
                if (Objects.equals(other.getId(), row.getId())) continue;
                if (!parseIds(other.getPreIds(), "前置技能").contains(row.getId())) continue;
                Integer required = parsePreLevels(other.getPreLevelRequirements(), "前置等级需求").get(row.getId());
                if (required != null && required > maxLevel) {
                    throw new IllegalArgumentException("技能「" + other.getName() + "」要求「" + row.getName()
                            + "」达到 Lv" + required + "，不能先把该节点最大等级降到 " + maxLevel);
                }
            }
        }
        List<Long> preIds = parseIds(row.getPreIds(), "前置技能");
        if (row.getId() != null && preIds.contains(row.getId())) throw new IllegalArgumentException("技能节点不能依赖自身");
        Map<Long, Integer> preLevels = parsePreLevels(row.getPreLevelRequirements(), "前置等级需求");
        LinkedHashMap<Long, Integer> normalizedPreLevels = new LinkedHashMap<>();
        for (Long preId : preIds) {
            CharacterSkillNode pre = skillNodeMapper.selectById(preId);
            if (pre == null || !ownerType.equals(pre.getOwnerType()) || !Objects.equals(row.getOwnerId(), pre.getOwnerId())) {
                throw new IllegalArgumentException("前置技能须属于同一棵技能树，ID: " + preId);
            }
            int required = preLevels.getOrDefault(preId, 1);
            int preMaxLevel = pre.getMaxLevel() == null ? 1 : pre.getMaxLevel();
            if (required < 1 || required > preMaxLevel) {
                throw new IllegalArgumentException("前置技能「" + pre.getName() + "」的等级需求须在 1~" + preMaxLevel + " 之间");
            }
            normalizedPreLevels.put(preId, required);
        }
        row.setPreIds(writeIds(new LinkedHashSet<>(preIds)));
        row.setPreLevelRequirements(writePreLevels(normalizedPreLevels));
        validateEffects(row.getEffectDestruction(), row.getEffectFusion(), row.getEffectOrder(),
                row.getEffectReason(), row.getEffectNature(), "技能节点");
        normalizeEffects(row.getEffectDestruction(), row.getEffectFusion(), row.getEffectOrder(),
                row.getEffectReason(), row.getEffectNature(),
                row::setEffectDestruction, row::setEffectFusion, row::setEffectOrder,
                row::setEffectReason, row::setEffectNature);
        ensureNoCycle(row.getId(), preIds, ownerType, row.getOwnerId(), new LinkedHashSet<>());
    }

    private void ensureNoCycle(Long currentId, List<Long> preIds, String ownerType, Long ownerId, Set<Long> visited) {
        for (Long preId : preIds) {
            if (currentId != null && Objects.equals(preId, currentId)) throw new IllegalArgumentException("技能树不能成环");
            if (!visited.add(preId)) continue;
            CharacterSkillNode pre = skillNodeMapper.selectById(preId);
            if (pre != null && ownerType.equals(pre.getOwnerType()) && Objects.equals(ownerId, pre.getOwnerId())) {
                ensureNoCycle(currentId, parseIds(pre.getPreIds(), "前置技能"), ownerType, ownerId, visited);
            }
        }
    }

    private void deleteSkillNodeReferences(CharacterSkillNode node) {
        for (CharacterSkillNode other : skillNodeMapper.selectList(Wrappers.lambdaQuery(CharacterSkillNode.class)
                .eq(CharacterSkillNode::getOwnerType, node.getOwnerType())
                .eq(CharacterSkillNode::getOwnerId, node.getOwnerId()))) {
            String nextPreIds = removeId(other.getPreIds(), node.getId());
            String nextPreLevels = removeKey(other.getPreLevelRequirements(), String.valueOf(node.getId()));
            if (!Objects.equals(nextPreIds, other.getPreIds()) || !Objects.equals(nextPreLevels, other.getPreLevelRequirements())) {
                other.setPreIds(nextPreIds);
                other.setPreLevelRequirements(nextPreLevels);
                skillNodeMapper.updateById(other);
            }
        }
        Function<String, String> remover = json -> removeKey(json, String.valueOf(node.getId()));
        for (Character character : characterMapper.selectList(null)) {
            String source = CharacterSkillNode.OWNER_CAREER.equals(node.getOwnerType())
                    ? character.getCareerSkills() : character.getLegendSkills();
            String next = remover.apply(source);
            if (!Objects.equals(next, source)) {
                if (CharacterSkillNode.OWNER_CAREER.equals(node.getOwnerType())) character.setCareerSkills(next);
                else character.setLegendSkills(next);
                characterMapper.updateById(character);
            }
        }
    }

    // ==================== 通用工具 ====================

    private void prepareCommon(Object row, String name, String label, Long excludeId) {
        // 通过反射设置通用字段，避免六个全局库重复样板代码
        setIfPresent(row, "name", StringUtils.hasText(name) ? name.trim() : null);
        String actualName = getString(row, "name");
        if (!StringUtils.hasText(actualName)) throw new IllegalArgumentException(label + "名称不能为空");
        setIfPresent(row, "name", actualName);
        setIfPresent(row, "description", getString(row, "description"));
        setIfPresent(row, "color", StringUtils.hasText(getString(row, "color")) ? getString(row, "color") : "#94a3b8");
    }

    private <T> void ensureUnique(BaseMapper<T> mapper, Class<T> clazz, Object row,
                                  Long excludeId, String label) {
        String code = getString(row, "code");
        if (!StringUtils.hasText(code)) {
            code = "CH" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        }
        code = code.trim();
        setIfPresent(row, "code", code);
        String name = getString(row, "name");
        var codeQuery = Wrappers.query(clazz).eq("code", code);
        if (excludeId != null) codeQuery.ne("id", excludeId);
        if (mapper.selectCount(codeQuery) > 0) throw new IllegalArgumentException(label + "代码已存在：" + code);
        var nameQuery = Wrappers.query(clazz).eq("name", name);
        if (excludeId != null) nameQuery.ne("id", excludeId);
        if (mapper.selectCount(nameQuery) > 0) throw new IllegalArgumentException(label + "名称已存在：" + name);
    }

    private void validateMins(Integer d, Integer f, Integer o, Integer r, Integer n) {
        validateEffect(d, "理念下限"); validateEffect(f, "理念下限"); validateEffect(o, "理念下限");
        validateEffect(r, "理念下限"); validateEffect(n, "理念下限");
    }

    private void validateEffects(Integer d, Integer f, Integer o, Integer r, Integer n, String label) {
        validateEffect(d, label + "理念影响"); validateEffect(f, label + "理念影响");
        validateEffect(o, label + "理念影响"); validateEffect(r, label + "理念影响");
        validateEffect(n, label + "理念影响");
    }

    private void validateEffect(Integer value, String label) {
        if (value != null && (value < -10 || value > 10)) throw new IllegalArgumentException(label + "须在 -10 ~ 10 之间");
    }

    private void normalizeEffects(Integer d, Integer f, Integer o, Integer r, Integer n,
                                  Consumer<Integer> setD, Consumer<Integer> setF, Consumer<Integer> setO,
                                  Consumer<Integer> setR, Consumer<Integer> setN) {
        setD.accept(d == null ? 0 : d);
        setF.accept(f == null ? 0 : f);
        setO.accept(o == null ? 0 : o);
        setR.accept(r == null ? 0 : r);
        setN.accept(n == null ? 0 : n);
    }

    private int asInt(Object value) {
        if (value instanceof Number) return ((Number) value).intValue();
        if (value == null) return 0;
        return Integer.parseInt(String.valueOf(value));
    }

    private <T> int nextOrder(BaseMapper<T> mapper, Class<T> clazz) {
        List<T> rows = mapper.selectList(Wrappers.query(clazz).orderByDesc("sort_order").last("LIMIT 1"));
        if (rows.isEmpty()) return 10;
        Integer order = (Integer) getByName(rows.get(0), "sortOrder");
        return order == null ? 10 : order + 10;
    }

    private int nextSkillOrder(String ownerType, Long ownerId) {
        List<CharacterSkillNode> rows = listSkillNodes(ownerType, ownerId);
        return rows.stream().map(CharacterSkillNode::getSortOrder).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(0) + 10;
    }

    private <T> void requireIds(BaseMapper<T> mapper, Class<T> clazz, List<Long> ids, String label) {
        if (ids.isEmpty()) return;
        List<T> found = mapper.selectBatchIds(new LinkedHashSet<>(ids));
        if (found == null || found.size() != new LinkedHashSet<>(ids).size()) {
            throw new IllegalArgumentException(label + "ID存在无效项");
        }
    }

    private List<Map<String, Object>> parseLevelEffects(String json) {
        List<Map<String, Object>> levels = parseList(json, "野心等级影响");
        if (levels.size() != 5) throw new IllegalArgumentException("野心等级影响须恰好包含 5 级");
        return levels;
    }

    private List<Map<String, Object>> parseList(String json, String label) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            List<Map<String, Object>> rows = objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
            return rows == null ? new ArrayList<>() : rows;
        } catch (Exception e) {
            throw new IllegalArgumentException(label + "数据格式错误，须为 JSON 数组对象");
        }
    }

    private Map<String, Object> parseMap(String json, String label) {
        if (!StringUtils.hasText(json)) return new LinkedHashMap<>();
        try {
            Map<String, Object> row = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            return row == null ? new LinkedHashMap<>() : row;
        } catch (Exception e) {
            throw new IllegalArgumentException(label + "数据格式错误，须为 JSON 对象");
        }
    }

    private List<Long> parseIds(String json, String label) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            List<Long> ids = objectMapper.readValue(json, new TypeReference<List<Long>>() {});
            return ids == null ? new ArrayList<>() : ids;
        } catch (Exception e) {
            throw new IllegalArgumentException(label + "数据格式错误，须为 JSON 数组");
        }
    }

    private Map<Long, Integer> parsePreLevels(String json, String label) {
        if (!StringUtils.hasText(json)) return new LinkedHashMap<>();
        try {
            Map<String, Object> parsed = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            Map<Long, Integer> result = new LinkedHashMap<>();
            if (parsed == null) return result;
            parsed.forEach((key, value) -> {
                try {
                    long id = Long.parseLong(key);
                    int level = value instanceof Number
                            ? ((Number) value).intValue()
                            : Integer.parseInt(String.valueOf(value));
                    if (id > 0 && level > 0) result.put(id, level);
                } catch (Exception ignored) {
                    // 忽略无效键或值，后续按缺省等级 1 处理
                }
            });
            return result;
        } catch (Exception e) {
            throw new IllegalArgumentException(label + "数据格式错误，须为 JSON 对象");
        }
    }

    private String writePreLevels(Map<Long, Integer> levels) {
        return writeValue(levels == null ? new LinkedHashMap<>() : levels);
    }

    private String writeIds(Set<Long> ids) {
        return writeValue(new ArrayList<>(ids));
    }

    private String writeValue(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("序列化角色模块数据失败");
        }
    }

    private String removeId(String json, Long id) {
        List<Long> ids = parseIds(json, "引用列表");
        if (!ids.remove(id)) return json;
        return writeIds(new LinkedHashSet<>(ids));
    }

    private String removeKey(String json, String key) {
        if (!StringUtils.hasText(json)) return json;
        try {
            Map<String, Object> map = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            if (map == null || map.remove(key) == null) return json;
            return writeValue(map);
        } catch (Exception e) {
            return json;
        }
    }

    private void forEachCharacterJson(String field, Function<String, String> converter,
                                      Consumer<Character> writer) {
        for (Character character : characterMapper.selectList(null)) {
            String source = getString(character, field);
            String next = converter.apply(source);
            if (!Objects.equals(next, source)) {
                setIfPresent(character, field, next);
                writer.accept(character);
            }
        }
    }

    private String getString(Object bean, String field) {
        Object value = getByName(bean, field);
        return value == null ? null : String.valueOf(value);
    }

    private Object getByName(Object bean, String field) {
        String suffix = java.lang.Character.toUpperCase(field.charAt(0)) + field.substring(1);
        try {
            return bean.getClass().getMethod("get" + suffix).invoke(bean);
        } catch (Exception ignored) {
            return null;
        }
    }

    private void setIfPresent(Object bean, String field, Object value) {
        if (bean == null) return;
        String methodName = "set" + java.lang.Character.toUpperCase(field.charAt(0)) + field.substring(1);
        for (var method : bean.getClass().getMethods()) {
            if (!method.getName().equals(methodName) || method.getParameterCount() != 1) continue;
            Class<?> param = method.getParameterTypes()[0];
            if (value != null && !param.isAssignableFrom(value.getClass())) continue;
            if (value == null && param.isPrimitive()) continue;
            try {
                method.invoke(bean, value);
                return;
            } catch (Exception ignored) {
                // 尝试下一个重载
            }
        }
    }
}
