package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.common.Era;
import com.fantasy.world.dto.FactionCultureConfig;
import com.fantasy.world.dto.FactionCultureUpdate;
import com.fantasy.world.dto.FactionFaithConfig;
import com.fantasy.world.dto.FactionFaithUpdate;
import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.CultureReference;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.FactionFaithReference;
import com.fantasy.world.entity.FactionTech;
import com.fantasy.world.entity.FactionValue;
import com.fantasy.world.entity.Faith;
import com.fantasy.world.entity.FaithSect;
import com.fantasy.world.entity.PolityNode;
import com.fantasy.world.entity.TechNode;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.entity.ValueOption;
import com.fantasy.world.mapper.CultureMapper;
import com.fantasy.world.mapper.CultureReferenceMapper;
import com.fantasy.world.mapper.FactionDiplomacyActionMapper;
import com.fantasy.world.mapper.FactionDiplomacyMapper;
import com.fantasy.world.mapper.FactionFaithMapper;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.mapper.FactionTechMapper;
import com.fantasy.world.mapper.FactionValueMapper;
import com.fantasy.world.mapper.FaithMapper;
import com.fantasy.world.mapper.FaithSectMapper;
import com.fantasy.world.mapper.PolityNodeMapper;
import com.fantasy.world.mapper.TechNodeMapper;
import com.fantasy.world.mapper.ValueAxisMapper;
import com.fantasy.world.mapper.ValueOptionMapper;
import com.fantasy.world.service.AllianceService;
import com.fantasy.world.service.FactionService;
import com.fantasy.world.service.FactionRaceService;
import com.fantasy.world.service.WorldEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 阵营业务实现（含科技树加成与选择校验）
 */
@Service
@RequiredArgsConstructor
public class FactionServiceImpl implements FactionService {

    private static final String[] IDEOLOGY_LABELS = {"毁灭", "融合", "秩序", "理性", "自然"};

    /** 文化态度：官方 / 认可 / 容忍 / 反对 */
    private static final Set<String> ATTITUDES = new HashSet<>(
            java.util.Arrays.asList("OFFICIAL", "RECOGNIZED", "TOLERATED", "OPPOSED"));

    /** 信仰态度：国教 / 认可 / 容忍 / 反对 / 清除 */
    private static final Set<String> FAITH_ATTITUDES = new HashSet<>(
            java.util.Arrays.asList("STATE", "RECOGNIZED", "TOLERATED", "OPPOSED", "BANNED"));

    private final FactionMapper factionMapper;
    private final FactionTechMapper factionTechMapper;
    private final PolityNodeMapper polityNodeMapper;
    private final TechNodeMapper techNodeMapper;
    private final FactionValueMapper factionValueMapper;
    private final ValueAxisMapper valueAxisMapper;
    private final ValueOptionMapper valueOptionMapper;
    private final FactionRaceService factionRaceService;
    private final CultureReferenceMapper cultureReferenceMapper;
    private final CultureMapper cultureMapper;
    private final FactionValueScopeService factionValueScopeService;
    private final FactionFaithMapper factionFaithMapper;
    private final FactionDiplomacyMapper factionDiplomacyMapper;
    private final FactionDiplomacyActionMapper factionDiplomacyActionMapper;
    private final FaithSectMapper faithSectMapper;
    private final FaithMapper faithMapper;
    private final AllianceService allianceService;
    private final WorldEventService worldEventService;
    private final ObjectMapper objectMapper;

    @Override
    public List<Faction> listAll() {
        LambdaQueryWrapper<Faction> query = Wrappers.lambdaQuery(Faction.class)
                .orderByAsc(Faction::getId);
        List<Faction> factions = factionMapper.selectList(query);
        factions.forEach(this::enrich);
        return factions;
    }

