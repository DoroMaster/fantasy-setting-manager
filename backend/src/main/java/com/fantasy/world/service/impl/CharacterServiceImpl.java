package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.common.CharacterAmbitionLevel;
import com.fantasy.world.common.CharacterGender;
import com.fantasy.world.common.IdeologyValues;
import com.fantasy.world.common.UnitRank;
import com.fantasy.world.entity.Character;
import com.fantasy.world.entity.CharacterAmbition;
import com.fantasy.world.entity.CharacterPortrait;
import com.fantasy.world.entity.CharacterCareer;
import com.fantasy.world.entity.CharacterIdentity;
import com.fantasy.world.entity.CharacterLegend;
import com.fantasy.world.entity.CharacterPerk;
import com.fantasy.world.entity.CharacterSkillNode;
import com.fantasy.world.entity.CharacterTrait;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.Race;
import com.fantasy.world.entity.RaceTrait;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.entity.ValueOption;
import com.fantasy.world.mapper.CharacterMapper;
import com.fantasy.world.mapper.CharacterPortraitMapper;
import com.fantasy.world.mapper.CultureMapper;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.mapper.FaithMapper;
import com.fantasy.world.mapper.RaceMapper;
import com.fantasy.world.mapper.ValueAxisMapper;
import com.fantasy.world.mapper.ValueOptionMapper;
import com.fantasy.world.service.CharacterLibraryService;
import com.fantasy.world.service.CharacterService;
import com.fantasy.world.service.RaceService;
import com.fantasy.world.service.WorldEventService;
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

/** 角色业务实现：技能树加点、理念汇总、位阶槽位、特质冲突与野心等级。 */
@Service
@RequiredArgsConstructor
public class CharacterServiceImpl implements CharacterService {

    private final CharacterMapper characterMapper;
    private final CharacterPortraitMapper characterPortraitMapper;
    private final FactionMapper factionMapper;
    private final RaceMapper raceMapper;
    private final CultureMapper cultureMapper;
    private final FaithMapper faithMapper;
    private final ValueAxisMapper valueAxisMapper;
    private final ValueOptionMapper valueOptionMapper;
    private final CharacterValueScopeService valueScope;
    private final CharacterLibraryService library;
    private final RaceService raceService;
    private final WorldEventService worldEventService;
    private final ObjectMapper objectMapper;

    @Override
    public List<Character> list() {
        List<Character> rows = characterMapper.selectList(Wrappers.query(Character.class)
                .orderByAsc("sort_order").orderByAsc("id"));
        rows.forEach(this::applyIdeology);
        return rows;
    }

