package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.dto.AllianceCohesionGrowth;
import com.fantasy.world.dto.AllianceCohesionRule;
import com.fantasy.world.dto.AllianceCohesionRuleRequest;
import com.fantasy.world.dto.AllianceCohesionStep;
import com.fantasy.world.dto.AlliancePurposeLevelEffect;
import com.fantasy.world.dto.AllianceRequest;
import com.fantasy.world.entity.Alliance;
import com.fantasy.world.entity.AllianceCohesionFactor;
import com.fantasy.world.entity.AllianceCohesionItem;
import com.fantasy.world.entity.AllianceIdeology;
import com.fantasy.world.entity.AllianceIdeologySelection;
import com.fantasy.world.entity.AllianceMember;
import com.fantasy.world.entity.AlliancePurpose;
import com.fantasy.world.entity.AlliancePurposeCohesionModifier;
import com.fantasy.world.entity.AllianceRule;
import com.fantasy.world.entity.AllianceValueSelection;
import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.DiplomacyAttitude;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.FactionDiplomacy;
import com.fantasy.world.entity.FactionRace;
import com.fantasy.world.entity.FactionTech;
import com.fantasy.world.entity.FactionValue;
import com.fantasy.world.entity.FaithSect;
import com.fantasy.world.entity.FaithSectRelation;
import com.fantasy.world.entity.PolityNode;
import com.fantasy.world.entity.Race;
import com.fantasy.world.entity.TechNode;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.entity.ValueOption;
import com.fantasy.world.mapper.AllianceCohesionFactorMapper;
import com.fantasy.world.mapper.AllianceCohesionItemMapper;
import com.fantasy.world.mapper.AllianceIdeologyMapper;
import com.fantasy.world.mapper.AllianceIdeologySelectionMapper;
import com.fantasy.world.mapper.AllianceMapper;
import com.fantasy.world.mapper.AllianceMemberMapper;
import com.fantasy.world.mapper.AlliancePurposeMapper;
import com.fantasy.world.mapper.AlliancePurposeCohesionModifierMapper;
import com.fantasy.world.mapper.AllianceRuleMapper;
import com.fantasy.world.mapper.AllianceValueSelectionMapper;
import com.fantasy.world.mapper.CultureMapper;
import com.fantasy.world.mapper.DiplomacyAttitudeMapper;
import com.fantasy.world.mapper.FactionDiplomacyMapper;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.mapper.FactionRaceMapper;
import com.fantasy.world.mapper.FactionTechMapper;
import com.fantasy.world.mapper.FactionValueMapper;
import com.fantasy.world.mapper.FaithSectMapper;
import com.fantasy.world.mapper.FaithSectRelationMapper;
import com.fantasy.world.mapper.PolityNodeMapper;
import com.fantasy.world.mapper.RaceMapper;
import com.fantasy.world.mapper.TechNodeMapper;
import com.fantasy.world.mapper.ValueAxisMapper;
import com.fantasy.world.mapper.ValueOptionMapper;
import com.fantasy.world.common.Era;
import com.fantasy.world.common.SectDiplomacy;
import com.fantasy.world.service.AllianceService;
import com.fantasy.world.service.WorldEventService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 阵营联盟业务实现。
 *
 * <p>团结度由七项客观条目按联盟目的配置的百分比修正后求和，再叠加自定义条目增减得出，等级 1~5；
 * 每个条目只取联盟首个目的在该条目上的修正作为增长基准，并按目的数量对正向增长衰减，
 * 后续目的不会抬高任何单项条目。联盟目的对应的社会理念加成按等级作用于全体成员，
 * 但不参与联盟自身的理念相近度计算，避免加成与团结度互相追逐。</p>
 */
@Service
@RequiredArgsConstructor
public class AllianceServiceImpl implements AllianceService {

    private static final String[] IDEOLOGY_KEYS = {"destruction", "fusion", "order", "reason", "nature"};
    private static final List<String> COHESION_CODES = Arrays.asList(
            "CULTURE", "FAITH", "RACE", "IDEOLOGY", "DIPLOMACY", "SCALE", "VALUE");
    private static final List<String> VALUE_SCALE_CODES = Arrays.asList(
            "EXTREME_A", "MODERATE_A", "NEUTRAL", "MODERATE_B", "EXTREME_B");

    private final AllianceMapper allianceMapper;
    private final AllianceMemberMapper memberMapper;
    private final AlliancePurposeMapper purposeMapper;
    private final AlliancePurposeCohesionModifierMapper purposeModifierMapper;
    private final AllianceCohesionItemMapper cohesionItemMapper;
    private final AllianceIdeologyMapper ideologyMapper;
    private final AllianceIdeologySelectionMapper selectionMapper;
    private final AllianceValueSelectionMapper valueSelectionMapper;
    private final AllianceCohesionFactorMapper factorMapper;
    private final AllianceRuleMapper ruleMapper;
    private final FactionMapper factionMapper;
    private final FactionDiplomacyMapper factionDiplomacyMapper;
    private final FactionRaceMapper factionRaceMapper;
    private final FactionValueScopeService factionValueScopeService;
    private final FaithSectMapper faithSectMapper;
    private final FaithSectRelationMapper faithSectRelationMapper;
    private final CultureMapper cultureMapper;
    private final RaceMapper raceMapper;
    private final DiplomacyAttitudeMapper diplomacyAttitudeMapper;
    private final PolityNodeMapper polityNodeMapper;
    private final FactionTechMapper factionTechMapper;
    private final TechNodeMapper techNodeMapper;
    private final FactionValueMapper factionValueMapper;
    private final ValueAxisMapper valueAxisMapper;
    private final ValueOptionMapper valueOptionMapper;
    private final WorldEventService worldEventService;
    private final ObjectMapper objectMapper;