    @Override
    public Faction getById(Long id) {
        Faction faction = factionMapper.selectById(id);
        enrich(faction);
        return faction;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Faction create(Faction faction) {
        validate(faction);
        faction.setId(null);
        factionMapper.insert(faction);
        return getById(faction.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Faction update(Long id, Faction faction) {
        if (factionMapper.selectById(id) == null) {
            throw new IllegalArgumentException("阵营不存在，ID: " + id);
        }
        validate(faction);
        validatePolityRefs(faction);
        faction.setId(id);
        factionMapper.updateById(faction);
        return getById(id);
    }

    /**
     * 校验阵营选择的政体节点是否满足其时代 / 所需科技 / 理念下限限制。
     * 有效理念口径：已选政体节点贡献 + 已研发科技产出（价值观增减合计为 0，不影响）。
     */
    private void validatePolityRefs(Faction faction) {
        List<Long> nodeIds = new ArrayList<>();
        addIfPresent(nodeIds, faction.getOrganizationFormId());
        addIfPresent(nodeIds, faction.getPowerSystemId());
        addIfPresent(nodeIds, faction.getCouncilSystemId());
        if (nodeIds.isEmpty()) {
            return;
        }
        List<PolityNode> nodes = polityNodeMapper.selectBatchIds(nodeIds);
        Map<Long, PolityNode> nodeMap = nodes.stream()
                .collect(Collectors.toMap(PolityNode::getId, Function.identity(), (a, b) -> a));

        // 有效理念：三个政体节点贡献 + 已研发科技产出
        int[] effective = new int[IDEOLOGY_LABELS.length];
        for (Long nodeId : nodeIds) {
            PolityNode node = nodeMap.get(nodeId);
            if (node == null) continue;
            effective[0] += nvl(node.getDestruction());
            effective[1] += nvl(node.getFusion());
            effective[2] += nvl(node.getOrder());
            effective[3] += nvl(node.getReason());
            effective[4] += nvl(node.getNature());
        }
        Set<Long> researched = new HashSet<>();
        if (faction.getId() != null) {
            List<FactionTech> links = factionTechMapper.selectList(
                    Wrappers.lambdaQuery(FactionTech.class).eq(FactionTech::getFactionId, faction.getId()));
            links.forEach(l -> researched.add(l.getTechId()));
            if (!links.isEmpty()) {
                List<Long> techIds = links.stream().map(FactionTech::getTechId).collect(Collectors.toList());
                for (TechNode tech : techNodeMapper.selectBatchIds(techIds)) {
                    for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
                        effective[i] += tech.effect(i);
                    }
                }
            }
        }
        if (faction.getId() != null) {
            int[] allianceBonus = allianceService.ideologyBonus(faction.getId());
            for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
                effective[i] += allianceBonus[i];
            }
        }
        String currentEra = Era.eraOf(socialSum(effective));

        for (Long nodeId : nodeIds) {
            PolityNode node = nodeMap.get(nodeId);
            if (node == null) {
                throw new IllegalArgumentException("政体节点不存在: " + nodeId);
            }
            String era = node.getEra() == null ? Era.TRIBE : node.getEra();
            if (Era.indexOf(era) > Era.indexOf(currentEra)) {
                throw new IllegalArgumentException("政体「" + node.getName() + "」属于" + Era.nameOf(era)
                        + "时代，阵营当前为" + Era.nameOf(currentEra) + "时代，尚不可选");
            }
            for (Long techId : parseIds(node.getReqTechIds())) {
                if (!researched.contains(techId)) {
                    TechNode tech = techNodeMapper.selectById(techId);
                    throw new IllegalArgumentException("政体「" + node.getName() + "」需要先研发科技："
                            + (tech == null ? techId : tech.getName()));
                }
            }
            for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
                Integer min = node.minLimit(i);
                if (min != null && effective[i] < min) {
                    throw new IllegalArgumentException("政体「" + node.getName() + "」要求"
                            + IDEOLOGY_LABELS[i] + "至少 " + min + " 点（当前 " + effective[i] + "）");
                }
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        factionTechMapper.deleteByFactionId(id);
        factionValueMapper.deleteByFactionId(id);
        factionRaceService.deleteByFactionId(id);
        cultureReferenceMapper.deleteByFactionId(id);
        factionFaithMapper.deleteByFactionId(id);
        factionDiplomacyMapper.deleteByFactionId(id);
        factionDiplomacyActionMapper.deleteByFactionId(id);
        allianceService.deleteByFaction(id);
        worldEventService.deleteByFaction(id);
        factionMapper.deleteById(id);
    }

    /**
     * 设置阵营已研发科技：按拓扑序重放全部选择，
     * 每一步都检查前置科技是否已选、有效理念是否满足区间限制。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Faction setTechs(Long id, List<Long> techIds) {
        Faction faction = factionMapper.selectById(id);
        if (faction == null) {
            throw new IllegalArgumentException("阵营不存在，ID: " + id);
        }

        List<Long> ids = techIds == null ? new ArrayList<>()
                : techIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<TechNode> all = techNodeMapper.selectList(null);
        Map<Long, TechNode> nodeMap = all.stream()
                .collect(Collectors.toMap(TechNode::getId, Function.identity(), (a, b) -> a));

        Set<Long> selected = new HashSet<>(ids);
        for (Long techId : ids) {
            if (!nodeMap.containsKey(techId)) {
                throw new IllegalArgumentException("科技不存在: " + techId);
            }
        }

        // 有效理念起点 = 三个政体节点的理念贡献（基础理念字段已不再参与计算）
        int[] effective = polityContribution(faction);
        Set<Long> visited = new HashSet<>();
        Set<Long> visiting = new HashSet<>();
        List<Long> order = new ArrayList<>();
        for (Long techId : ids) {
            visit(techId, selected, nodeMap, effective, visited, visiting, order, nvl(faction.getManualSocialDevelopment()));
        }

        factionTechMapper.deleteByFactionId(id);
        for (Long techId : order) {
            FactionTech link = new FactionTech();
            link.setFactionId(id);
            link.setTechId(techId);
            factionTechMapper.insert(link);
        }
        return getById(id);
    }

    /**
     * 设置阵营价值观：支持一次只提交一条轴的选择，仅替换提交中涉及的轴，其他轴保持不变。
     * 每条提交的轴只能选一档；空列表表示清空全部选择。
     * 尺度增减合计恒为 0，因此不会改变社会发展度。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Faction setValues(Long id, List<Long> optionIds) {
        Faction faction = factionMapper.selectById(id);
        if (faction == null) {
            throw new IllegalArgumentException("阵营不存在，ID: " + id);
        }

        List<Long> ids = optionIds == null ? new ArrayList<>()
                : optionIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            factionValueMapper.deleteByFactionId(id);
            return getById(id);
        }

        Map<Long, ValueAxis> axisMap = applicableAxes(id).stream()
                .collect(Collectors.toMap(ValueAxis::getId, Function.identity(), (a, b) -> a));
        Map<Long, Set<Long>> allowed = factionValueScopeService.allowedOptionIdsByAxis(id);
        List<ValueOption> options = valueOptionMapper.selectBatchIds(ids);
        if (options.size() != ids.size()) {
            throw new IllegalArgumentException("价值观尺度不存在");
        }

        Set<Long> chosenAxes = new HashSet<>();
        for (ValueOption option : options) {
            ValueAxis axis = option.getAxisId() == null ? null : axisMap.get(option.getAxisId());
            if (axis == null) {
                throw new IllegalArgumentException("尺度「" + option.getName() + "」不适用于该阵营");
            }
            // 时代限制：阵营时代须不低于该价值观轴的时代
            String axisEra = axis.getEra() == null ? Era.TRIBE : axis.getEra();
            String factionEra = currentEraOf(faction);
            if (Era.indexOf(axisEra) > Era.indexOf(factionEra)) {
                throw new IllegalArgumentException("价值观轴「" + axis.getName() + "」属于" + Era.nameOf(axisEra)
                        + "时代，阵营当前为" + Era.nameOf(factionEra) + "时代，尚不可选");
            }
            if (!factionValueScopeService.isAllowed(allowed, axis.getId(), option.getId())) {
                throw new IllegalArgumentException("尺度「" + option.getName() + "」不在该阵营可用范围内（含主流 / 官方文化、"
                        + "官方信仰及所属联盟目的特有轴）");
            }
            if (!chosenAxes.add(axis.getId())) {
                throw new IllegalArgumentException("价值观轴「" + axis.getName() + "」只能选择一档尺度");
            }
        }

        factionValueMapper.deleteByFactionIdAndAxisIds(id, new ArrayList<>(chosenAxes));
        for (Long optionId : ids) {
            ValueOption option = options.stream()
                    .filter(item -> optionId.equals(item.getId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("价值观尺度不存在: " + optionId));
            FactionValue link = new FactionValue();
            link.setFactionId(id);
            link.setAxisId(option.getAxisId());
            link.setOptionId(optionId);
            factionValueMapper.insert(link);
        }
        return getById(id);
    }

    @Override
    public FactionCultureConfig getCultures(Long id) {
        requireFaction(id);
        FactionCultureConfig config = new FactionCultureConfig();
        config.setMainCultureId(factionValueScopeService.resolveMainCultureId(id));
        List<CultureReference> refs = cultureReferenceMapper.selectList(
                Wrappers.lambdaQuery(CultureReference.class)
                        .eq(CultureReference::getFactionId, id)
                        .orderByAsc(CultureReference::getId));
        for (CultureReference ref : refs) {
            FactionCultureConfig.CultureItem item = new FactionCultureConfig.CultureItem();
            item.setCultureId(ref.getCultureId());
            item.setCultureName(cultureName(ref.getCultureId()));
            item.setRatio(ref.getRatio() == null ? 0 : ref.getRatio());
            item.setAttitude(ref.getAttitude());
            item.setNote(ref.getNote());
            config.getCultures().add(item);
        }
        return config;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionCultureConfig saveCultures(Long id, FactionCultureUpdate input) {
        requireFaction(id);
        if (input == null) {
            throw new IllegalArgumentException("文化配置不能为空");
        }

        // 校验并归一化：同一文化只保留一条；占比 0~100 且合计必须为 100；官方文化最多一个
        Map<Long, FactionCultureUpdate.CultureInput> items = new LinkedHashMap<>();
        boolean hasOfficial = false;
        int total = 0;
        List<FactionCultureUpdate.CultureInput> submitted = input.getCultures() == null
                ? new ArrayList<>() : input.getCultures();
        for (FactionCultureUpdate.CultureInput item : submitted) {
            if (item == null || item.getCultureId() == null) {
                continue;
            }
            Long cultureId = item.getCultureId();
            if (items.containsKey(cultureId)) {
                continue;
            }
            requireCulture(cultureId);
            Integer ratio = item.getRatio();
            if (ratio == null || ratio < 0 || ratio > 100) {
                throw new IllegalArgumentException("文化占比必须是 0~100 的整数：" + cultureName(cultureId));
            }
            total += ratio;
            String attitude = normalizeAttitude(item.getAttitude());
            if ("OFFICIAL".equals(attitude)) {
                if (hasOfficial) {
                    throw new IllegalArgumentException("官方文化只能设置一个");
                }
                hasOfficial = true;
            }
            item.setAttitude(attitude);
            items.put(cultureId, item);
        }
        if (!items.isEmpty() && total != 100) {
            throw new IllegalArgumentException("文化占比合计必须为 100%（当前 " + total + "%）");
        }

        cultureReferenceMapper.deleteByFactionId(id);
        for (FactionCultureUpdate.CultureInput item : items.values()) {
            CultureReference ref = new CultureReference();
            ref.setFactionId(id);
            ref.setCultureId(item.getCultureId());
            ref.setRatio(item.getRatio());
            // reference_level 是派生缓存，先统一写 PARTIAL，随后按占比与层级刷新
            ref.setReferenceLevel("PARTIAL");
            ref.setAttitude(item.getAttitude());
            ref.setNote(item.getNote());
            cultureReferenceMapper.insert(ref);
        }

        factionValueScopeService.refreshMainLevel(id);
        pruneInvalidCultureValues(id);
        return getCultures(id);
    }

    @Override
    public FactionFaithConfig getFaithConfig(Long id) {
        requireFaction(id);
        FactionFaithConfig config = new FactionFaithConfig();
        Long mainSectId = factionValueScopeService.resolveMainSectId(id);
        config.setMainSectId(mainSectId);
        List<FactionFaithReference> refs = factionFaithMapper.selectList(
                Wrappers.lambdaQuery(FactionFaithReference.class)
                        .eq(FactionFaithReference::getFactionId, id)
                        .orderByAsc(FactionFaithReference::getId));
        for (FactionFaithReference ref : refs) {
            FactionFaithConfig.FaithItem item = new FactionFaithConfig.FaithItem();
            item.setSectId(ref.getSectId());
            item.setSectName(sectName(ref.getSectId()));
            item.setFaithId(ref.getFaithId());
            item.setFaithName(faithNameOfSect(ref.getSectId()));
            item.setRatio(ref.getRatio() == null ? 0 : ref.getRatio());
            item.setAttitude(ref.getAttitude());
            item.setNote(ref.getNote());
            config.getFaiths().add(item);
        }
        if (mainSectId != null) {
            FaithSect mainSect = faithSectMapper.selectById(mainSectId);
            if (mainSect != null) {
                config.setMainFaithId(mainSect.getFaithId());
            }
        }
        return config;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionFaithConfig saveFaithConfig(Long id, FactionFaithUpdate input) {
        requireFaction(id);
        if (input == null) {
            throw new IllegalArgumentException("信仰配置不能为空");
        }
        Map<Long, FactionFaithUpdate.FaithInput> items = new LinkedHashMap<>();
        boolean hasState = false;
        int total = 0;
        List<FactionFaithUpdate.FaithInput> submitted = input.getFaiths() == null
                ? new ArrayList<>() : input.getFaiths();
        for (FactionFaithUpdate.FaithInput item : submitted) {
            if (item == null || item.getSectId() == null) {
                continue;
            }
            Long sectId = item.getSectId();
            if (items.containsKey(sectId)) {
                continue;
            }
            FaithSect sect = requireSect(sectId);
            Integer ratio = item.getRatio();
            if (ratio == null || ratio < 0 || ratio > 100) {
                throw new IllegalArgumentException("派系占比必须是 0~100 的整数：" + sect.getName());
            }
            total += ratio;
            String attitude = normalizeFaithAttitude(item.getAttitude());
            if ("STATE".equals(attitude)) {
                if (hasState) {
                    throw new IllegalArgumentException("国教只能设置一个");
                }
                hasState = true;
            }
            item.setAttitude(attitude);
            items.put(sectId, item);
        }
        if (!items.isEmpty() && total != 100) {
            throw new IllegalArgumentException("信仰占比合计必须为 100%（当前 " + total + "%）");
        }

        factionFaithMapper.deleteByFactionId(id);
        for (FactionFaithUpdate.FaithInput item : items.values()) {
            FactionFaithReference ref = new FactionFaithReference();
            ref.setFactionId(id);
            ref.setSectId(item.getSectId());
            ref.setFaithId(requireSect(item.getSectId()).getFaithId());
            ref.setRatio(item.getRatio());
            ref.setReferenceLevel("PARTIAL"); // 派生缓存，随后按占比与层级刷新
            ref.setAttitude(item.getAttitude());
            ref.setNote(item.getNote());
            factionFaithMapper.insert(ref);
        }

        factionValueScopeService.refreshMainSectLevel(id);
        pruneInvalidCultureValues(id);
        return getFaithConfig(id);
    }

    private static String normalizeAttitude(String attitude) {
        if (!StringUtils.hasText(attitude)) {
            return "RECOGNIZED";
        }
        String value = attitude.trim().toUpperCase(java.util.Locale.ROOT);
        if (!ATTITUDES.contains(value)) {
            throw new IllegalArgumentException("阵营态度只能是 OFFICIAL / RECOGNIZED / TOLERATED / OPPOSED");
        }
        return value;
    }

    /** 文化归属 / 态度变化后，清掉不再开放的轴及越界的尺度选择，避免隐藏选择继续计入社会发展 */
    private void pruneInvalidCultureValues(Long factionId) {
        factionValueScopeService.pruneClosedAxes(factionId);
        factionValueScopeService.pruneInvalidValues(factionId);
    }

    private Faction requireFaction(Long id) {
        Faction faction = factionMapper.selectById(id);
        if (faction == null) {
            throw new IllegalArgumentException("阵营不存在，ID: " + id);
        }
        return faction;
    }

    private void requireCulture(Long id) {
        if (cultureMapper.selectById(id) == null) {
            throw new IllegalArgumentException("文化不存在，ID: " + id);
        }
    }

    private FaithSect requireSect(Long id) {
        FaithSect sect = faithSectMapper.selectById(id);
        if (sect == null) {
            throw new IllegalArgumentException("派系不存在，ID: " + id);
        }
        return sect;
    }

    private String sectName(Long id) {
        if (id == null) {
            return null;
        }
        FaithSect sect = faithSectMapper.selectById(id);
        return sect == null ? null : sect.getName();
    }

    private String faithNameOfSect(Long sectId) {
        if (sectId == null) {
            return null;
        }
        FaithSect sect = faithSectMapper.selectById(sectId);
        if (sect == null || sect.getFaithId() == null) {
            return null;
        }
        Faith faith = faithMapper.selectById(sect.getFaithId());
        return faith == null ? "#" + sect.getFaithId() : faith.getName();
    }

    private static String normalizeFaithAttitude(String attitude) {
        if (!StringUtils.hasText(attitude)) {
            return "RECOGNIZED";
        }
        String value = attitude.trim().toUpperCase(java.util.Locale.ROOT);
        if (!FAITH_ATTITUDES.contains(value)) {
            throw new IllegalArgumentException("信仰态度只能是 STATE / RECOGNIZED / TOLERATED / OPPOSED / BANNED");
        }
        return value;
    }

    private String cultureName(Long id) {
        if (id == null) {
            return null;
        }
        Culture culture = cultureMapper.selectById(id);
        return culture == null ? null : culture.getName();
    }

    /** 当前阵营可选的价值观轴：通用轴 + 相关文化 / 信仰特有轴 + 所属联盟目的特有轴 */
    private List<ValueAxis> applicableAxes(Long factionId) {
        if (factionId == null) {
            return new ArrayList<>();
        }
        Set<Long> allowedIds = factionValueScopeService.allowedAxisIds(factionId);
        if (allowedIds.isEmpty()) {
            return new ArrayList<>();
        }
        return valueAxisMapper.selectList(Wrappers.lambdaQuery(ValueAxis.class)
                .in(ValueAxis::getId, allowedIds)
                .eq(ValueAxis::getEnabled, true));
    }

    /** 深度优先遍历：前置先于本节点结算，并在结算前检查限制 */
    private void visit(Long techId, Set<Long> selected, Map<Long, TechNode> nodeMap,
                       int[] effective, Set<Long> visited, Set<Long> visiting, List<Long> order,
                       int manualDevelopment) {
        if (visited.contains(techId)) {
            return;
        }
        if (!visiting.add(techId)) {
            throw new IllegalArgumentException("科技树存在循环依赖");
        }
        TechNode node = nodeMap.get(techId);
        if (node == null) {
            throw new IllegalArgumentException("科技不存在: " + techId);
        }
        for (Long preId : parseIds(node.getPreIds())) {
            if (!selected.contains(preId)) {
                TechNode pre = nodeMap.get(preId);
                throw new IllegalArgumentException(
                        "「" + node.getName() + "」需要前置科技：" + (pre == null ? preId : pre.getName()));
            }
            visit(preId, selected, nodeMap, effective, visited, visiting, order, manualDevelopment);
        }
    visiting.remove(techId);

    // 时代限制：阵营当前时代（由社会发展度推导）须不低于科技所属时代
    String era = node.getEra() == null ? Era.TRIBE : node.getEra();
    boolean ideologyEnabled = com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled();
    String currentEra = Era.eraOf(ideologyEnabled ? socialSum(effective) : manualDevelopment);
    if (Era.indexOf(era) > Era.indexOf(currentEra)) {
        throw new IllegalArgumentException("「" + node.getName() + "」属于" + Era.nameOf(era)
                + "时代，阵营当前为" + Era.nameOf(currentEra) + "时代，尚不可研发");
    }

    String failure = ideologyEnabled ? checkConstraints(node, effective) : null;
    if (failure != null) {
        throw new IllegalArgumentException("「" + node.getName() + "」" + failure);
    }
        for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
            effective[i] += node.effect(i);
        }
        visited.add(techId);
        order.add(techId);
    }

    /** 返回限制不满足的说明，null 表示通过（只判断下限，不设上限） */
    private String checkConstraints(TechNode node, int[] effective) {
        for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
            Integer min = node.minLimit(i);
            if (min != null && effective[i] < min) {
                return IDEOLOGY_LABELS[i] + "至少需要 " + min + " 点（当前 " + effective[i] + "）";
            }
        }
        return null;
    }