    @Override
    public Character get(Long id) {
        Character character = characterMapper.selectById(id);
        if (character == null) throw new IllegalArgumentException("角色不存在，ID: " + id);
        applyIdeology(character);
        return character;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Character create(Character character) {
        if (character == null) character = new Character();
        character.setId(null);
        validate(character);
        if (character.getSortOrder() == null) character.setSortOrder(nextOrder());
        characterMapper.insert(character);
        return get(character.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Character update(Long id, Character character) {
        Character existing = get(id);
        if (character == null) character = new Character();
        character.setId(id);
        // 未提交代码时保留原值，避免更新后角色代码漂移
        if (!StringUtils.hasText(character.getCode())) character.setCode(existing.getCode());
        // 未提交价值观与个人信条时保留原值，避免编辑台保存把弹窗内的选择覆盖为空
        if (character.getValueSelections() == null) character.setValueSelections(existing.getValueSelections());
        if (character.getValueBeliefs() == null) character.setValueBeliefs(existing.getValueBeliefs());
        if (character.getGoalProgress() == null) character.setGoalProgress(existing.getGoalProgress());
        validate(character);
        characterMapper.updateById(character);
        // updateById 跳过 null；信仰允许清空，需显式写回 null
        if (character.getFaithId() == null) {
            characterMapper.update(null, Wrappers.lambdaUpdate(Character.class)
                    .eq(Character::getId, id)
                    .set(Character::getFaithId, null));
        }
        if (character.getValueBeliefs() == null) {
            characterMapper.update(null, Wrappers.lambdaUpdate(Character.class)
                    .eq(Character::getId, id)
                    .set(Character::getValueBeliefs, null));
        }
        return get(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        get(id);
        worldEventService.deleteByCharacter(id);
        characterPortraitMapper.delete(Wrappers.lambdaQuery(CharacterPortrait.class)
                .eq(CharacterPortrait::getCharacterId, id));
        characterMapper.deleteById(id);
    }

    // ==================== 校验 ====================

    @Override
    public List<ValueAxis> listValueAxes(Long id) {
        Character character = get(id);
        return valueScope.listAvailableAxes(character.getCultureId(), character.getFaithId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Character updateValues(Long id, Map<String, Object> selections, String beliefs) {
        Character character = get(id);
        character.setValueSelections(writeValueSelections(toSelectionMap(selections)));
        if (beliefs != null) {
            character.setValueBeliefs(beliefs);
        }
        validate(character);
        characterMapper.update(null, Wrappers.lambdaUpdate(Character.class)
                .eq(Character::getId, id)
                .set(Character::getValueSelections, character.getValueSelections())
                .set(Character::getValueBeliefs, character.getValueBeliefs()));
        return get(id);
    }

    /**
     * 校验并规范化价值观选择：轴与档位必须真实存在且相互匹配；
     * 所属文化 / 信仰变化后已关闭的轴、以及超出文化 / 信仰尺度限制的档位会被自动剔除。
     */
    private String validateValueSelections(Character character) {
        Map<Long, Long> selections = parseValueSelections(character.getValueSelections());
        if (selections.isEmpty()) {
            return "{}";
        }
        Set<Long> allowedAxes = valueScope.allowedAxisIds(character.getCultureId(), character.getFaithId());
        Map<Long, Set<Long>> allowedOptions =
                valueScope.allowedOptionIdsByAxis(character.getCultureId(), character.getFaithId());
        Map<Long, Long> kept = new LinkedHashMap<>();
        for (Map.Entry<Long, Long> entry : selections.entrySet()) {
            Long axisId = entry.getKey();
            Long optionId = entry.getValue();
            ValueAxis axis = valueAxisMapper.selectById(axisId);
            if (axis == null) {
                throw new IllegalArgumentException("价值观轴不存在，ID: " + axisId);
            }
            ValueOption option = valueOptionMapper.selectById(optionId);
            if (option == null || !axisId.equals(option.getAxisId())) {
                throw new IllegalArgumentException("所选档位不属于价值观轴「" + axis.getName() + "」");
            }
            if (!allowedAxes.contains(axisId)) continue;
            if (!valueScope.isAllowed(allowedOptions, axisId, optionId)) continue;
            kept.put(axisId, optionId);
        }
        return writeValueSelections(kept);
    }

    private Map<Long, Long> toSelectionMap(Map<String, Object> raw) {
        Map<Long, Long> result = new LinkedHashMap<>();
        if (raw == null) {
            return result;
        }
        for (Map.Entry<String, Object> entry : raw.entrySet()) {
            Long axisId = asLong(entry.getKey());
            Long optionId = asLong(entry.getValue());
            if (axisId == null || optionId == null) continue;
            result.put(axisId, optionId);
        }
        return result;
    }

    private Map<Long, Long> parseValueSelections(String json) {
        Map<Long, Long> result = new LinkedHashMap<>();
        if (!StringUtils.hasText(json) || "{}".equals(json.trim())) {
            return result;
        }
        try {
            Map<String, Object> raw = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            if (raw == null) {
                return result;
            }
            for (Map.Entry<String, Object> entry : raw.entrySet()) {
                Long axisId = asLong(entry.getKey());
                Long optionId = asLong(entry.getValue());
                if (axisId == null || optionId == null) continue;
                result.put(axisId, optionId);
            }
            return result;
        } catch (Exception e) {
            throw new IllegalArgumentException("价值观数据格式错误，须为 JSON 对象（价值观轴ID -> 档位ID）");
        }
    }

    private String writeValueSelections(Map<Long, Long> selections) {
        Map<String, Object> raw = new LinkedHashMap<>();
        selections.forEach((axisId, optionId) -> raw.put(String.valueOf(axisId), optionId));
        return writeValue(raw);
    }

    private void validate(Character character) {
        if (!StringUtils.hasText(character.getName())) throw new IllegalArgumentException("角色姓名不能为空");
        character.setName(character.getName().trim());
        if (!StringUtils.hasText(character.getCode())) {
            character.setCode("CHAR" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
        }
        character.setCode(character.getCode().trim());
        var codeQuery = Wrappers.lambdaQuery(Character.class).eq(Character::getCode, character.getCode());
        if (character.getId() != null) codeQuery.ne(Character::getId, character.getId());
        if (characterMapper.selectCount(codeQuery) > 0) {
            throw new IllegalArgumentException("角色代码已存在：" + character.getCode());
        }
        character.setUnitRank(UnitRank.normalize(character.getUnitRank()));
        if (character.getRaceId() != null && raceMapper.selectById(character.getRaceId()) == null) {
            throw new IllegalArgumentException("种族不存在，ID: " + character.getRaceId());
        }
        if (character.getCultureId() == null) throw new IllegalArgumentException("角色必须选择一个所属文化");
        if (cultureMapper.selectById(character.getCultureId()) == null) {
            throw new IllegalArgumentException("所属文化不存在，ID: " + character.getCultureId());
        }
        // 信仰至多一个且可为空；非空时校验信仰存在
        if (character.getFaithId() != null && faithMapper.selectById(character.getFaithId()) == null) {
            throw new IllegalArgumentException("信仰不存在，ID: " + character.getFaithId());
        }
        // 价值观：按当前文化 / 信仰推导可用轴与可用档位，已关闭的轴与越界档位自动剔除
        character.setValueSelections(validateValueSelections(character));
        String beliefs = character.getValueBeliefs();
        character.setValueBeliefs(StringUtils.hasText(beliefs) ? beliefs.trim() : null);
        // 性别规范为枚举：空值/历史中文写法统一为 MALE/FEMALE/UNDEFINED
        character.setGender(CharacterGender.normalize(character.getGender()));

        List<Long> factionIds = parseIds(character.getFactionIds(), "所属阵营");
        requireFactions(factionIds);
        character.setFactionIds(writeIds(new LinkedHashSet<>(factionIds)));

        List<Long> identityIds = parseIds(character.getIdentityIds(), "身份");
        for (Long id : identityIds) library.getIdentity(id);
        character.setIdentityIds(writeIds(new LinkedHashSet<>(identityIds)));

        List<Long> traitIds = parseIds(character.getTraitIds(), "特质");
        for (Long id : traitIds) library.getTrait(id);
        character.setTraitIds(writeIds(new LinkedHashSet<>(traitIds)));
        validateTraitConflicts(traitIds);

        if (character.getCareerId() == null) throw new IllegalArgumentException("请选择一个职业");
        CharacterCareer career = library.getCareer(character.getCareerId());

        if (character.getAmbitionId() != null) library.getAmbition(character.getAmbitionId());
        character.setGoalProgress(normalizeGoalProgress(character));
        GoalProgressSummary summary = summarizeGoalProgress(character.getGoalProgress(), character.getAmbitionId());
        character.setSmallGoalCompletions(summary.smallCount());
        character.setFinalGoalCompleted(summary.finalCompleted());
        character.setAmbitionLevel(CharacterAmbitionLevel.levelOf(summary.renown()));

        character.setCareerSkills(validateSkillMap(character.getCareerSkills(),
                CharacterSkillNode.OWNER_CAREER, character.getCareerId(), "职业技能"));
        if (character.getLegendId() != null) {
            if (UnitRank.indexOf(character.getUnitRank()) < UnitRank.indexOf(UnitRank.LEGENDARY)) {
                throw new IllegalArgumentException("只有传奇及以上位阶的角色才能选择传奇类型");
            }
            library.getLegend(character.getLegendId());
            character.setLegendSkills(validateSkillMap(character.getLegendSkills(),
                    CharacterSkillNode.OWNER_LEGEND, character.getLegendId(), "传奇技能"));
        } else {
            if (StringUtils.hasText(character.getLegendSkills())
                    && !"{}".equals(character.getLegendSkills().trim())) {
                throw new IllegalArgumentException("未选择传奇类型时不能配置传奇技能");
            }
            character.setLegendSkills("{}");
        }

        List<Long> perkIds = parseIds(character.getPerkIds(), "理念特技");
        int[] slotTable = com.fantasy.world.util.GlobalConfigRuntime.perkSlots();
        int rankIndex = UnitRank.indexOf(character.getUnitRank());
        int slots = rankIndex > 0 && rankIndex <= slotTable.length ? slotTable[rankIndex - 1] : 0;
        if (perkIds.size() > slots) {
            throw new IllegalArgumentException("当前位阶最多可配置 " + slots + " 个理念特技");
        }
        for (Long id : perkIds) library.getPerk(id);
        character.setPerkIds(writeIds(new LinkedHashSet<>(perkIds)));

        IdeologyValues ideology = computeIdeology(character);
        validateLegendRestrictions(character, ideology);
        validatePerkRestrictions(character, perkIds, ideology);
    }

    private void validateTraitConflicts(List<Long> traitIds) {
        Set<Long> selected = new LinkedHashSet<>(traitIds);
        for (Long id : traitIds) {
            CharacterTrait trait = library.getTrait(id);
            for (Long conflict : parseIds(trait.getConflictIds(), "互斥特质")) {
                if (selected.contains(conflict)) {
                    throw new IllegalArgumentException("特质「" + trait.getName() + "」与已选特质不能同时拥有");
                }
            }
        }
    }

    private String validateSkillMap(String json, String ownerType, Long ownerId, String label) {
        Map<Long, Integer> levels = parseSkillLevels(json, label);
        Map<Long, CharacterSkillNode> nodes = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> entry : levels.entrySet()) {
            CharacterSkillNode node = library.getSkillNode(entry.getKey());
            if (!ownerType.equals(node.getOwnerType()) || !Objects.equals(ownerId, node.getOwnerId())) {
                throw new IllegalArgumentException(label + "节点不属于当前职业或传奇类型");
            }
            if (entry.getValue() < 1 || entry.getValue() > node.getMaxLevel()) {
                throw new IllegalArgumentException("技能「" + node.getName() + "」的加点等级须在 1~" + node.getMaxLevel() + " 之间");
            }
            nodes.put(node.getId(), node);
        }
        for (CharacterSkillNode node : nodes.values()) {
            Map<Long, Integer> requirements = parsePreLevelRequirements(node.getPreLevelRequirements(), "前置等级需求");
            for (Long preId : parseIds(node.getPreIds(), "前置技能")) {
                int required = requirements.getOrDefault(preId, 1);
                Integer preLevel = levels.get(preId);
                if (preLevel == null || preLevel < required) {
                    throw new IllegalArgumentException("技能「" + node.getName() + "」需要前置技能「"
                            + library.getSkillNode(preId).getName() + "」达到 Lv" + required);
                }
            }
        }
        return writeSkillLevels(levels);
    }

    private void validateLegendRestrictions(Character character, IdeologyValues ideology) {
        if (character.getLegendId() == null) return;
        CharacterLegend legend = library.getLegend(character.getLegendId());
        List<Long> races = parseIds(legend.getAllowedRaceIds(), "传奇类型限制种族");
        if (!races.isEmpty() && !races.contains(character.getRaceId())) {
            throw new IllegalArgumentException("传奇类型「" + legend.getName() + "」不允许当前种族");
        }
        List<Long> careers = parseIds(legend.getAllowedCareerIds(), "传奇类型限制职业");
        if (!careers.isEmpty() && !careers.contains(character.getCareerId())) {
            throw new IllegalArgumentException("传奇类型「" + legend.getName() + "」不允许当前职业");
        }
        if (com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled()
                && !ideology.satisfies(legend.getMinDestruction(), legend.getMinFusion(), legend.getMinOrder(),
                legend.getMinReason(), legend.getMinNature())) {
            throw new IllegalArgumentException("角色理念尚未满足传奇类型「" + legend.getName() + "」的要求");
        }
    }

    private void validatePerkRestrictions(Character character, List<Long> perkIds, IdeologyValues ideology) {
        for (Long id : perkIds) {
            CharacterPerk perk = library.getPerk(id);
            List<Long> races = parseIds(perk.getAllowedRaceIds(), "特技限制种族");
            if (!races.isEmpty() && !races.contains(character.getRaceId())) {
                throw new IllegalArgumentException("理念特技「" + perk.getName() + "」不允许当前种族");
            }
            List<Long> careers = parseIds(perk.getRequiredCareerIds(), "特技限制职业");
            if (!careers.isEmpty() && !careers.contains(character.getCareerId())) {
                throw new IllegalArgumentException("理念特技「" + perk.getName() + "」需要指定职业");
            }
            List<Long> legends = parseIds(perk.getRequiredLegendIds(), "特技限制传奇类型");
            if (!legends.isEmpty() && (character.getLegendId() == null || !legends.contains(character.getLegendId()))) {
                throw new IllegalArgumentException("理念特技「" + perk.getName() + "」需要指定传奇类型");
            }
            if (com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled()
                    && !ideology.satisfies(perk.getMinDestruction(), perk.getMinFusion(), perk.getMinOrder(),
                    perk.getMinReason(), perk.getMinNature())) {
                throw new IllegalArgumentException("角色理念尚未满足理念特技「" + perk.getName() + "」的要求");
            }
        }
    }

    // ==================== 理念汇总 ====================

    private void applyIdeology(Character character) {
        GoalProgressSummary summary;
        if (StringUtils.hasText(character.getGoalProgress())) {
            summary = summarizeGoalProgress(character.getGoalProgress(), character.getAmbitionId());
        } else {
            int storedLevel = CharacterAmbitionLevel.normalize(
                    character.getAmbitionLevel() == null ? 0 : character.getAmbitionLevel());
            int[] thresholds = com.fantasy.world.util.GlobalConfigRuntime.ambitionThresholds();
            int fallbackRenown = storedLevel == 0 || storedLevel > thresholds.length
                    ? 0 : thresholds[storedLevel - 1];
            summary = new GoalProgressSummary(n(character.getSmallGoalCompletions()),
                    Boolean.TRUE.equals(character.getFinalGoalCompleted()), fallbackRenown);
        }
        character.setAmbitionLevel(CharacterAmbitionLevel.levelOf(summary.renown()));
        character.setIdeology(computeIdeology(character));
    }

    private IdeologyValues computeIdeology(Character character) {
        IdeologyValues result = new IdeologyValues();
        if (!com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled()) {
            return result;
        }
        if (character.getCareerId() != null) {
            addSkillEffects(result, character.getCareerSkills(), CharacterSkillNode.OWNER_CAREER, character.getCareerId());
        }
        if (character.getLegendId() != null) {
            addSkillEffects(result, character.getLegendSkills(), CharacterSkillNode.OWNER_LEGEND, character.getLegendId());
        }
        // 价值观：所选尺度产生的五项理念增减，与阵营口径一致
        addValueEffects(result, character.getValueSelections());
        if (character.getRaceId() != null) {
            Race race = raceService.getById(character.getRaceId());
            if (race != null && race.getTraits() != null) {
                for (RaceTrait trait : race.getTraits()) {
                    result.add(new IdeologyValues(n(trait.getDestruction()), n(trait.getFusion()),
                            n(trait.getOrder()), n(trait.getReason()), n(trait.getNature())));
                }
            }
        }
        for (Long id : parseIds(character.getIdentityIds(), "身份")) {
            CharacterIdentity identity = library.getIdentity(id);
            result.add(new IdeologyValues(n(identity.getEffectDestruction()), n(identity.getEffectFusion()),
                    n(identity.getEffectOrder()), n(identity.getEffectReason()), n(identity.getEffectNature())));
        }
        for (Long id : parseIds(character.getTraitIds(), "特质")) {
            CharacterTrait trait = library.getTrait(id);
            result.add(new IdeologyValues(n(trait.getEffectDestruction()), n(trait.getEffectFusion()),
                    n(trait.getEffectOrder()), n(trait.getEffectReason()), n(trait.getEffectNature())));
        }
        for (Long id : parseIds(character.getPerkIds(), "理念特技")) {
            CharacterPerk perk = library.getPerk(id);
            result.add(new IdeologyValues(n(perk.getEffectDestruction()), n(perk.getEffectFusion()),
                    n(perk.getEffectOrder()), n(perk.getEffectReason()), n(perk.getEffectNature())));
        }
        if (character.getAmbitionId() != null) {
            CharacterAmbition ambition = library.getAmbition(character.getAmbitionId());
            List<Map<String, Object>> levels = parseLevelEffects(ambition.getLevelEffects());
            int level = CharacterAmbitionLevel.normalize(character.getAmbitionLevel() == null ? 0 : character.getAmbitionLevel());
            if (level >= 1 && level <= levels.size()) {
                Map<String, Object> effects = levels.get(level - 1);
                result.add(new IdeologyValues(asInt(effects.get("destruction")), asInt(effects.get("fusion")),
                        asInt(effects.get("order")), asInt(effects.get("reason")), asInt(effects.get("nature"))));
            }
        }
        return result;
    }

    private void addSkillEffects(IdeologyValues result, String json, String ownerType, Long ownerId) {
        for (Map.Entry<Long, Integer> entry : parseSkillLevels(json, "技能加点").entrySet()) {
            CharacterSkillNode node = library.getSkillNode(entry.getKey());
            if (!ownerType.equals(node.getOwnerType()) || !Objects.equals(ownerId, node.getOwnerId())) continue;
            result.addScaled(new IdeologyValues(n(node.getEffectDestruction()), n(node.getEffectFusion()),
                    n(node.getEffectOrder()), n(node.getEffectReason()), n(node.getEffectNature())), entry.getValue());
        }
    }

    /** 价值观档位的五项理念增减（每档合计为 0，只在理念之间重新分配） */
    private void addValueEffects(IdeologyValues result, String json) {
        for (Long optionId : parseValueSelections(json).values()) {
            ValueOption option = valueOptionMapper.selectById(optionId);
            if (option == null) continue;
            result.add(new IdeologyValues(n(option.getDestruction()), n(option.getFusion()),
                    n(option.getOrder()), n(option.getReason()), n(option.getNature())));
        }
    }

    // ==================== 目标进度 ====================

    /**
     * 按当前野心重新整理目标进度：仅保留野心定义内的小目标索引；
     * 切换野心时旧进度作废，避免目标错位。
     */
    private String normalizeGoalProgress(Character character) {
        Long ambitionId = character.getAmbitionId();
        if (ambitionId == null) return "{}";
        CharacterAmbition ambition = library.getAmbition(ambitionId);
        int smallCount = parseGoalList(ambition.getSmallGoals()).size();
        Map<String, Object> raw = parseJsonObject(character.getGoalProgress(), "目标进度");
        Long storedAmbitionId = asLong(raw.get("ambitionId"));
        Map<String, Object> smallSource = asObjectMap(raw.get("small"));
        Map<String, Object> finalSource = asObjectMap(raw.get("final"));
        if (!Objects.equals(storedAmbitionId, ambitionId)) {
            smallSource = new LinkedHashMap<>();
            finalSource = new LinkedHashMap<>();
        }
        Map<String, Object> small = new LinkedHashMap<>();
        for (int i = 0; i < smallCount; i++) {
            small.put(String.valueOf(i), normalizeGoalEntry(smallSource.get(String.valueOf(i))));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ambitionId", ambitionId);
        result.put("small", small);
        result.put("final", normalizeGoalEntry(finalSource));
        return writeValue(result);
    }

    /** 声望经验 = 每个已完成目标的完成次数 × 野心库中该目标的 experience。 */
    private GoalProgressSummary summarizeGoalProgress(String json, Long ambitionId) {
        Map<String, Object> raw = parseJsonObject(json, "目标进度");
        List<Map<String, Object>> goals = new ArrayList<>();
        Map<String, Object> finalGoal = new LinkedHashMap<>();
        if (ambitionId != null) {
            CharacterAmbition ambition = library.getAmbition(ambitionId);
            goals = parseGoalList(ambition.getSmallGoals());
            finalGoal = parseJsonObject(ambition.getFinalGoal(), "终极目标");
        }
        int smallCount = 0;
        int renown = 0;
        for (Map.Entry<String, Object> item : asObjectMap(raw.get("small")).entrySet()) {
            Map<String, Object> progress = asObjectMap(item.getValue());
            if (!isGoalCompleted(progress)) continue;
            int count = Math.max(0, asInt(progress.get("count")));
            smallCount += count;
            try {
                int index = Integer.parseInt(item.getKey());
                if (index >= 0 && index < goals.size()) {
                    renown += count * Math.max(0, asInt(goals.get(index).get("experience")));
                }
            } catch (NumberFormatException ignored) {
                // 非法索引不参与声望计算
            }
        }
        Map<String, Object> finalProgress = asObjectMap(raw.get("final"));
        boolean finalCompleted = isGoalCompleted(finalProgress);
        if (finalCompleted) {
            int count = Math.max(0, asInt(finalProgress.get("count")));
            renown += count * Math.max(0, asInt(finalGoal.get("experience")));
        }
        return new GoalProgressSummary(smallCount, finalCompleted, renown);
    }

    private Map<String, Object> normalizeGoalEntry(Object raw) {
        Map<String, Object> source = asObjectMap(raw);
        boolean completed = isGoalCompleted(source);
        int count = Math.max(0, Math.min(20, asInt(source.get("count"))));
        if (completed && count == 0) count = 1;
        if (!completed) count = 0;
        String note = source.get("note") == null ? "" : String.valueOf(source.get("note")).trim();
        if (note.length() > 200) note = note.substring(0, 200);
        if (!completed) note = "";
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("completed", completed);
        result.put("count", count);
        result.put("note", note);
        return result;
    }

    private boolean isGoalCompleted(Map<String, Object> entry) {
        Object value = entry.get("completed");
        if (value instanceof Boolean) return Boolean.TRUE.equals(value);
        if (value instanceof Number) return ((Number) value).intValue() != 0;
        String text = String.valueOf(value);
        return "true".equalsIgnoreCase(text) || "1".equals(text);
    }

    private Map<String, Object> parseJsonObject(String json, String label) {
        if (!StringUtils.hasText(json)) return new LinkedHashMap<>();
        try {
            Map<String, Object> parsed = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            return parsed == null ? new LinkedHashMap<>() : parsed;
        } catch (Exception e) {
            throw new IllegalArgumentException(label + "数据格式错误，须为 JSON 对象");
        }
    }

    private List<Map<String, Object>> parseGoalList(String json) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            List<Map<String, Object>> parsed = objectMapper.readValue(json,
                    new TypeReference<List<Map<String, Object>>>() {});
            return parsed == null ? new ArrayList<>() : parsed;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private Map<String, Object> asObjectMap(Object value) {
        if (!(value instanceof Map)) return new LinkedHashMap<>();
        return objectMapper.convertValue(value, new TypeReference<Map<String, Object>>() {});
    }

    private record GoalProgressSummary(int smallCount, boolean finalCompleted, int renown) {}

    // ==================== 工具 ====================

    private void requireFactions(List<Long> ids) {
        if (ids.isEmpty()) return;
        List<Faction> found = factionMapper.selectBatchIds(new LinkedHashSet<>(ids));
        if (found == null || found.size() != new LinkedHashSet<>(ids).size()) {
            throw new IllegalArgumentException("所属阵营ID存在无效项");
        }
    }

    private int nextOrder() {
        return characterMapper.selectList(null).stream().map(Character::getSortOrder)
                .filter(Objects::nonNull).mapToInt(Integer::intValue).max().orElse(0) + 10;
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

    private String writeIds(Set<Long> ids) {
        return writeValue(new ArrayList<>(ids));
    }

    private Map<Long, Integer> parseSkillLevels(String json, String label) {
        Map<Long, Integer> result = new LinkedHashMap<>();
        if (!StringUtils.hasText(json) || "{}".equals(json.trim())) return result;
        try {
            Map<String, Object> raw = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            if (raw == null) return result;
            for (Map.Entry<String, Object> entry : raw.entrySet()) {
                Long id = Long.valueOf(entry.getKey());
                int level = asInt(entry.getValue());
                if (level <= 0) continue;
                result.put(id, level);
            }
            return result;
        } catch (Exception e) {
            throw new IllegalArgumentException(label + "数据格式错误，须为 JSON 对象");
        }
    }

    private String writeSkillLevels(Map<Long, Integer> levels) {
        Map<String, Integer> raw = new LinkedHashMap<>();
        levels.forEach((id, level) -> raw.put(String.valueOf(id), level));
        return writeValue(raw);
    }

    private Map<Long, Integer> parsePreLevelRequirements(String json, String label) {
        Map<Long, Integer> result = new LinkedHashMap<>();
        if (!StringUtils.hasText(json) || "{}".equals(json.trim())) return result;
        try {
            Map<String, Object> raw = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            if (raw == null) return result;
            for (Map.Entry<String, Object> entry : raw.entrySet()) {
                Long id = Long.valueOf(entry.getKey());
                int level = asInt(entry.getValue());
                if (level > 0) result.put(id, level);
            }
            return result;
        } catch (Exception e) {
            throw new IllegalArgumentException(label + "数据格式错误，须为 JSON 对象");
        }
    }

    private List<Map<String, Object>> parseLevelEffects(String json) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            List<Map<String, Object>> rows = objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
            return rows == null ? new ArrayList<>() : rows;
        } catch (Exception e) {
            throw new IllegalArgumentException("野心等级影响数据格式错误");
        }
    }

    private String writeValue(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("序列化角色数据失败");
        }
    }

    private int n(Integer value) {
        return value == null ? 0 : value;
    }

    private int asInt(Object value) {
        if (value instanceof Number) return ((Number) value).intValue();
        if (value == null) return 0;
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("数值格式错误：" + value);
        }
    }

    private Long asLong(Object value) {
        if (value instanceof Number) return ((Number) value).longValue();
        if (value == null) return null;
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("数值格式错误：" + value);
        }
    }
}