    @Override
    public Map<String, Object> bootstrap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("purposes", listPurposes());
        data.put("cohesionItems", cohesionItems());
        List<AllianceIdeology> ideologies = listIdeologies();
        data.put("ideologies", ideologies);
        data.put("alliances", listAll());
        return data;
    }

    @Override
    public List<Alliance> listAll() {
        return allianceMapper.selectList(Wrappers.lambdaQuery(Alliance.class)
                        .orderByAsc(Alliance::getId))
                .stream().map(this::enrich).collect(Collectors.toList());
    }

    @Override
    public Alliance getById(Long id) {
        return enrich(requireAlliance(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Alliance create(AllianceRequest request) {
        AllianceRequest req = request == null ? new AllianceRequest() : request;
        List<String> codes = validatePurposes(req.getPurposeCodes());
        if (req.getFounderFactionId() == null || factionMapper.selectById(req.getFounderFactionId()) == null) {
            throw new IllegalArgumentException("发起阵营不存在");
        }
        String code = normalizeCode(req.getCode(), "ALLIANCE");
        if (allianceMapper.selectOne(Wrappers.lambdaQuery(Alliance.class)
                .eq(Alliance::getCode, code)) != null) {
            throw new IllegalArgumentException("联盟代号已存在：" + code);
        }
        validatePurposeConflicts(Collections.singletonList(req.getFounderFactionId()), codes, null);

        Alliance alliance = new Alliance();
        alliance.setCode(code);
        alliance.setName(requireName(req.getName(), "联盟名称"));
        alliance.setDescription(req.getDescription());
        alliance.setFounderFactionId(req.getFounderFactionId());
        alliance.setPurposeIds(toJson(codes));
        alliance.setColor(req.getColor());
        alliance.setCohesion(0);
        alliance.setLevel(1);
        allianceMapper.insert(alliance);

        AllianceMember member = new AllianceMember();
        member.setAllianceId(alliance.getId());
        member.setFactionId(req.getFounderFactionId());
        memberMapper.insert(member);

        initializeNeutralValueSelections(alliance.getId(), codes);
        refreshValueScopeForFactions(Collections.singletonList(req.getFounderFactionId()));
        refreshCohesion(alliance.getId(), true);
        return getById(alliance.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Alliance update(Long id, AllianceRequest request) {
        Alliance alliance = requireAlliance(id);
        AllianceRequest req = request == null ? new AllianceRequest() : request;
        List<String> codes = validatePurposes(req.getPurposeCodes());
        List<Long> memberIds = memberIdsOf(id);
        if (req.getFounderFactionId() == null || !memberIds.contains(req.getFounderFactionId())) {
            throw new IllegalArgumentException("发起阵营必须先是本联盟成员");
        }
        validatePurposeConflicts(memberIds, codes, id);
        validateExistingIdeologyPurposes(id, codes);

        alliance.setName(requireName(req.getName(), "联盟名称"));
        alliance.setDescription(req.getDescription());
        alliance.setFounderFactionId(req.getFounderFactionId());
        alliance.setPurposeIds(toJson(codes));
        alliance.setColor(req.getColor());
        allianceMapper.updateById(alliance);
        pruneValueSelections(id, codes);
        initializeNeutralValueSelections(id, codes);
        refreshValueScopeForFactions(memberIds);

        refreshCohesion(id, true);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireAlliance(id);
        List<Long> memberIds = memberIdsOf(id);
        deleteAllianceCascade(id);
        refreshValueScopeForFactions(memberIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByFaction(Long factionId) {
        if (factionId == null) return;
        List<Alliance> founded = allianceMapper.selectList(
                Wrappers.lambdaQuery(Alliance.class).eq(Alliance::getFounderFactionId, factionId));
        Set<Long> impactedFactions = new HashSet<>();
        for (Alliance alliance : founded) {
            impactedFactions.addAll(memberIdsOf(alliance.getId()));
            deleteAllianceCascade(alliance.getId());
        }
        impactedFactions.remove(factionId);
        refreshValueScopeForFactions(impactedFactions);
        List<Long> affected = memberMapper.selectList(
                        Wrappers.lambdaQuery(AllianceMember.class)
                                .eq(AllianceMember::getFactionId, factionId))
                .stream().map(AllianceMember::getAllianceId).distinct().collect(Collectors.toList());
        memberMapper.delete(Wrappers.lambdaQuery(AllianceMember.class)
                .eq(AllianceMember::getFactionId, factionId));
        for (Long allianceId : affected) {
            if (allianceMapper.selectById(allianceId) != null) {
                refreshCohesion(allianceId, true);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Alliance addMember(Long id, Long factionId) {
        Alliance alliance = requireAlliance(id);
        if (factionId == null || factionMapper.selectById(factionId) == null) {
            throw new IllegalArgumentException("阵营不存在");
        }
        if (memberMapper.selectOne(Wrappers.lambdaQuery(AllianceMember.class)
                .eq(AllianceMember::getAllianceId, id)
                .eq(AllianceMember::getFactionId, factionId)) != null) {
            throw new IllegalArgumentException("该阵营已在联盟中");
        }
        validatePurposeConflicts(Collections.singletonList(factionId),
                parseCodes(alliance.getPurposeIds()), id);

        AllianceMember member = new AllianceMember();
        member.setAllianceId(id);
        member.setFactionId(factionId);
        memberMapper.insert(member);
        refreshValueScopeForFactions(Collections.singletonList(factionId));
        refreshCohesion(id, true);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Alliance removeMember(Long id, Long factionId) {
        Alliance alliance = requireAlliance(id);
        if (Objects.equals(alliance.getFounderFactionId(), factionId)) {
            throw new IllegalArgumentException("发起阵营不可退出，请先解散联盟");
        }
        AllianceMember member = memberMapper.selectOne(Wrappers.lambdaQuery(AllianceMember.class)
                .eq(AllianceMember::getAllianceId, id)
                .eq(AllianceMember::getFactionId, factionId));
        if (member == null) {
            throw new IllegalArgumentException("该阵营不在联盟中");
        }
        memberMapper.deleteById(member.getId());
        refreshValueScopeForFactions(Collections.singletonList(factionId));
        refreshCohesion(id, true);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Alliance> recalculateAll() {
        for (Alliance alliance : allianceMapper.selectList(null)) {
            refreshCohesion(alliance.getId(), true);
        }
        return listAll();
    }

    @Override
    public List<Long> joinedAllianceIds(Long factionId) {
        if (factionId == null) return Collections.emptyList();
        return memberMapper.selectList(Wrappers.lambdaQuery(AllianceMember.class)
                        .eq(AllianceMember::getFactionId, factionId))
                .stream().map(AllianceMember::getAllianceId).distinct().collect(Collectors.toList());
    }

    @Override
    public int[] ideologyBonus(Long factionId) {
        int[] bonus = new int[IDEOLOGY_KEYS.length];
        if (factionId == null || !com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled()) return bonus;
        List<AllianceMember> memberships = memberMapper.selectList(
                Wrappers.lambdaQuery(AllianceMember.class).eq(AllianceMember::getFactionId, factionId));
        Map<String, AlliancePurpose> purposeMap = purposeMap();
        for (AllianceMember membership : memberships) {
            Alliance alliance = allianceMapper.selectById(membership.getAllianceId());
            if (alliance == null) continue;
            Map<String, Integer> one = bonusMap(nvl(alliance.getLevel()),
                    parseCodes(alliance.getPurposeIds()), purposeMap);
            for (int i = 0; i < IDEOLOGY_KEYS.length; i++) {
                bonus[i] += one.getOrDefault(IDEOLOGY_KEYS[i], 0);
            }
        }
        return bonus;
    }

    // ---------------- 联盟目的库 ----------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AlliancePurpose createPurpose(AlliancePurpose input) {
        AlliancePurpose purpose = buildPurpose(null, input);
        // 新建目的先按旧规则生成五级默认加成，之后可在目的库自由编辑
        purpose.setLevelEffects(toJson(defaultLevelEffects(purpose.getIdeology())));
        purposeMapper.insert(purpose);
        return fillPurposeDetails(Collections.singletonList(purposeMapper.selectById(purpose.getId()))).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AlliancePurpose updatePurpose(Long id, AlliancePurpose input) {
        AlliancePurpose existing = requirePurpose(id);
        AlliancePurpose purpose = buildPurpose(id, input);
        if (!Objects.equals(existing.getCode(), purpose.getCode())) {
            replacePurposeCode(existing.getCode(), purpose.getCode());
        }
        purposeMapper.updateById(purpose);
        return fillPurposeDetails(Collections.singletonList(purposeMapper.selectById(id))).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePurpose(Long id) {
        AlliancePurpose purpose = requirePurpose(id);
        List<Alliance> used = allianceMapper.selectList(null).stream()
                .filter(alliance -> parseCodes(alliance.getPurposeIds()).contains(purpose.getCode()))
                .collect(Collectors.toList());
        if (!used.isEmpty()) {
            throw new IllegalArgumentException("联盟目的「" + purpose.getName() + "」已被联盟「"
                    + used.get(0).getName() + "」使用，无法删除");
        }
        for (AllianceIdeology ideology : ideologyMapper.selectList(null)) {
            List<String> codes = parseCodes(ideology.getPurposeCodes());
            if (codes.remove(purpose.getCode())) {
                ideology.setPurposeCodes(toJson(codes));
                ideologyMapper.updateById(ideology);
            }
        }
        Set<Long> axisIds = valueAxisMapper.selectList(Wrappers.lambdaQuery(ValueAxis.class)
                        .eq(ValueAxis::getCategory, "ALLIANCE_PURPOSE")
                        .eq(ValueAxis::getPurposeId, id))
                .stream().map(ValueAxis::getId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> impactedFactions = axisIds.isEmpty() ? Collections.emptySet()
                : factionValueMapper.selectList(Wrappers.lambdaQuery(FactionValue.class)
                        .in(FactionValue::getAxisId, axisIds))
                .stream().map(FactionValue::getFactionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        purposeModifierMapper.delete(Wrappers.lambdaQuery(AlliancePurposeCohesionModifier.class)
                .eq(AlliancePurposeCohesionModifier::getPurposeId, id));
        purposeMapper.deleteById(id);
        refreshValueScopeForFactions(impactedFactions);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<AlliancePurposeCohesionModifier> savePurposeModifiers(Long purposeId, Map<String, Integer> modifiers) {
        String purposeCode = requirePurpose(purposeId).getCode();
        Map<String, Integer> normalized = new LinkedHashMap<>();
        for (String code : COHESION_CODES) {
            normalized.put(code, 0);
        }
        if (modifiers != null) {
            for (Map.Entry<String, Integer> entry : modifiers.entrySet()) {
                String code = StringUtils.hasText(entry.getKey())
                        ? entry.getKey().trim().toUpperCase(Locale.ROOT) : "";
                if (!COHESION_CODES.contains(code)) {
                    throw new IllegalArgumentException("非自定义团结度条目不存在：" + entry.getKey());
                }
                int percentage = nvl(entry.getValue());
                if (percentage < -50 || percentage > 50) {
                    throw new IllegalArgumentException("团结度百分比必须在 -50~50 之间");
                }
                normalized.put(code, percentage);
            }
        }
        purposeModifierMapper.delete(Wrappers.lambdaQuery(AlliancePurposeCohesionModifier.class)
                .eq(AlliancePurposeCohesionModifier::getPurposeId, purposeId));
        for (Map.Entry<String, Integer> entry : normalized.entrySet()) {
            if (entry.getValue() == 0) continue;
            AlliancePurposeCohesionModifier modifier = new AlliancePurposeCohesionModifier();
            modifier.setPurposeId(purposeId);
            modifier.setCohesionItemCode(entry.getKey());
            modifier.setPercentage(entry.getValue());
            purposeModifierMapper.insert(modifier);
        }
        // 目的修正会改变团结度与等级，立即回写采用该目的的联盟
        for (Alliance alliance : allianceMapper.selectList(null)) {
            if (parseCodes(alliance.getPurposeIds()).contains(purposeCode)) {
                refreshCohesion(alliance.getId(), true);
            }
        }
        return purposeModifierMapper.selectList(Wrappers.lambdaQuery(AlliancePurposeCohesionModifier.class)
                .eq(AlliancePurposeCohesionModifier::getPurposeId, purposeId)
                .orderByAsc(AlliancePurposeCohesionModifier::getCohesionItemCode));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<AlliancePurposeLevelEffect> savePurposeLevelEffects(
            Long purposeId, List<AlliancePurposeLevelEffect> effects) {
        AlliancePurpose purpose = requirePurpose(purposeId);
        List<AlliancePurposeLevelEffect> normalized = normalizeLevelEffects(effects);
        purpose.setLevelEffects(toJson(normalized));
        purposeMapper.updateById(purpose);
        return normalized;
    }

    // ---------------- 团结度管理 ----------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AllianceCohesionItem saveCohesionItemRule(Long itemId, AllianceCohesionRuleRequest request) {
        AllianceCohesionItem item = cohesionItemMapper.selectById(itemId);
        if (item == null) {
            throw new IllegalArgumentException("团结度条目不存在");
        }
        if (request == null || request.getRule() == null) {
            throw new IllegalArgumentException("规则配置不能为空");
        }
        if (request.getBaseValue() == null || request.getBaseValue() < 0) {
            throw new IllegalArgumentException("基础值不能为负数");
        }
        AllianceCohesionRule normalized = normalizeRule(request.getRule());
        item.setBaseValue(request.getBaseValue());
        item.setRuleConfig(toJson(normalized));
        cohesionItemMapper.updateById(item);
        recalculateAll();
        return withRule(cohesionItemMapper.selectById(itemId));
    }

    private List<AllianceCohesionItem> cohesionItems() {
        return cohesionItemMapper.selectList(Wrappers.lambdaQuery(AllianceCohesionItem.class)
                        .orderByAsc(AllianceCohesionItem::getSortOrder)
                        .orderByAsc(AllianceCohesionItem::getId))
                .stream().map(this::withRule).collect(Collectors.toList());
    }

    private AllianceCohesionItem withRule(AllianceCohesionItem item) {
        if (item == null) return null;
        if (item.getBaseValue() == null) item.setBaseValue(0);
        item.setRule(parseCohesionRule(item.getRuleConfig()));
        return item;
    }

    private AllianceCohesionRule parseCohesionRule(String json) {
        if (!StringUtils.hasText(json)) return normalizeRule(AllianceCohesionRule.defaults());
        try {
            return normalizeRule(objectMapper.readValue(json, AllianceCohesionRule.class));
        } catch (JsonProcessingException e) {
            return normalizeRule(AllianceCohesionRule.defaults());
        }
    }

    private AllianceCohesionRule normalizeRule(AllianceCohesionRule input) {
        AllianceCohesionRule fallback = AllianceCohesionRule.defaults();
        AllianceCohesionRule rule = input == null ? fallback : input;
        AllianceCohesionRule result = new AllianceCohesionRule();
        result.setExtraCulturePenalty(clampRange(valueOr(rule.getExtraCulturePenalty(),
                fallback.getExtraCulturePenalty()), 0, 100));
        result.setSubcultureFactorPercent(clampRange(valueOr(rule.getSubcultureFactorPercent(),
                fallback.getSubcultureFactorPercent()), 0, 200));
        result.setExtraSectPenalty(clampRange(valueOr(rule.getExtraSectPenalty(),
                fallback.getExtraSectPenalty()), 0, 100));
        result.setHeresyPenalty(clampRange(valueOr(rule.getHeresyPenalty(),
                fallback.getHeresyPenalty()), 0, 100));
        result.setExtraRacePenalty(clampRange(valueOr(rule.getExtraRacePenalty(),
                fallback.getExtraRacePenalty()), 0, 100));
        result.setSubraceFactorPercent(clampRange(valueOr(rule.getSubraceFactorPercent(),
                fallback.getSubraceFactorPercent()), 0, 200));
        result.setSameTopIdeologyBonus(clampRange(valueOr(rule.getSameTopIdeologyBonus(),
                fallback.getSameTopIdeologyBonus()), 0, 100));
        result.setDifferentTopIdeologyPenalty(clampRange(valueOr(rule.getDifferentTopIdeologyPenalty(),
                fallback.getDifferentTopIdeologyPenalty()), 0, 100));

        Map<String, Integer> attitudeImpacts = new LinkedHashMap<>(fallback.getAttitudeImpacts());
        for (DiplomacyAttitude attitude : diplomacyAttitudeMapper.selectList(null)) {
            if (!StringUtils.hasText(attitude.getCode())) continue;
            Integer configured = rule.getAttitudeImpacts() == null ? null
                    : rule.getAttitudeImpacts().get(attitude.getCode());
            attitudeImpacts.put(attitude.getCode(), configured == null ? 0 : clampRange(configured, -50, 50));
        }
        result.setAttitudeImpacts(attitudeImpacts);

        Map<String, Integer> eraPenalties = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : fallback.getEraPenalties().entrySet()) {
            Integer configured = rule.getEraPenalties() == null ? null
                    : rule.getEraPenalties().get(entry.getKey());
            eraPenalties.put(entry.getKey(), configured == null
                    ? entry.getValue() : clampRange(configured, -50, 50));
        }
        result.setEraPenalties(eraPenalties);

        Map<String, Integer> valueDeviationPenalties = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : fallback.getValueDeviationPenalties().entrySet()) {
            Integer configured = rule.getValueDeviationPenalties() == null ? null
                    : rule.getValueDeviationPenalties().get(entry.getKey());
            valueDeviationPenalties.put(entry.getKey(), configured == null
                    ? entry.getValue() : clampRange(configured, 0, 100));
        }
        result.setValueDeviationPenalties(valueDeviationPenalties);
        return result;
    }

    private int valueOr(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private int clampRange(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    // ---------------- 联盟原则库 ----------------

    @Override
    public List<AllianceIdeology> listIdeologies() {
        return ideologyMapper.selectList(Wrappers.lambdaQuery(AllianceIdeology.class)
                        .orderByAsc(AllianceIdeology::getSortOrder)
                        .orderByAsc(AllianceIdeology::getId))
                .stream().map(this::withEffects).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AllianceIdeology createIdeology(AllianceIdeology input) {
        AllianceIdeology ideology = buildIdeology(null, input);
        ideologyMapper.insert(ideology);
        return withEffects(ideologyMapper.selectById(ideology.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AllianceIdeology updateIdeology(Long id, AllianceIdeology input) {
        AllianceIdeology existing = ideologyMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("联盟原则不存在");
        }
        AllianceIdeology ideology = buildIdeology(id, input);
        validateIdeologyUsage(id, parseCodes(ideology.getPurposeCodes()));
        ideologyMapper.updateById(ideology);
        return withEffects(ideologyMapper.selectById(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteIdeology(Long id) {
        if (ideologyMapper.selectById(id) == null) {
            throw new IllegalArgumentException("联盟原则不存在");
        }
        selectionMapper.delete(Wrappers.lambdaQuery(AllianceIdeologySelection.class)
                .eq(AllianceIdeologySelection::getIdeologyId, id));
        ideologyMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Alliance setIdeologySelections(Long id, List<AllianceIdeologySelection> selections) {
        Alliance alliance = requireAlliance(id);
        refreshCohesion(id, true);
        int level = nvl(allianceMapper.selectById(id).getLevel());
        int capacity = level >= 2 ? level - 1 : 0;
        List<AllianceIdeologySelection> input = selections == null
                ? Collections.emptyList() : selections;
        if (input.size() > capacity) {
            throw new IllegalArgumentException("联盟 " + level + " 级最多设置 " + capacity + " 个理念");
        }
        List<String> alliancePurposes = parseCodes(alliance.getPurposeIds());
        Set<Long> ideologyIds = new LinkedHashSet<>();
        for (AllianceIdeologySelection selection : input) {
            if (selection == null || selection.getIdeologyId() == null) {
                throw new IllegalArgumentException("联盟原则不能为空");
            }
            int selectionLevel = nvl(selection.getLevel());
            if (selectionLevel < 1 || selectionLevel > 5) {
                throw new IllegalArgumentException("联盟原则等级必须在 1~5 之间");
            }
            AllianceIdeology ideology = ideologyMapper.selectById(selection.getIdeologyId());
            if (ideology == null) {
                throw new IllegalArgumentException("联盟原则不存在");
            }
            validateIdeologyForAlliance(ideology, alliancePurposes);
            if (!ideologyIds.add(selection.getIdeologyId())) {
                throw new IllegalArgumentException("同一联盟原则不可重复设置");
            }
        }
        selectionMapper.delete(Wrappers.lambdaQuery(AllianceIdeologySelection.class)
                .eq(AllianceIdeologySelection::getAllianceId, id));
        for (AllianceIdeologySelection selection : input) {
            AllianceIdeologySelection row = new AllianceIdeologySelection();
            row.setAllianceId(id);
            row.setIdeologyId(selection.getIdeologyId());
            row.setLevel(nvl(selection.getLevel()));
            selectionMapper.insert(row);
        }
        return getById(id);
    }

    // ---------------- 联盟价值观 ----------------

    @Override
    public List<ValueAxis> listValueAxes(Long id) {
        Alliance alliance = requireAlliance(id);
        List<ValueAxis> axes = availableValueAxes(parseCodes(alliance.getPurposeIds()));
        Set<Long> axisIds = axes.stream().map(ValueAxis::getId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, List<ValueOption>> optionsByAxis = axisIds.isEmpty()
                ? Collections.emptyMap()
                : valueOptionMapper.selectList(Wrappers.lambdaQuery(ValueOption.class)
                                .in(ValueOption::getAxisId, axisIds)
                                .orderByAsc(ValueOption::getSortOrder)
                                .orderByAsc(ValueOption::getId))
                        .stream().collect(Collectors.groupingBy(ValueOption::getAxisId));
        for (ValueAxis axis : axes) {
            axis.setOptions(optionsByAxis.getOrDefault(axis.getId(), Collections.emptyList()));
        }
        return axes;
    }

    /** 通用轴 + 联盟已采用目的对应的目的特有轴 */
    private List<ValueAxis> availableValueAxes(List<String> purposeCodes) {
        Set<Long> purposeIds = purposeIdsOf(purposeCodes);
        LambdaQueryWrapper<ValueAxis> query = Wrappers.lambdaQuery(ValueAxis.class)
                .eq(ValueAxis::getEnabled, true)
                .and(w -> {
                    w.eq(ValueAxis::getCategory, "COMMON");
                    if (!purposeIds.isEmpty()) {
                        w.or().eq(ValueAxis::getCategory, "ALLIANCE_PURPOSE")
                                .in(ValueAxis::getPurposeId, purposeIds);
                    }
                })
                .orderByAsc(ValueAxis::getSortOrder)
                .orderByAsc(ValueAxis::getId);
        return valueAxisMapper.selectList(query);
    }

    /** 为联盟补全所有可用价值观轴的中立选择，已有选择不覆盖 */
    private void initializeNeutralValueSelections(Long allianceId, List<String> purposeCodes) {
        if (allianceId == null) return;
        List<ValueAxis> axes = availableValueAxes(purposeCodes);
        if (axes.isEmpty()) return;
        Set<Long> axisIds = axes.stream().map(ValueAxis::getId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Long> neutralByAxis = valueOptionMapper.selectList(
                        Wrappers.lambdaQuery(ValueOption.class)
                                .in(ValueOption::getAxisId, axisIds)
                                .eq(ValueOption::getCode, "NEUTRAL"))
                .stream().collect(Collectors.toMap(ValueOption::getAxisId, ValueOption::getId, (a, b) -> a));
        if (neutralByAxis.isEmpty()) return;
        Set<Long> existing = valueSelectionMapper.selectList(
                        Wrappers.lambdaQuery(AllianceValueSelection.class)
                                .eq(AllianceValueSelection::getAllianceId, allianceId))
                .stream().map(AllianceValueSelection::getAxisId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        for (ValueAxis axis : axes) {
            Long neutral = neutralByAxis.get(axis.getId());
            if (neutral == null || existing.contains(axis.getId())) continue;
            AllianceValueSelection row = new AllianceValueSelection();
            row.setAllianceId(allianceId);
            row.setAxisId(axis.getId());
            row.setOptionId(neutral);
            valueSelectionMapper.insert(row);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Alliance saveValueSelections(Long id, List<AllianceValueSelection> selections) {
        Alliance alliance = requireAlliance(id);
        List<ValueAxis> available = listValueAxes(id);
        Map<Long, ValueAxis> axisMap = available.stream()
                .collect(Collectors.toMap(ValueAxis::getId, Function.identity(), (a, b) -> a));

        List<AllianceValueSelection> input = selections == null
                ? Collections.emptyList() : selections;
        Set<Long> chosenAxes = new LinkedHashSet<>();
        List<AllianceValueSelection> rows = new ArrayList<>();
        for (AllianceValueSelection selection : input) {
            if (selection == null || selection.getAxisId() == null || selection.getOptionId() == null) {
                throw new IllegalArgumentException("联盟价值观选择与尺度不能为空");
            }
            ValueAxis axis = axisMap.get(selection.getAxisId());
            if (axis == null) {
                throw new IllegalArgumentException("该价值观轴不适用于当前联盟目的");
            }
            boolean optionMatches = (axis.getOptions() == null ? Collections.<ValueOption>emptyList() : axis.getOptions())
                    .stream().anyMatch(option -> selection.getOptionId().equals(option.getId()));
            if (!optionMatches) {
                throw new IllegalArgumentException("所选尺度不属于价值观轴「" + axis.getName() + "」");
            }
            if (!chosenAxes.add(selection.getAxisId())) {
                throw new IllegalArgumentException("同一条价值观轴只能选择一个尺度");
            }
            AllianceValueSelection row = new AllianceValueSelection();
            row.setAllianceId(id);
            row.setAxisId(selection.getAxisId());
            row.setOptionId(selection.getOptionId());
            rows.add(row);
        }

        valueSelectionMapper.delete(Wrappers.lambdaQuery(AllianceValueSelection.class)
                .eq(AllianceValueSelection::getAllianceId, id));
        for (AllianceValueSelection row : rows) {
            valueSelectionMapper.insert(row);
        }
        initializeNeutralValueSelections(id, parseCodes(alliance.getPurposeIds()));
        return getById(id);
    }

    /** 联盟目的变更后清理不再可用的价值观轴选择 */
    private void pruneValueSelections(Long allianceId, List<String> purposeCodes) {
        Set<Long> allowedIds = availableValueAxes(purposeCodes).stream().map(ValueAxis::getId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        for (AllianceValueSelection selection : valueSelectionMapper.selectList(
                Wrappers.lambdaQuery(AllianceValueSelection.class)
                        .eq(AllianceValueSelection::getAllianceId, allianceId))) {
            if (!allowedIds.contains(selection.getAxisId())) {
                valueSelectionMapper.deleteById(selection.getId());
            }
        }
    }

    private Set<Long> purposeIdsOf(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Collections.emptySet();
        }
        return purposeMapper.selectList(Wrappers.lambdaQuery(AlliancePurpose.class)
                        .in(AlliancePurpose::getCode, codes))
                .stream().map(AlliancePurpose::getId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
    }

    // ---------------- 自定义团结度条目 ----------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AllianceCohesionFactor createFactor(Long id, AllianceCohesionFactor input) {
        requireAlliance(id);
        AllianceCohesionFactor factor = buildFactor(id, null, input);
        factorMapper.insert(factor);
        refreshCohesion(id, true);
        return factorMapper.selectById(factor.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AllianceCohesionFactor updateFactor(Long id, Long factorId, AllianceCohesionFactor input) {
        requireAlliance(id);
        if (factorMapper.selectById(factorId) == null) {
            throw new IllegalArgumentException("团结度条目不存在");
        }
        AllianceCohesionFactor factor = buildFactor(id, factorId, input);
        factorMapper.updateById(factor);
        refreshCohesion(id, true);
        return factorMapper.selectById(factorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFactor(Long id, Long factorId) {
        requireAlliance(id);
        if (factorMapper.selectById(factorId) == null) {
            throw new IllegalArgumentException("团结度条目不存在");
        }
        factorMapper.deleteById(factorId);
        refreshCohesion(id, true);
    }

    // ---------------- 联盟规则 ----------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AllianceRule createRule(Long id, AllianceRule input) {
        requireAlliance(id);
        AllianceRule rule = buildRule(id, null, input);
        ruleMapper.insert(rule);
        return ruleMapper.selectById(rule.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AllianceRule updateRule(Long id, Long ruleId, AllianceRule input) {
        requireAlliance(id);
        if (ruleMapper.selectById(ruleId) == null) {
            throw new IllegalArgumentException("联盟规则不存在");
        }
        AllianceRule rule = buildRule(id, ruleId, input);
        ruleMapper.updateById(rule);
        return ruleMapper.selectById(ruleId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRule(Long id, Long ruleId) {
        requireAlliance(id);
        if (ruleMapper.selectById(ruleId) == null) {
            throw new IllegalArgumentException("联盟规则不存在");
        }
        ruleMapper.deleteById(ruleId);
    }

    // ---------------- 内部：组装与计算 ----------------

    private Alliance enrich(Alliance alliance) {
        if (alliance == null) return null;
        List<String> codes = parseCodes(alliance.getPurposeIds());
        alliance.setPurposeCodes(codes);
        alliance.setPurposes(orderPurposes(codes));

        List<AllianceMember> members = memberMapper.selectList(
                Wrappers.lambdaQuery(AllianceMember.class)
                        .eq(AllianceMember::getAllianceId, alliance.getId())
                        .orderByAsc(AllianceMember::getId));
        Map<Long, Faction> factions = members.isEmpty() ? Collections.emptyMap()
                : factionMapper.selectBatchIds(members.stream().map(AllianceMember::getFactionId)
                        .filter(Objects::nonNull).distinct().collect(Collectors.toList()))
                        .stream().collect(Collectors.toMap(Faction::getId, Function.identity(), (a, b) -> a));
        for (AllianceMember member : members) {
            Faction faction = factions.get(member.getFactionId());
            member.setFactionName(faction == null ? "（已删除阵营）" : faction.getName());
            member.setFounder(Objects.equals(member.getFactionId(), alliance.getFounderFactionId()));
        }
        alliance.setMembers(members);
        alliance.setMemberFactionIds(members.stream().map(AllianceMember::getFactionId)
                .collect(Collectors.toList()));

        alliance.setCohesionFactors(factorMapper.selectList(
                Wrappers.lambdaQuery(AllianceCohesionFactor.class)
                        .eq(AllianceCohesionFactor::getAllianceId, alliance.getId())
                        .orderByAsc(AllianceCohesionFactor::getSortOrder)
                        .orderByAsc(AllianceCohesionFactor::getId)));
        alliance.setRules(ruleMapper.selectList(
                Wrappers.lambdaQuery(AllianceRule.class)
                        .eq(AllianceRule::getAllianceId, alliance.getId())
                        .orderByAsc(AllianceRule::getSortOrder)
                        .orderByAsc(AllianceRule::getId)));
        alliance.setIdeologySelections(enrichSelections(alliance.getId()));
        alliance.setValueSelections(valueSelectionMapper.selectList(
                Wrappers.lambdaQuery(AllianceValueSelection.class)
                        .eq(AllianceValueSelection::getAllianceId, alliance.getId())
                        .orderByAsc(AllianceValueSelection::getAxisId)));

        CohesionResult result = calculateCohesion(alliance.getId(), codes,
                alliance.getMemberFactionIds());
        alliance.setCohesionDetails(result.getDetails());
        alliance.setCohesionSteps(result.getSteps());
        alliance.setCohesionGrowth(result.getGrowth());
        alliance.setCohesion(result.getTotal());
        alliance.setLevel(result.getLevel());
        alliance.setIdeologyBonus(bonusMap(result.getLevel(), codes, purposeMap()));
        return alliance;
    }

    private List<AllianceIdeologySelection> enrichSelections(Long allianceId) {
        List<AllianceIdeologySelection> selections = selectionMapper.selectList(
                Wrappers.lambdaQuery(AllianceIdeologySelection.class)
                        .eq(AllianceIdeologySelection::getAllianceId, allianceId));
        if (selections.isEmpty()) return selections;
        Map<Long, AllianceIdeology> ideologies = ideologyMapper.selectBatchIds(
                        selections.stream().map(AllianceIdeologySelection::getIdeologyId)
                                .filter(Objects::nonNull).distinct().collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(AllianceIdeology::getId, Function.identity(), (a, b) -> a));
        for (AllianceIdeologySelection selection : selections) {
            AllianceIdeology ideology = ideologies.get(selection.getIdeologyId());
            if (ideology == null) continue;
            selection.setIdeologyName(ideology.getName());
            selection.setDescription(ideology.getDescription());
            selection.setEffects(parseEffects(ideology.getEffects()));
        }
        selections.sort(Comparator.comparing(AllianceIdeologySelection::getIdeologyId));
        return selections;
    }

    private CohesionResult calculateCohesion(Long allianceId, List<String> codes, List<Long> memberIds) {
        List<Long> ids = memberIds == null ? Collections.emptyList() : memberIds;
        Map<String, Integer> details = new LinkedHashMap<>();
        List<AllianceCohesionStep> steps = new ArrayList<>();

        Map<String, AlliancePurpose> purposes = purposeMap();
        Map<Long, String> purposeCodeById = purposes.values().stream().collect(Collectors.toMap(
                AlliancePurpose::getId, AlliancePurpose::getCode, (a, b) -> a));
        Map<String, Map<String, Integer>> modifiersByPurpose = new HashMap<>();
        for (AlliancePurposeCohesionModifier modifier : purposeModifierMapper.selectList(null)) {
            String purposeCode = purposeCodeById.get(modifier.getPurposeId());
            if (purposeCode == null) continue;
            modifiersByPurpose.computeIfAbsent(purposeCode, key -> new HashMap<>())
                    .put(modifier.getCohesionItemCode(), nvl(modifier.getPercentage()));
        }
        List<AllianceCohesionItem> items = cohesionItems();
        Map<String, AllianceCohesionItem> itemMap = items.stream()
                .collect(Collectors.toMap(AllianceCohesionItem::getCode, Function.identity(), (a, b) -> a));
        for (AllianceCohesionItem item : items) {
            if (item.getRule() == null) item.setRule(AllianceCohesionRule.defaults());
        }

        AllianceCohesionGrowth growth = buildCohesionGrowth(codes, purposes);
        AllianceCohesionStep culture = buildCohesionStep("CULTURE",
                cultureBase(ids, itemMap.get("CULTURE")),
                codes, modifiersByPurpose, purposes, itemMap, growth);
        AllianceCohesionStep faith = buildCohesionStep("FAITH",
                faithBase(ids, itemMap.get("FAITH")),
                codes, modifiersByPurpose, purposes, itemMap, growth);
        AllianceCohesionStep race = buildCohesionStep("RACE",
                raceBase(ids, itemMap.get("RACE")),
                codes, modifiersByPurpose, purposes, itemMap, growth);
        AllianceCohesionStep ideology = buildCohesionStep("IDEOLOGY",
                ideologyBase(ids, itemMap.get("IDEOLOGY")),
                codes, modifiersByPurpose, purposes, itemMap, growth);
        AllianceCohesionStep diplomacy = buildCohesionStep("DIPLOMACY",
                diplomacyBase(ids, itemMap.get("DIPLOMACY")),
                codes, modifiersByPurpose, purposes, itemMap, growth);
        AllianceCohesionStep scale = buildCohesionStep("SCALE",
                scaleBase(ids, itemMap.get("SCALE")),
                codes, modifiersByPurpose, purposes, itemMap, growth);
        AllianceCohesionStep value = buildCohesionStep("VALUE",
                valueBase(allianceId, ids, itemMap.get("VALUE")),
                codes, modifiersByPurpose, purposes, itemMap, growth);

        List<AllianceCohesionStep> nonCustomSteps = Arrays.asList(
                culture, faith, race, ideology, diplomacy, scale, value);
        steps.addAll(nonCustomSteps);
        for (AllianceCohesionStep step : nonCustomSteps) {
            details.put(step.getCode(), step.getAdjusted());
        }

        int custom = 0;
        if (allianceId != null) {
            for (AllianceCohesionFactor factor : factorMapper.selectList(
                    Wrappers.lambdaQuery(AllianceCohesionFactor.class)
                            .eq(AllianceCohesionFactor::getAllianceId, allianceId))) {
                custom += nvl(factor.getValue());
            }
        }
        details.put("CUSTOM", custom);
        if (!com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled()) {
            details.put("IDEOLOGY", 0);
            for (AllianceCohesionStep step : steps) {
                if ("IDEOLOGY".equals(step.getCode())) {
                    step.setBase(0);
                    step.setDelta(0);
                    step.setAdjusted(0);
                } else {
                    step.setBase((int) Math.round(step.getBase() * 7.0 / 6));
                    step.setDelta((int) Math.round(step.getDelta() * 7.0 / 6));
                    step.setAdjusted((int) Math.round(step.getAdjusted() * 7.0 / 6));
                }
            }
            for (String code : COHESION_CODES) {
                if (!"IDEOLOGY".equals(code)) {
                    details.put(code, (int) Math.round(details.getOrDefault(code, 0) * 7.0 / 6));
                }
            }
        }
        int sum = 0;
        for (String code : COHESION_CODES) {
            sum += details.getOrDefault(code, 0);
        }
        // 团结度 = 七项非自定义条目之和 + 自定义条目增减；等级门槛仍沿用 40/60/75/90。
        int total = Math.max(0, sum + custom);
        return new CohesionResult(details, steps, growth, total, levelOf(total));
    }

    /**
     * 多目的时按目的数量生成统一衰减比例：1 目的 ×100%，每多 1 目的降低 10 个百分点，最低 60%。
     * 每项增长统一以首个目的为准，后续目的只展示百分比，不参与实际增减。
     */
    private AllianceCohesionGrowth buildCohesionGrowth(List<String> codes,
                                                       Map<String, AlliancePurpose> purposes) {
        AllianceCohesionGrowth growth = new AllianceCohesionGrowth();
        int purposeCount = codes == null ? 0 : codes.size();
        String primaryCode = purposeCount > 0 ? codes.get(0) : "";
        AlliancePurpose primary = purposes.get(primaryCode);
        growth.setPurposeCount(purposeCount);
        growth.setAttenuation(attenuationOf(purposeCount));
        growth.setPrimaryPurposeCode(primaryCode);
        growth.setPrimaryPurposeName(primary == null ? primaryCode : primary.getName());
        return growth;
    }

    private int attenuationOf(int purposeCount) {
        int[] decay = com.fantasy.world.util.GlobalConfigRuntime.purposeDecay();
        return Math.max(decay[1], 100 - Math.max(0, purposeCount - 1) * decay[0]);
    }

    /**
     * 先展示当前联盟各目的在该条目上的百分比合计，再只取首个目的的修正作为增长基准：
     * 正向修正按目的数量衰减，负向修正不衰减，后续目的不会抬高任何单项条目。
     */
    private AllianceCohesionStep buildCohesionStep(String itemCode, int base, List<String> purposeCodes,
                                                   Map<String, Map<String, Integer>> modifiersByPurpose,
                                                   Map<String, AlliancePurpose> purposes,
                                                   Map<String, AllianceCohesionItem> itemMap,
                                                   AllianceCohesionGrowth growth) {
        AllianceCohesionStep step = new AllianceCohesionStep();
        step.setCode(itemCode);
        AllianceCohesionItem item = itemMap.get(itemCode);
        step.setName(item == null ? itemCode : item.getName());
        step.setDescription(item == null ? "" : item.getDescription());
        step.setBase(base);

        int totalPercent = 0;
        if (purposeCodes != null) {
            for (String purposeCode : purposeCodes) {
                Integer percent = modifiersByPurpose.getOrDefault(purposeCode, Collections.emptyMap()).get(itemCode);
                if (percent == null || percent == 0) continue;
                totalPercent += percent;
                AllianceCohesionStep.Modifier modifier = new AllianceCohesionStep.Modifier();
                modifier.setPurposeCode(purposeCode);
                AlliancePurpose purpose = purposes.get(purposeCode);
                modifier.setPurposeName(purpose == null ? purposeCode : purpose.getName());
                modifier.setPercent(percent);
                modifier.setDelta((int) Math.round(base * percent / 100.0));
                step.getModifiers().add(modifier);
            }
        }

        String primaryCode = growth.getPrimaryPurposeCode();
        int primaryPercent = nvl(modifiersByPurpose
                .getOrDefault(primaryCode, Collections.emptyMap()).get(itemCode));
        int effectivePercent = primaryPercent > 0
                ? (int) Math.round(primaryPercent * growth.getAttenuation() / 100.0)
                : primaryPercent;
        int delta = (int) Math.round(base * effectivePercent / 100.0);

        step.setPercent(totalPercent);
        step.setPrimaryPurposeCode(primaryCode);
        step.setPrimaryPurposeName(growth.getPrimaryPurposeName());
        step.setPrimaryPercent(primaryPercent);
        step.setPurposeCount(growth.getPurposeCount());
        step.setAttenuation(growth.getAttenuation());
        step.setEffectivePercent(effectivePercent);
        step.setDelta(delta);
        step.setAdjusted(clamp(base + delta));
        return step;
    }

    private void refreshCohesion(Long allianceId, boolean persist) {
        Alliance alliance = requireAlliance(allianceId);
        CohesionResult result = calculateCohesion(allianceId, parseCodes(alliance.getPurposeIds()),
                memberIdsOf(allianceId));
        alliance.setCohesion(result.getTotal());
        alliance.setLevel(result.getLevel());
        if (persist) {
            allianceMapper.updateById(alliance);
        }
    }

    private int baseOf(AllianceCohesionItem item) {
        return item == null || item.getBaseValue() == null ? 0 : item.getBaseValue();
    }

    private AllianceCohesionRule ruleOf(AllianceCohesionItem item) {
        return item == null || item.getRule() == null ? AllianceCohesionRule.defaults() : item.getRule();
    }

    /** 文化一致性：每多一种主流文化减少；亚文化按配置比例计入减少值。 */
    private int cultureBase(List<Long> memberIds, AllianceCohesionItem item) {
        int base = baseOf(item);
        AllianceCohesionRule rule = ruleOf(item);
        List<Long> cultureIds = memberIds.stream().map(factionValueScopeService::resolveMainCultureId)
                .filter(Objects::nonNull).distinct().sorted().collect(Collectors.toList());
        if (cultureIds.size() < 2) return base;
        Map<Long, Culture> cultures = cultureMapper.selectBatchIds(cultureIds).stream()
                .collect(Collectors.toMap(Culture::getId, Function.identity(), (a, b) -> a));
        Long baseline = cultureIds.stream()
                .filter(id -> cultures.get(id) == null || cultures.get(id).getParentId() == null)
                .findFirst().orElse(cultureIds.get(0));
        int penalty = 0;
        for (Long cultureId : cultureIds) {
            if (Objects.equals(cultureId, baseline)) continue;
            Culture culture = cultures.get(cultureId);
            boolean sub = culture != null && culture.getParentId() != null;
            penalty += sub
                    ? (int) Math.round(rule.getExtraCulturePenalty() * rule.getSubcultureFactorPercent() / 100.0)
                    : rule.getExtraCulturePenalty();
        }
        return clamp(base - penalty);
    }

    /** 信仰一致性：每多一个主流派系减少；出现异端关系再按对额外减少。 */
    private int faithBase(List<Long> memberIds, AllianceCohesionItem item) {
        int base = baseOf(item);
        AllianceCohesionRule rule = ruleOf(item);
        List<Long> sectIds = memberIds.stream().map(factionValueScopeService::resolveMainSectId)
                .filter(Objects::nonNull).distinct().sorted().collect(Collectors.toList());
        if (sectIds.size() < 2) return base;
        long heresyPairs = faithSectRelationMapper.selectList(
                Wrappers.lambdaQuery(FaithSectRelation.class)
                        .in(FaithSectRelation::getSectAId, sectIds)
                        .in(FaithSectRelation::getSectBId, sectIds)
                        .eq(FaithSectRelation::getAttitude, SectDiplomacy.HERETICAL))
                .stream().filter(relation -> sectIds.contains(relation.getSectAId())
                        && sectIds.contains(relation.getSectBId())).count();
        int penalty = (sectIds.size() - 1) * rule.getExtraSectPenalty()
                + (int) heresyPairs * rule.getHeresyPenalty();
        return clamp(base - penalty);
    }

    /** 种族一致性：每多一个主体种族减少；亚种按配置比例计入减少值。 */
    private int raceBase(List<Long> memberIds, AllianceCohesionItem item) {
        int base = baseOf(item);
        AllianceCohesionRule rule = ruleOf(item);
        List<Long> raceIds = memberIds.stream().map(this::resolveMainRaceId)
                .filter(Objects::nonNull).distinct().sorted().collect(Collectors.toList());
        if (raceIds.size() < 2) return base;
        Map<Long, Race> races = raceMapper.selectBatchIds(raceIds).stream()
                .collect(Collectors.toMap(Race::getId, Function.identity(), (a, b) -> a));
        Long baseline = raceIds.stream()
                .filter(id -> races.get(id) == null || races.get(id).getParentId() == null)
                .findFirst().orElse(raceIds.get(0));
        int penalty = 0;
        for (Long raceId : raceIds) {
            if (Objects.equals(raceId, baseline)) continue;
            Race race = races.get(raceId);
            boolean sub = race != null && race.getParentId() != null;
            penalty += sub
                    ? (int) Math.round(rule.getExtraRacePenalty() * rule.getSubraceFactorPercent() / 100.0)
                    : rule.getExtraRacePenalty();
        }
        return clamp(base - penalty);
    }

    /** 理念相近度：最高理念相同的一对增加，最高理念不同（相对最高理念）的一对减少。 */
    private int ideologyBase(List<Long> memberIds, AllianceCohesionItem item) {
        int base = baseOf(item);
        AllianceCohesionRule rule = ruleOf(item);
        List<Integer> tops = memberIds.stream().map(this::baseIdeology)
                .map(this::topIdeologyIndex).collect(Collectors.toList());
        int delta = 0;
        for (int i = 0; i < tops.size(); i++) {
            for (int j = i + 1; j < tops.size(); j++) {
                Integer left = tops.get(i);
                Integer right = tops.get(j);
                if (left == null || right == null) continue;
                delta += left.equals(right)
                        ? rule.getSameTopIdeologyBonus() : -rule.getDifferentTopIdeologyPenalty();
            }
        }
        return clamp(base + delta);
    }

    private Integer topIdeologyIndex(int[] values) {
        int max = Integer.MIN_VALUE;
        int index = -1;
        boolean tie = false;
        for (int i = 0; i < values.length; i++) {
            if (values[i] > max) {
                max = values[i];
                index = i;
                tie = false;
            } else if (values[i] == max) {
                tie = true;
            }
        }
        if (index < 0 || max <= 0 || tie) return null;
        return index;
    }

    /** 外交互信：基础值叠加成员之间每种外交态度的平均影响。 */
    private int diplomacyBase(List<Long> memberIds, AllianceCohesionItem item) {
        int base = baseOf(item);
        AllianceCohesionRule rule = ruleOf(item);
        if (memberIds.size() < 2) return base;
        Map<Long, String> attitudeCodeById = diplomacyAttitudeMapper.selectList(null).stream()
                .filter(attitude -> StringUtils.hasText(attitude.getCode()))
                .collect(Collectors.toMap(DiplomacyAttitude::getId, DiplomacyAttitude::getCode, (a, b) -> a));
        Map<String, String> attitudeByPair = new HashMap<>();
        for (FactionDiplomacy row : factionDiplomacyMapper.selectList(
                Wrappers.lambdaQuery(FactionDiplomacy.class)
                        .in(FactionDiplomacy::getFactionId, memberIds)
                        .in(FactionDiplomacy::getTargetFactionId, memberIds))) {
            if (row.getFactionId() == null || row.getTargetFactionId() == null) continue;
            String code = attitudeCodeById.get(row.getAttitudeId());
            attitudeByPair.put(row.getFactionId() + "_" + row.getTargetFactionId(),
                    code == null ? "INDIFFERENT" : code);
        }
        int sum = 0;
        int pairs = 0;
        for (Long from : memberIds) {
            for (Long to : memberIds) {
                if (Objects.equals(from, to)) continue;
                String code = attitudeByPair.getOrDefault(from + "_" + to, "INDIFFERENT");
                sum += rule.getAttitudeImpacts().getOrDefault(code, 0);
                pairs++;
            }
        }
        return pairs == 0 ? base : clamp(base + (int) Math.round(sum / (double) pairs));
    }

    /** 规模可控度：除首个成员外，每多一个成员按其所处时代增减基础值，负数表示增加。 */
    private int scaleBase(List<Long> memberIds, AllianceCohesionItem item) {
        int base = baseOf(item);
        AllianceCohesionRule rule = ruleOf(item);
        List<Long> sorted = new ArrayList<>(memberIds);
        Collections.sort(sorted);
        int penalty = 0;
        for (int i = 1; i < sorted.size(); i++) {
            String era = eraOfFaction(sorted.get(i));
            penalty += rule.getEraPenalties().getOrDefault(era, 0);
        }
        return clamp(base - penalty);
    }

    /**
     * 价值观一致性：逐成员、逐价值观轴比较所选尺度与联盟尺度的档位差，
     * 偏离 1~4 档分别按配置扣分后全部累加。只有成员明确选择过的轴才参与比较。
     */
    private int valueBase(Long allianceId, List<Long> memberIds, AllianceCohesionItem item) {
        int base = baseOf(item);
        AllianceCohesionRule rule = ruleOf(item);
        if (allianceId == null || memberIds == null || memberIds.isEmpty()) return base;
        List<AllianceValueSelection> allianceSelections = valueSelectionMapper.selectList(
                Wrappers.lambdaQuery(AllianceValueSelection.class)
                        .eq(AllianceValueSelection::getAllianceId, allianceId));
        if (allianceSelections.isEmpty()) return base;
        Set<Long> axisIds = allianceSelections.stream().map(AllianceValueSelection::getAxisId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (axisIds.isEmpty()) return base;

        Map<Long, Integer> scaleIndexByOptionId = valueOptionMapper.selectList(
                        Wrappers.lambdaQuery(ValueOption.class).in(ValueOption::getAxisId, axisIds))
                .stream().collect(Collectors.toMap(ValueOption::getId,
                        option -> scaleIndexOf(option.getCode()), (a, b) -> a));
        Map<Long, Map<Long, Integer>> memberIndexByAxis = new HashMap<>();
        for (FactionValue row : factionValueMapper.selectList(
                Wrappers.lambdaQuery(FactionValue.class)
                        .in(FactionValue::getFactionId, memberIds)
                        .in(FactionValue::getAxisId, axisIds))) {
            Integer index = scaleIndexByOptionId.get(row.getOptionId());
            if (index == null || index < 0 || row.getFactionId() == null || row.getAxisId() == null) continue;
            memberIndexByAxis.computeIfAbsent(row.getFactionId(), key -> new HashMap<>())
                    .put(row.getAxisId(), index);
        }

        int penalty = 0;
        for (AllianceValueSelection selection : allianceSelections) {
            Integer allianceIndex = scaleIndexByOptionId.get(selection.getOptionId());
            if (allianceIndex == null || allianceIndex < 0) continue;
            for (Long factionId : memberIds) {
                Integer memberIndex = memberIndexByAxis
                        .getOrDefault(factionId, Collections.emptyMap()).get(selection.getAxisId());
                if (memberIndex == null) continue;
                int deviation = Math.abs(allianceIndex - memberIndex);
                penalty += rule.getValueDeviationPenalties().getOrDefault(String.valueOf(deviation), 0);
            }
        }
        return clamp(base - penalty);
    }

    private static int scaleIndexOf(String code) {
        int index = VALUE_SCALE_CODES.indexOf(code);
        return index < 0 ? -1 : index;
    }

    /**
     * 阵营时代：政体 + 科技 + 价值观 + 已入库的联盟加成，与阵营页展示口径一致。
     * 联盟加成只读取已保存的等级与目的配置，不触发重算，因此不会与团结度互相追逐。
     */
    private String eraOfFaction(Long factionId) {
        int development = 0;
        for (int value : baseIdeology(factionId)) development += value;
        for (int value : ideologyBonus(factionId)) development += value;
        return Era.eraOf(development);
    }

    /** 阵营在联盟加成之外的五项理念，避免联盟加成与团结度循环依赖 */
    private int[] baseIdeology(Long factionId) {
        int[] result = new int[IDEOLOGY_KEYS.length];
        Faction faction = factionMapper.selectById(factionId);
        if (faction == null) return result;
        List<Long> nodeIds = new ArrayList<>();
        addIfPresent(nodeIds, faction.getOrganizationFormId());
        addIfPresent(nodeIds, faction.getPowerSystemId());
        addIfPresent(nodeIds, faction.getCouncilSystemId());
        if (!nodeIds.isEmpty()) {
            for (PolityNode node : polityNodeMapper.selectBatchIds(nodeIds)) {
                result[0] += nvl(node.getDestruction());
                result[1] += nvl(node.getFusion());
                result[2] += nvl(node.getOrder());
                result[3] += nvl(node.getReason());
                result[4] += nvl(node.getNature());
            }
        }
        List<FactionTech> techs = factionTechMapper.selectList(
                Wrappers.lambdaQuery(FactionTech.class).eq(FactionTech::getFactionId, factionId));
        if (!techs.isEmpty()) {
            List<Long> ids = techs.stream().map(FactionTech::getTechId)
                    .filter(Objects::nonNull).distinct().collect(Collectors.toList());
            for (TechNode node : techNodeMapper.selectBatchIds(ids)) {
                for (int i = 0; i < IDEOLOGY_KEYS.length; i++) {
                    result[i] += node.effect(i);
                }
            }
        }
        List<FactionValue> values = factionValueMapper.selectList(
                Wrappers.lambdaQuery(FactionValue.class).eq(FactionValue::getFactionId, factionId));
        if (!values.isEmpty()) {
            List<Long> ids = values.stream().map(FactionValue::getOptionId)
                    .filter(Objects::nonNull).distinct().collect(Collectors.toList());
            for (ValueOption option : valueOptionMapper.selectBatchIds(ids)) {
                for (int i = 0; i < IDEOLOGY_KEYS.length; i++) {
                    result[i] += option.effect(i);
                }
            }
        }
        return result;
    }

    private Long resolveMainRaceId(Long factionId) {
        return factionRaceMapper.selectByFactionId(factionId).stream()
                .filter(race -> FactionRace.ROLE_MAIN.equals(race.getRole()))
                .max(Comparator.comparingInt(race -> nvl(race.getRatio())))
                .map(FactionRace::getRaceId).orElse(null);
    }

    private Map<String, Integer> bonusMap(int level, List<String> codes,
                                          Map<String, AlliancePurpose> purposeMap) {
        Map<String, Integer> bonus = new LinkedHashMap<>();
        for (String key : IDEOLOGY_KEYS) {
            bonus.put(key, 0);
        }
        if (level <= 0 || level > 5 || !com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled()) return bonus;
        for (String code : codes) {
            AlliancePurpose purpose = purposeMap.get(code);
            if (purpose == null) continue;
            AlliancePurposeLevelEffect effect = purpose.getLevelEffectRows() == null ? null
                    : purpose.getLevelEffectRows().stream()
                            .filter(row -> row != null && row.getLevel() == level)
                            .findFirst().orElse(null);
            if (effect == null) continue;
            bonus.put("destruction", bonus.get("destruction") + nvl(effect.getDestruction()));
            bonus.put("fusion", bonus.get("fusion") + nvl(effect.getFusion()));
            bonus.put("order", bonus.get("order") + nvl(effect.getOrder()));
            bonus.put("reason", bonus.get("reason") + nvl(effect.getReason()));
            bonus.put("nature", bonus.get("nature") + nvl(effect.getNature()));
        }
        return bonus;
    }

    private Map<String, AlliancePurpose> purposeMap() {
        return listPurposes().stream().collect(Collectors.toMap(
                AlliancePurpose::getCode, Function.identity(), (a, b) -> a));
    }

    @Override
    public List<AlliancePurpose> listPurposes() {
        List<AlliancePurpose> purposes = purposeMapper.selectList(Wrappers.lambdaQuery(AlliancePurpose.class)
                .orderByAsc(AlliancePurpose::getSortOrder)
                .orderByAsc(AlliancePurpose::getId));
        return fillPurposeDetails(purposes);
    }

    private List<AlliancePurpose> fillPurposeDetails(List<AlliancePurpose> purposes) {
        if (purposes == null || purposes.isEmpty()) return purposes;
        Map<Long, Map<String, Integer>> byPurpose = new HashMap<>();
        for (AlliancePurposeCohesionModifier modifier : purposeModifierMapper.selectList(null)) {
            byPurpose.computeIfAbsent(modifier.getPurposeId(), key -> new LinkedHashMap<>())
                    .put(modifier.getCohesionItemCode(), nvl(modifier.getPercentage()));
        }
        for (AlliancePurpose purpose : purposes) {
            Map<String, Integer> values = new LinkedHashMap<>();
            for (String code : COHESION_CODES) {
                values.put(code, byPurpose.getOrDefault(purpose.getId(), Collections.emptyMap()).getOrDefault(code, 0));
            }
            purpose.setCohesionModifiers(values);
            purpose.setLevelEffectRows(parseLevelEffects(purpose));
        }
        return purposes;
    }

    private List<AlliancePurpose> orderPurposes(List<String> codes) {
        Map<String, AlliancePurpose> map = purposeMap();
        return codes.stream().map(map::get).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private List<String> validatePurposes(List<String> input) {
        if (input == null || input.isEmpty()) {
            throw new IllegalArgumentException("联盟至少需要选择一个目的");
        }
        Set<String> codes = new LinkedHashSet<>();
        for (String code : input) {
            if (!StringUtils.hasText(code)) continue;
            codes.add(code.trim().toUpperCase(Locale.ROOT));
        }
        Map<String, AlliancePurpose> known = purposeMap();
        for (String code : codes) {
            if (!known.containsKey(code)) {
                throw new IllegalArgumentException("联盟目的不存在：" + code);
            }
        }
        return new ArrayList<>(codes);
    }

    /** 联盟原则的目的限制：空列表表示不限目的，非空时必须都是已知联盟目的 */
    private List<String> normalizeIdeologyPurposes(List<String> input) {
        Set<String> codes = new LinkedHashSet<>();
        if (input != null) {
            for (String code : input) {
                if (StringUtils.hasText(code)) {
                    codes.add(code.trim().toUpperCase(Locale.ROOT));
                }
            }
        }
        List<String> result = new ArrayList<>(codes);
        Map<String, AlliancePurpose> known = purposeMap();
        for (String code : result) {
            if (!known.containsKey(code)) {
                throw new IllegalArgumentException("联盟原则目的限制不存在：" + code);
            }
        }
        return result;
    }

    /** 设置联盟原则时校验：理念允许目的与联盟已采用目的必须有交集 */
    private void validateIdeologyForAlliance(AllianceIdeology ideology, List<String> alliancePurposes) {
        List<String> limits = parseCodes(ideology.getPurposeCodes());
        if (limits.isEmpty()) return;
        if (alliancePurposes != null && limits.stream().anyMatch(alliancePurposes::contains)) return;
        Map<String, AlliancePurpose> purposes = purposeMap();
        throw new IllegalArgumentException("联盟目的不满足理念「" + ideology.getName()
                + "」的使用限制，需采用以下目的之一：" + restrictionNames(limits, purposes));
    }

    /** 修改联盟目的时校验：已设置的理念不能因目的移除而失效 */
    private void validateExistingIdeologyPurposes(Long allianceId, List<String> alliancePurposes) {
        List<AllianceIdeologySelection> selections = selectionMapper.selectList(
                Wrappers.lambdaQuery(AllianceIdeologySelection.class)
                        .eq(AllianceIdeologySelection::getAllianceId, allianceId));
        if (selections.isEmpty()) return;
        List<Long> ids = selections.stream().map(AllianceIdeologySelection::getIdeologyId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) return;
        Map<Long, AllianceIdeology> ideologies = ideologyMapper.selectBatchIds(ids)
                .stream().collect(Collectors.toMap(AllianceIdeology::getId, Function.identity(), (a, b) -> a));
        Map<String, AlliancePurpose> purposes = purposeMap();
        for (AllianceIdeologySelection selection : selections) {
            AllianceIdeology ideology = ideologies.get(selection.getIdeologyId());
            if (ideology == null) continue;
            List<String> limits = parseCodes(ideology.getPurposeCodes());
            if (limits.isEmpty()) continue;
            if (alliancePurposes != null && limits.stream().anyMatch(alliancePurposes::contains)) continue;
            throw new IllegalArgumentException("联盟已设置的理念「" + ideology.getName()
                    + "」需要「" + restrictionNames(limits, purposes) + "」目的，请先移除该理念再修改联盟目的");
        }
    }

    /** 修改理念目的限制时校验：不能让已在使用的联盟因新限制而失效 */
    private void validateIdeologyUsage(Long ideologyId, List<String> limits) {
        if (limits == null || limits.isEmpty()) return;
        List<AllianceIdeologySelection> selections = selectionMapper.selectList(
                Wrappers.lambdaQuery(AllianceIdeologySelection.class)
                        .eq(AllianceIdeologySelection::getIdeologyId, ideologyId));
        if (selections.isEmpty()) return;
        List<Long> allianceIds = selections.stream().map(AllianceIdeologySelection::getAllianceId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (allianceIds.isEmpty()) return;
        Map<String, AlliancePurpose> purposes = purposeMap();
        String required = restrictionNames(limits, purposes);
        for (Alliance alliance : allianceMapper.selectBatchIds(allianceIds)) {
            List<String> codes = parseCodes(alliance.getPurposeIds());
            if (codes.stream().anyMatch(limits::contains)) continue;
            throw new IllegalArgumentException("联盟「" + alliance.getName()
                    + "」未采用「" + required + "」目的，无法将该理念限制为这些目的；请先移除该联盟的理念设置");
        }
    }

    private String restrictionNames(List<String> codes, Map<String, AlliancePurpose> purposes) {
        return codes.stream()
                .map(code -> purposes.containsKey(code) ? purposes.get(code).getName() : code)
                .collect(Collectors.joining(" / "));
    }

    /** 一个阵营不能加入拥有相同目的的多个联盟 */
    private void validatePurposeConflicts(List<Long> factionIds, List<String> purposeCodes,
                                          Long excludeAllianceId) {
        if (factionIds == null || factionIds.isEmpty() || purposeCodes == null || purposeCodes.isEmpty()) {
            return;
        }
        List<Alliance> others = allianceMapper.selectList(null).stream()
                .filter(alliance -> !Objects.equals(alliance.getId(), excludeAllianceId))
                .collect(Collectors.toList());
        Map<Long, String> factionNames = factionMapper.selectBatchIds(
                        factionIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(Faction::getId, Faction::getName, (a, b) -> a));
        Map<String, AlliancePurpose> purposes = purposeMap();
        for (Alliance other : others) {
            Set<Long> otherMembers = memberIdsOf(other.getId()).stream().collect(Collectors.toSet());
            for (Long factionId : factionIds) {
                if (!otherMembers.contains(factionId)) continue;
                for (String code : parseCodes(other.getPurposeIds())) {
                    if (!purposeCodes.contains(code)) continue;
                    AlliancePurpose purpose = purposes.get(code);
                    throw new IllegalArgumentException("阵营「"
                            + factionNames.getOrDefault(factionId, String.valueOf(factionId))
                            + "」已加入含「" + (purpose == null ? code : purpose.getName())
                            + "」目的的联盟「" + other.getName() + "」");
                }
            }
        }
    }

    /** 联盟成员关系 / 目的变化后，刷新成员阵营可用价值观轴并重算其参与的全部联盟 */
    private void refreshValueScopeForFactions(Collection<Long> factionIds) {
        if (factionIds == null || factionIds.isEmpty()) {
            return;
        }
        Set<Long> allianceIds = new HashSet<>();
        for (Long factionId : factionIds) {
            if (factionId == null) continue;
            factionValueScopeService.pruneClosedAxes(factionId);
            allianceIds.addAll(joinedAllianceIds(factionId));
        }
        for (Long allianceId : allianceIds) {
            if (allianceMapper.selectById(allianceId) != null) {
                refreshCohesion(allianceId, true);
            }
        }
    }

    private List<Long> memberIdsOf(Long allianceId) {
        return memberMapper.selectList(Wrappers.lambdaQuery(AllianceMember.class)
                .eq(AllianceMember::getAllianceId, allianceId))
                .stream().map(AllianceMember::getFactionId).collect(Collectors.toList());
    }

    private void deleteAllianceCascade(Long allianceId) {
        memberMapper.delete(Wrappers.lambdaQuery(AllianceMember.class)
                .eq(AllianceMember::getAllianceId, allianceId));
        factorMapper.delete(Wrappers.lambdaQuery(AllianceCohesionFactor.class)
                .eq(AllianceCohesionFactor::getAllianceId, allianceId));
        ruleMapper.delete(Wrappers.lambdaQuery(AllianceRule.class)
                .eq(AllianceRule::getAllianceId, allianceId));
        selectionMapper.delete(Wrappers.lambdaQuery(AllianceIdeologySelection.class)
                .eq(AllianceIdeologySelection::getAllianceId, allianceId));
        valueSelectionMapper.delete(Wrappers.lambdaQuery(AllianceValueSelection.class)
                .eq(AllianceValueSelection::getAllianceId, allianceId));
        worldEventService.deleteByAlliance(allianceId);
        allianceMapper.deleteById(allianceId);
    }

    private AlliancePurpose buildPurpose(Long id, AlliancePurpose input) {
        AlliancePurpose source = input == null ? new AlliancePurpose() : input;
        String code = StringUtils.hasText(source.getCode())
                ? normalizePurposeCode(source.getCode())
                : (id == null ? normalizePurposeCode(null) : requirePurpose(id).getCode());
        if (purposeMapper.selectOne(Wrappers.lambdaQuery(AlliancePurpose.class)
                .eq(AlliancePurpose::getCode, code)
                .ne(id != null, AlliancePurpose::getId, id)) != null) {
            throw new IllegalArgumentException("联盟目的代号已存在：" + code);
        }
        // 对应社会理念已由可自由编辑的五级加成取代，历史字段保留兼容但不再必填
        String ideology = StringUtils.hasText(source.getIdeology())
                ? source.getIdeology().trim().toLowerCase(Locale.ROOT) : "";
        if (!ideology.isEmpty() && !Arrays.asList(IDEOLOGY_KEYS).contains(ideology)) {
            throw new IllegalArgumentException("联盟目的对应的社会理念必须是五项之一");
        }
        AlliancePurpose purpose = new AlliancePurpose();
        purpose.setId(id);
        purpose.setCode(code);
        purpose.setName(requireName(source.getName(), "联盟目的名称"));
        purpose.setDescription(source.getDescription());
        purpose.setIdeology(ideology.toUpperCase(Locale.ROOT));
        purpose.setSortOrder(source.getSortOrder() == null ? 99 : source.getSortOrder());
        return purpose;
    }

    private String normalizePurposeCode(String input) {
        String code = StringUtils.hasText(input)
                ? input.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "_")
                : "PURPOSE_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        if (code.length() > 40 || !code.matches("[A-Z0-9_]+")) {
            throw new IllegalArgumentException("联盟目的代号只能包含大写字母、数字与下划线，且不超过 40 字符");
        }
        return code;
    }

    private AlliancePurpose requirePurpose(Long id) {
        AlliancePurpose purpose = id == null ? null : purposeMapper.selectById(id);
        if (purpose == null) {
            throw new IllegalArgumentException("联盟目的不存在");
        }
        return purpose;
    }

    /** 目的代号变更时同步联盟与理念限制中的引用，避免产生孤儿代号 */
    private void replacePurposeCode(String oldCode, String newCode) {
        for (Alliance alliance : allianceMapper.selectList(null)) {
            List<String> codes = parseCodes(alliance.getPurposeIds());
            if (codes.remove(oldCode)) {
                if (!codes.contains(newCode)) codes.add(newCode);
                alliance.setPurposeIds(toJson(codes));
                allianceMapper.updateById(alliance);
            }
        }
        for (AllianceIdeology ideology : ideologyMapper.selectList(null)) {
            List<String> codes = parseCodes(ideology.getPurposeCodes());
            if (codes.remove(oldCode)) {
                if (!codes.contains(newCode)) codes.add(newCode);
                ideology.setPurposeCodes(toJson(codes));
                ideologyMapper.updateById(ideology);
            }
        }
    }

    private AllianceIdeology buildIdeology(Long id, AllianceIdeology input) {
        AllianceIdeology source = input == null ? new AllianceIdeology() : input;
        AllianceIdeology ideology = new AllianceIdeology();
        ideology.setId(id);
        String code = id == null ? normalizeCode(source.getCode(), "ALLY_IDEOLOGY")
                : requireAllianceIdeologyCode(id);
        if (ideologyMapper.selectOne(Wrappers.lambdaQuery(AllianceIdeology.class)
                .eq(AllianceIdeology::getCode, code)
                .ne(id != null, AllianceIdeology::getId, id)) != null) {
            throw new IllegalArgumentException("联盟原则代号已存在：" + code);
        }
        ideology.setCode(code);
        ideology.setName(requireName(source.getName(), "联盟原则名称"));
        ideology.setDescription(source.getDescription());
        List<String> purposeCodes = source.getPurposeCodeList() != null
                ? source.getPurposeCodeList() : parseCodes(source.getPurposeCodes());
        List<String> normalizedPurposes = normalizeIdeologyPurposes(purposeCodes);
        ideology.setPurposeCodes(toJson(normalizedPurposes));
        ideology.setPurposeCodeList(normalizedPurposes);
        List<String> effects = source.getEffectList() != null ? source.getEffectList()
                : parseEffects(source.getEffects());
        List<String> normalized = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            normalized.add(i < effects.size() && effects.get(i) != null ? effects.get(i) : "");
        }
        ideology.setEffects(toJson(normalized));
        ideology.setSortOrder(source.getSortOrder() == null ? 99 : source.getSortOrder());
        return ideology;
    }

    private String requireAllianceIdeologyCode(Long id) {
        AllianceIdeology existing = ideologyMapper.selectById(id);
        return existing == null ? normalizeCode(null, "ALLY_IDEOLOGY") : existing.getCode();
    }

    private AllianceCohesionFactor buildFactor(Long allianceId, Long factorId, AllianceCohesionFactor input) {
        AllianceCohesionFactor source = input == null ? new AllianceCohesionFactor() : input;
        AllianceCohesionFactor factor = new AllianceCohesionFactor();
        factor.setId(factorId);
        factor.setAllianceId(allianceId);
        factor.setName(requireName(source.getName(), "团结度条目名称"));
        factor.setDescription(source.getDescription());
        int value = nvl(source.getValue());
        if (value < -50 || value > 50) {
            throw new IllegalArgumentException("团结度增减必须在 -50~50 之间");
        }
        factor.setValue(value);
        factor.setSortOrder(source.getSortOrder() == null ? 99 : source.getSortOrder());
        return factor;
    }

    private AllianceRule buildRule(Long allianceId, Long ruleId, AllianceRule input) {
        AllianceRule source = input == null ? new AllianceRule() : input;
        if (!StringUtils.hasText(source.getContent())) {
            throw new IllegalArgumentException("联盟规则内容不能为空");
        }
        AllianceRule rule = new AllianceRule();
        rule.setId(ruleId);
        rule.setAllianceId(allianceId);
        rule.setContent(source.getContent().trim());
        rule.setSortOrder(source.getSortOrder() == null ? 99 : source.getSortOrder());
        return rule;
    }

    private Alliance requireAlliance(Long id) {
        Alliance alliance = id == null ? null : allianceMapper.selectById(id);
        if (alliance == null) {
            throw new IllegalArgumentException("联盟不存在");
        }
        return alliance;
    }

    private AllianceIdeology withEffects(AllianceIdeology ideology) {
        if (ideology != null) {
            ideology.setEffectList(parseEffects(ideology.getEffects()));
            ideology.setPurposeCodeList(parseCodes(ideology.getPurposeCodes()));
        }
        return ideology;
    }

    private List<String> parseEffects(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            List<String> effects = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            return effects == null ? Collections.emptyList() : effects;
        } catch (JsonProcessingException e) {
            return Collections.emptyList();
        }
    }

    private List<AlliancePurposeLevelEffect> parseLevelEffects(AlliancePurpose purpose) {
        if (purpose == null) return Collections.emptyList();
        List<AlliancePurposeLevelEffect> parsed = null;
        if (StringUtils.hasText(purpose.getLevelEffects())) {
            try {
                parsed = objectMapper.readValue(purpose.getLevelEffects(),
                        new TypeReference<List<AlliancePurposeLevelEffect>>() {});
            } catch (JsonProcessingException e) {
                parsed = null;
            }
        }
        try {
            return normalizeLevelEffects(parsed);
        } catch (IllegalArgumentException e) {
            return defaultLevelEffects(purpose.getIdeology());
        }
    }

    private List<AlliancePurposeLevelEffect> defaultLevelEffects(String ideology) {
        String key = StringUtils.hasText(ideology) ? ideology.trim().toLowerCase(Locale.ROOT) : "";
        List<AlliancePurposeLevelEffect> rows = new ArrayList<>();
        for (int level = 1; level <= 5; level++) {
            AlliancePurposeLevelEffect row = new AlliancePurposeLevelEffect();
            row.setLevel(level);
            int value = level * 2;
            if (key.equals("destruction")) row.setDestruction(value);
            if (key.equals("fusion")) row.setFusion(value);
            if (key.equals("order")) row.setOrder(value);
            if (key.equals("reason")) row.setReason(value);
            if (key.equals("nature")) row.setNature(value);
            rows.add(row);
        }
        return rows;
    }

    private List<AlliancePurposeLevelEffect> normalizeLevelEffects(List<AlliancePurposeLevelEffect> effects) {
        if (effects == null || effects.size() != 5) {
            throw new IllegalArgumentException("必须配置 1~5 级共五行社会理念加成");
        }
        Map<Integer, AlliancePurposeLevelEffect> byLevel = new LinkedHashMap<>();
        for (AlliancePurposeLevelEffect effect : effects) {
            if (effect == null) continue;
            int level = nvl(effect.getLevel());
            if (level < 1 || level > 5 || byLevel.containsKey(level)) {
                throw new IllegalArgumentException("联盟等级必须为不重复的 1~5");
            }
            validateLevelEffectValue(effect.getDestruction(), "毁灭");
            validateLevelEffectValue(effect.getFusion(), "融合");
            validateLevelEffectValue(effect.getOrder(), "秩序");
            validateLevelEffectValue(effect.getReason(), "理性");
            validateLevelEffectValue(effect.getNature(), "自然");
            byLevel.put(level, effect);
        }
        if (byLevel.size() != 5) {
            throw new IllegalArgumentException("必须配置 1~5 级共五行社会理念加成");
        }
        List<AlliancePurposeLevelEffect> result = new ArrayList<>();
        for (int level = 1; level <= 5; level++) {
            AlliancePurposeLevelEffect source = byLevel.get(level);
            AlliancePurposeLevelEffect row = new AlliancePurposeLevelEffect();
            row.setLevel(level);
            row.setDestruction(nvl(source.getDestruction()));
            row.setFusion(nvl(source.getFusion()));
            row.setOrder(nvl(source.getOrder()));
            row.setReason(nvl(source.getReason()));
            row.setNature(nvl(source.getNature()));
            result.add(row);
        }
        return result;
    }

    private void validateLevelEffectValue(Integer value, String label) {
        int num = nvl(value);
        if (num < -50 || num > 50) {
            throw new IllegalArgumentException(label + "加成必须在 -50~50 之间");
        }
    }

    private List<String> parseCodes(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            List<String> codes = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            return codes == null ? Collections.emptyList() : codes;
        } catch (JsonProcessingException e) {
            return Collections.emptyList();
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("数据格式错误", e);
        }
    }

    private String normalizeCode(String input, String prefix) {
        if (!StringUtils.hasText(input)) {
            return prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        }
        return input.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "_");
    }

    private String requireName(String input, String label) {
        if (!StringUtils.hasText(input)) {
            throw new IllegalArgumentException(label + "不能为空");
        }
        return input.trim();
    }

    private static int levelOf(int cohesion) {
        int[] thresholds = com.fantasy.world.util.GlobalConfigRuntime.cohesionLevels();
        int level = 1;
        for (int threshold : thresholds) {
            if (cohesion >= threshold) level++;
        }
        return level;
    }

    /** 团结度分值只设下限 0，不设 100 上限，允许单项与总分超过 100。 */
    private static int clamp(int value) {
        return Math.max(0, value);
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private static void addIfPresent(List<Long> ids, Long id) {
        if (id != null && !ids.contains(id)) {
            ids.add(id);
        }
    }

    @Data
    private static class CohesionResult {
        private final Map<String, Integer> details;
        private final List<AllianceCohesionStep> steps;
        private final AllianceCohesionGrowth growth;
        private final int total;
        private final int level;
    }
}