    /** 为阵营附加政体贡献与科技加成；社会发展度由实体 getter 合并计算 */
    private void enrich(Faction faction) {
        if (faction == null) {
            return;
        }
        int[] polity = polityContribution(faction);
        faction.setPolityDestruction(polity[0]);
        faction.setPolityFusion(polity[1]);
        faction.setPolityOrder(polity[2]);
        faction.setPolityReason(polity[3]);
        faction.setPolityNature(polity[4]);

        List<FactionTech> links = factionTechMapper.selectList(
                Wrappers.lambdaQuery(FactionTech.class).eq(FactionTech::getFactionId, faction.getId()));
        List<Long> ids = links.stream().map(FactionTech::getTechId).collect(Collectors.toList());
        faction.setTechIds(ids);

        int[] bonus = new int[IDEOLOGY_LABELS.length];
        if (!ids.isEmpty()) {
            for (TechNode node : techNodeMapper.selectBatchIds(ids)) {
                for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
                    bonus[i] += node.effect(i);
                }
            }
        }
        faction.setTechDestruction(bonus[0]);
        faction.setTechFusion(bonus[1]);
        faction.setTechOrder(bonus[2]);
        faction.setTechReason(bonus[3]);
        faction.setTechNature(bonus[4]);

        List<FactionValue> valueLinks = factionValueMapper.selectList(
                Wrappers.lambdaQuery(FactionValue.class).eq(FactionValue::getFactionId, faction.getId()));
        List<Long> valueIds = valueLinks.stream().map(FactionValue::getOptionId).collect(Collectors.toList());
        faction.setValueIds(valueIds);

        int[] values = new int[IDEOLOGY_LABELS.length];
        if (!valueIds.isEmpty()) {
            for (ValueOption option : valueOptionMapper.selectBatchIds(valueIds)) {
                for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
                    values[i] += option.effect(i);
                }
            }
        }
        faction.setValueDestruction(values[0]);
        faction.setValueFusion(values[1]);
        faction.setValueOrder(values[2]);
        faction.setValueReason(values[3]);
        faction.setValueNature(values[4]);

        faction.setAllianceIds(allianceService.joinedAllianceIds(faction.getId()));
        int[] allianceBonus = allianceService.ideologyBonus(faction.getId());
        faction.setAllianceDestruction(allianceBonus[0]);
        faction.setAllianceFusion(allianceBonus[1]);
        faction.setAllianceOrder(allianceBonus[2]);
        faction.setAllianceReason(allianceBonus[3]);
        faction.setAllianceNature(allianceBonus[4]);
    }

    /**
     * 累加阵营引用的三个政体节点的五项理念值。
     * 节点不存在（引用为空或已被删除）时对应贡献为 0；同一节点被多个字段引用时只计一次。
     */
    private int[] polityContribution(Faction faction) {
        int[] result = new int[IDEOLOGY_LABELS.length];
        List<Long> nodeIds = new ArrayList<>();
        addIfPresent(nodeIds, faction.getOrganizationFormId());
        addIfPresent(nodeIds, faction.getPowerSystemId());
        addIfPresent(nodeIds, faction.getCouncilSystemId());
        if (nodeIds.isEmpty()) {
            return result;
        }
        for (PolityNode node : polityNodeMapper.selectBatchIds(nodeIds)) {
            result[0] += nvl(node.getDestruction());
            result[1] += nvl(node.getFusion());
            result[2] += nvl(node.getOrder());
            result[3] += nvl(node.getReason());
            result[4] += nvl(node.getNature());
        }
        return result;
    }

    private void addIfPresent(List<Long> ids, Long id) {
        if (id != null && !ids.contains(id)) {
            ids.add(id);
        }
    }

    /** 基础参数校验：名称必填。五项基础理念字段为历史遗留，不再校验也不参与计算。 */
    private void validate(Faction faction) {
        if (!StringUtils.hasText(faction.getName())) {
            throw new IllegalArgumentException("阵营名称不能为空");
        }
        Integer manual = faction.getManualSocialDevelopment();
        if (!com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled() && manual != null
                && (manual < 0 || manual > 1000)) {
            throw new IllegalArgumentException("社会发展度须在 0~1000 之间");
        }
    }

    private List<Long> parseIds(String json) {
        if (!StringUtils.hasText(json)) {
            return new ArrayList<>();
        }
        try {
            List<Long> ids = objectMapper.readValue(json, new TypeReference<List<Long>>() {});
            return ids == null ? new ArrayList<>() : ids;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("前置科技数据格式错误，必须是 JSON 数组");
        }
    }

    /** 五项有效理念之和 = 社会发展度，用于推导阵营时代 */
    private static int socialSum(int[] values) {
        int sum = 0;
        for (int v : values) sum += v;
        return sum;
    }

    /** 阵营当前时代：政体贡献 + 已研发科技产出 + 联盟加成（价值观增减合计为 0，不影响时代） */
    private String currentEraOf(Faction faction) {
        if (!com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled()) {
            return Era.eraOf(nvl(faction.getManualSocialDevelopment()));
        }
        int[] effective = polityContribution(faction);
        List<FactionTech> links = factionTechMapper.selectList(
                Wrappers.lambdaQuery(FactionTech.class).eq(FactionTech::getFactionId, faction.getId()));
        if (!links.isEmpty()) {
            List<Long> ids = links.stream().map(FactionTech::getTechId).collect(Collectors.toList());
            for (TechNode node : techNodeMapper.selectBatchIds(ids)) {
                for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
                    effective[i] += node.effect(i);
                }
            }
        }
        int[] allianceBonus = allianceService.ideologyBonus(faction.getId());
        for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
            effective[i] += allianceBonus[i];
        }
        return Era.eraOf(socialSum(effective));
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
