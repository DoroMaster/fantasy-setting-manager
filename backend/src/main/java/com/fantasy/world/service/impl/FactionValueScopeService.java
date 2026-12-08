package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.entity.Alliance;
import com.fantasy.world.entity.AllianceMember;
import com.fantasy.world.entity.AlliancePurpose;
import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.CultureReference;
import com.fantasy.world.entity.CultureValue;
import com.fantasy.world.entity.FactionFaithReference;
import com.fantasy.world.entity.FactionValue;
import com.fantasy.world.entity.FaithSect;
import com.fantasy.world.entity.FaithValue;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.entity.ValueOption;
import com.fantasy.world.mapper.AllianceMapper;
import com.fantasy.world.mapper.AllianceMemberMapper;
import com.fantasy.world.mapper.AlliancePurposeMapper;
import com.fantasy.world.mapper.CultureMapper;
import com.fantasy.world.mapper.CultureReferenceMapper;
import com.fantasy.world.mapper.CultureValueMapper;
import com.fantasy.world.mapper.FactionFaithMapper;
import com.fantasy.world.mapper.FactionValueMapper;
import com.fantasy.world.mapper.FaithSectMapper;
import com.fantasy.world.mapper.FaithValueMapper;
import com.fantasy.world.mapper.ValueAxisMapper;
import com.fantasy.world.mapper.ValueOptionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 阵营价值观尺度的文化 / 派系约束，以及文化占比、派系占比派生的主流判定。
 *
 * <p>主流文化由占比与父子层级推导；主流派系由占比与其所属信仰推导（同一信仰下的派系合并计算，
 * 若某一派系单独超过半数则直接以它为主流）。主流文化 + 官方文化、主流派系 + 国教派系，
 * 其特有价值观轴对该阵营开放（文化与信仰两侧取并集）。此外，阵营加入联盟后，
 * 所属联盟采用的每个目的对应的「联盟目的特有」价值观轴也对该阵营开放。</p>
 *
 * <p>尺度规则：上述文化 / 派系在某条轴上选择后，阵营在该轴只能选「该档位到中立（含中立）」之间的档位，
 * 多个来源都有选择时取交集；任一来源未选该轴则该轴不受限制。</p>
 */
@Component
@RequiredArgsConstructor
public class FactionValueScopeService {

    private static final List<String> SCALE_CODES = Arrays.asList(
            "EXTREME_A", "MODERATE_A", "NEUTRAL", "MODERATE_B", "EXTREME_B");

    private static final int MAJORITY = 50;

    private final CultureReferenceMapper cultureReferenceMapper;
    private final CultureMapper cultureMapper;
    private final CultureValueMapper cultureValueMapper;
    private final FaithValueMapper faithValueMapper;
    private final FaithSectMapper faithSectMapper;
    private final FactionFaithMapper factionFaithMapper;
    private final ValueOptionMapper valueOptionMapper;
    private final ValueAxisMapper valueAxisMapper;
    private final FactionValueMapper factionValueMapper;
    private final AllianceMemberMapper allianceMemberMapper;
    private final AllianceMapper allianceMapper;
    private final AlliancePurposeMapper alliancePurposeMapper;
    private final ObjectMapper objectMapper;

    private List<CultureReference> refsOf(Long factionId) {
        return cultureReferenceMapper.selectList(
                Wrappers.lambdaQuery(CultureReference.class).eq(CultureReference::getFactionId, factionId));
    }

    /** 按占比与文化层级推导主流文化 ID。没有超过半数者返回 null（例如 50/50 平分）。 */
    public Long resolveMainCultureId(Long factionId) {
        if (factionId == null) {
            return null;
        }
        List<CultureReference> refs = refsOf(factionId);
        if (refs.isEmpty()) {
            return null;
        }
        Map<Long, Long> parentMap = new HashMap<>();
        for (Culture culture : cultureMapper.selectList(null)) {
            parentMap.put(culture.getId(), culture.getParentId());
        }
        Map<Long, Integer> groupSum = new HashMap<>();
        Long singleOverHalf = null;
        for (CultureReference ref : refs) {
            if (ref.getCultureId() == null) continue;
            int ratio = ref.getRatio() == null ? 0 : ref.getRatio();
            if (ratio > MAJORITY) {
                singleOverHalf = ref.getCultureId();
            }
            groupSum.merge(rootOf(ref.getCultureId(), parentMap), ratio, Integer::sum);
        }
        if (singleOverHalf != null) {
            return singleOverHalf;
        }
        for (Map.Entry<Long, Integer> entry : groupSum.entrySet()) {
            if (entry.getValue() > MAJORITY) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** 沿 parent_id 找到最顶层主文化，带环保护 */
    private Long rootOf(Long cultureId, Map<Long, Long> parentMap) {
        Long current = cultureId;
        Set<Long> visited = new HashSet<>();
        while (current != null && visited.add(current)) {
            Long parent = parentMap.get(current);
            if (parent == null || parent.equals(current)) {
                return current;
            }
            current = parent;
        }
        return current == null ? cultureId : current;
    }

    /** 主流文化 + 态度为官方文化的文化 ID */
    public Set<Long> relevantCultureIds(Long factionId) {
        Set<Long> ids = new HashSet<>();
        if (factionId == null) {
            return ids;
        }
        Long mainId = resolveMainCultureId(factionId);
        if (mainId != null) {
            ids.add(mainId);
        }
        for (CultureReference ref : refsOf(factionId)) {
            if (ref.getCultureId() != null && "OFFICIAL".equals(ref.getAttitude())) {
                ids.add(ref.getCultureId());
            }
        }
        return ids;
    }

    private List<FactionFaithReference> faithRefsOf(Long factionId) {
        return factionFaithMapper.selectList(
                Wrappers.lambdaQuery(FactionFaithReference.class)
                        .eq(FactionFaithReference::getFactionId, factionId));
    }

    private Map<Long, Long> sectFaithMap() {
        Map<Long, Long> map = new HashMap<>();
        for (FaithSect sect : faithSectMapper.selectList(null)) {
            map.put(sect.getId(), sect.getFaithId());
        }
        return map;
    }

    /** 按占比与所属信仰层级推导主流派系 ID；没有超过半数者返回 null */
    public Long resolveMainSectId(Long factionId) {
        if (factionId == null) {
            return null;
        }
        List<FactionFaithReference> refs = faithRefsOf(factionId);
        if (refs.isEmpty()) {
            return null;
        }
        Map<Long, Long> faithBySect = sectFaithMap();
        Map<Long, Integer> groupSum = new HashMap<>();
        Long singleOverHalf = null;
        for (FactionFaithReference ref : refs) {
            if (ref.getSectId() == null) continue;
            int ratio = ref.getRatio() == null ? 0 : ref.getRatio();
            if (ratio > MAJORITY) {
                singleOverHalf = ref.getSectId();
            }
            Long faithId = faithBySect.getOrDefault(ref.getSectId(), ref.getSectId());
            groupSum.merge(faithId, ratio, Integer::sum);
        }
        if (singleOverHalf != null) {
            return singleOverHalf;
        }
        // 同一信仰下的派系合计过半时，取其中占比最高的派系作为主流
        Long best = null;
        int bestRatio = -1;
        for (Map.Entry<Long, Integer> entry : groupSum.entrySet()) {
            if (entry.getValue() <= MAJORITY) continue;
            for (FactionFaithReference ref : refs) {
                Long faithId = faithBySect.getOrDefault(ref.getSectId(), ref.getSectId());
                int ratio = ref.getRatio() == null ? 0 : ref.getRatio();
                if (entry.getKey().equals(faithId) && ratio > bestRatio) {
                    best = ref.getSectId();
                    bestRatio = ratio;
                }
            }
        }
        return best;
    }

    /** 主流派系 + 态度为国教的派系 ID；被清除（BANNED）的派系不参与档位限制 */
    public Set<Long> relevantSectIds(Long factionId) {
        Set<Long> ids = new HashSet<>();
        if (factionId == null) {
            return ids;
        }
        Long mainId = resolveMainSectId(factionId);
        if (mainId != null) {
            ids.add(mainId);
        }
        for (FactionFaithReference ref : faithRefsOf(factionId)) {
            if (ref.getSectId() != null && "STATE".equals(ref.getAttitude())) {
                ids.add(ref.getSectId());
            }
        }
        return ids;
    }

    /** 把主流派系派生结果写回 reference_level（MAIN / PARTIAL） */
    public Long refreshMainSectLevel(Long factionId) {
        if (factionId == null) {
            return null;
        }
        Long mainId = resolveMainSectId(factionId);
        for (FactionFaithReference ref : faithRefsOf(factionId)) {
            String level = mainId != null && mainId.equals(ref.getSectId()) ? "MAIN" : "PARTIAL";
            if (!level.equals(ref.getReferenceLevel())) {
                ref.setReferenceLevel(level);
                factionFaithMapper.updateById(ref);
            }
        }
        return mainId;
    }

    /** 把主流文化派生结果写回 reference_level（MAIN / PARTIAL） */
    public Long refreshMainLevel(Long factionId) {
        if (factionId == null) {
            return null;
        }
        Long mainId = resolveMainCultureId(factionId);
        for (CultureReference ref : refsOf(factionId)) {
            String level = mainId != null && mainId.equals(ref.getCultureId()) ? "MAIN" : "PARTIAL";
            if (!level.equals(ref.getReferenceLevel())) {
                ref.setReferenceLevel(level);
                cultureReferenceMapper.updateById(ref);
            }
        }
        return mainId;
    }

    /** 阵营所属联盟采用的目的 ID（跨多个联盟取并集） */
    private Set<Long> alliancePurposeIdsOf(Long factionId) {
        if (factionId == null) {
            return Collections.emptySet();
        }
        List<AllianceMember> memberships = allianceMemberMapper.selectList(
                Wrappers.lambdaQuery(AllianceMember.class).eq(AllianceMember::getFactionId, factionId));
        List<Long> allianceIds = memberships.stream().map(AllianceMember::getAllianceId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (allianceIds.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> codes = new HashSet<>();
        for (Alliance alliance : allianceMapper.selectBatchIds(allianceIds)) {
            String json = alliance.getPurposeIds();
            if (!StringUtils.hasText(json)) {
                continue;
            }
            try {
                List<String> parsed = objectMapper.readValue(json, new TypeReference<List<String>>() {});
                if (parsed != null) {
                    parsed.stream().filter(StringUtils::hasText)
                            .forEach(code -> codes.add(code.trim().toUpperCase(Locale.ROOT)));
                }
            } catch (JsonProcessingException ignored) {
                // 目的 JSON 损坏时按未采用任何目的处理，不影响其余联盟
            }
        }
        if (codes.isEmpty()) {
            return Collections.emptySet();
        }
        return alliancePurposeMapper.selectList(Wrappers.lambdaQuery(AlliancePurpose.class)
                        .in(AlliancePurpose::getCode, codes))
                .stream().map(AlliancePurpose::getId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
    }

    /** 阵营所属联盟目的对应的价值观轴 ID */
    public Set<Long> alliancePurposeAxisIds(Long factionId) {
        Set<Long> purposeIds = alliancePurposeIdsOf(factionId);
        if (purposeIds.isEmpty()) {
            return Collections.emptySet();
        }
        return valueAxisMapper.selectList(Wrappers.lambdaQuery(ValueAxis.class)
                        .eq(ValueAxis::getEnabled, true)
                        .eq(ValueAxis::getCategory, "ALLIANCE_PURPOSE")
                        .in(ValueAxis::getPurposeId, purposeIds))
                .stream().map(ValueAxis::getId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
    }

    /** 阵营可用轴 ID：通用轴 + 相关文化特有轴 + 相关派系所属信仰的特有轴 + 所属联盟目的特有轴 */
    public Set<Long> allowedAxisIds(Long factionId) {
        Set<Long> cultureIds = relevantCultureIds(factionId);
        Set<Long> sectIds = relevantSectIds(factionId);
        Map<Long, Long> faithBySect = sectFaithMap();
        Set<Long> faithIds = sectIds.stream().map(faithBySect::get)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> purposeIds = alliancePurposeIdsOf(factionId);
        LambdaQueryWrapper<ValueAxis> query = Wrappers.lambdaQuery(ValueAxis.class)
                .eq(ValueAxis::getEnabled, true)
                .and(w -> {
                    w.isNull(ValueAxis::getCultureId).isNull(ValueAxis::getFaithId)
                            .isNull(ValueAxis::getPurposeId);
                    if (!cultureIds.isEmpty()) {
                        w.or().in(ValueAxis::getCultureId, cultureIds);
                    }
                    if (!faithIds.isEmpty()) {
                        w.or().in(ValueAxis::getFaithId, faithIds);
                    }
                    if (!purposeIds.isEmpty()) {
                        w.or().eq(ValueAxis::getCategory, "ALLIANCE_PURPOSE")
                                .in(ValueAxis::getPurposeId, purposeIds);
                    }
                });
        return valueAxisMapper.selectList(query).stream()
                .map(ValueAxis::getId).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    /** 主流 / 官方文化、主流 / 国教派系变化后，清掉已不再开放的价值观轴上的旧选择 */
    public void pruneClosedAxes(Long factionId) {
        if (factionId == null) {
            return;
        }
        Set<Long> allowedAxisIds = allowedAxisIds(factionId);
        List<Long> staleAxisIds = factionValueMapper.selectList(
                        Wrappers.lambdaQuery(FactionValue.class).eq(FactionValue::getFactionId, factionId))
                .stream().map(FactionValue::getAxisId)
                .filter(axisId -> axisId != null && !allowedAxisIds.contains(axisId))
                .distinct().collect(Collectors.toList());
        if (!staleAxisIds.isEmpty()) {
            factionValueMapper.deleteByFactionIdAndAxisIds(factionId, staleAxisIds);
        }
    }

    /** 每条轴允许的尺度 ID。没有任何相关文化 / 派系在该轴上选择时不写入该轴，表示五档全部可选。 */
    public Map<Long, Set<Long>> allowedOptionIdsByAxis(Long factionId) {
        Map<Long, Set<Long>> result = new HashMap<>();
        Set<Long> cultureIds = relevantCultureIds(factionId);
        Set<Long> sectIds = relevantSectIds(factionId);
        if (cultureIds.isEmpty() && sectIds.isEmpty()) {
            return result;
        }
        Map<Long, Set<Long>> chosenByAxis = new HashMap<>();
        if (!cultureIds.isEmpty()) {
            for (CultureValue link : cultureValueMapper.selectList(
                    Wrappers.lambdaQuery(CultureValue.class).in(CultureValue::getCultureId, cultureIds))) {
                if (link.getAxisId() != null && link.getOptionId() != null) {
                    chosenByAxis.computeIfAbsent(link.getAxisId(), k -> new HashSet<>()).add(link.getOptionId());
                }
            }
        }
        if (!sectIds.isEmpty()) {
            for (FaithValue link : faithValueMapper.selectList(
                    Wrappers.lambdaQuery(FaithValue.class).in(FaithValue::getSectId, sectIds))) {
                if (link.getAxisId() != null && link.getOptionId() != null) {
                    chosenByAxis.computeIfAbsent(link.getAxisId(), k -> new HashSet<>()).add(link.getOptionId());
                }
            }
        }
        if (chosenByAxis.isEmpty()) {
            return result;
        }
        Map<Long, Map<String, Long>> codesByAxis = new HashMap<>();
        for (ValueOption option : valueOptionMapper.selectList(
                Wrappers.lambdaQuery(ValueOption.class).in(ValueOption::getAxisId, chosenByAxis.keySet()))) {
            if (option.getAxisId() == null || option.getCode() == null) continue;
            codesByAxis.computeIfAbsent(option.getAxisId(), key -> new HashMap<>())
                    .put(option.getCode(), option.getId());
        }
        Map<Long, Set<Integer>> allowedIndexes = new HashMap<>();
        for (Map.Entry<Long, Set<Long>> entry : chosenByAxis.entrySet()) {
            Map<String, Long> codeMap = codesByAxis.get(entry.getKey());
            if (codeMap == null) continue;
            for (Long optionId : entry.getValue()) {
                String code = codeMap.entrySet().stream()
                        .filter(e -> optionId.equals(e.getValue()))
                        .map(Map.Entry::getKey).findFirst().orElse(null);
                int index = code == null ? -1 : SCALE_CODES.indexOf(code);
                if (index < 0) continue;
                Set<Integer> range = new HashSet<>();
                for (int i = Math.min(index, 2); i <= Math.max(index, 2); i++) {
                    range.add(i);
                }
                allowedIndexes.merge(entry.getKey(), range, (left, right) -> {
                    left.retainAll(right);
                    return left;
                });
            }
        }
        for (Map.Entry<Long, Set<Integer>> entry : allowedIndexes.entrySet()) {
            Map<String, Long> codeMap = codesByAxis.get(entry.getKey());
            if (codeMap == null) continue;
            Set<Long> optionIds = new HashSet<>();
            for (int index : entry.getValue()) {
                Long optionId = codeMap.get(SCALE_CODES.get(index));
                if (optionId != null) optionIds.add(optionId);
            }
            if (!optionIds.isEmpty()) {
                result.put(entry.getKey(), optionIds);
            }
        }
        return result;
    }

    /** 该轴未受文化 / 派系约束时一律允许 */
    public boolean isAllowed(Map<Long, Set<Long>> allowed, Long axisId, Long optionId) {
        Set<Long> ids = allowed.get(axisId);
        return ids == null || ids.contains(optionId);
    }

    /** 清理阵营中越界的尺度选择，返回被清理的轴 ID */
    public List<Long> pruneInvalidValues(Long factionId) {
        if (factionId == null) {
            return Collections.emptyList();
        }
        Map<Long, Set<Long>> allowed = allowedOptionIdsByAxis(factionId);
        if (allowed.isEmpty()) {
            return Collections.emptyList();
        }
        List<FactionValue> links = factionValueMapper.selectList(
                Wrappers.lambdaQuery(FactionValue.class).eq(FactionValue::getFactionId, factionId));
        List<Long> staleAxisIds = links.stream()
                .filter(link -> link.getAxisId() != null && link.getOptionId() != null)
                .filter(link -> !isAllowed(allowed, link.getAxisId(), link.getOptionId()))
                .map(FactionValue::getAxisId).distinct().collect(Collectors.toList());
        if (!staleAxisIds.isEmpty()) {
            factionValueMapper.deleteByFactionIdAndAxisIds(factionId, staleAxisIds);
        }
        return staleAxisIds;
    }

    /** 文化 / 派系层级变化后，刷新所有已配置阵营的派生结果与失效选择 */
    public void refreshAllFactions() {
        Set<Long> factionIds = cultureReferenceMapper.selectList(null).stream()
                .map(CultureReference::getFactionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        factionIds.addAll(factionFaithMapper.selectList(null).stream()
                .map(FactionFaithReference::getFactionId)
                .filter(Objects::nonNull).collect(Collectors.toSet()));
        factionIds.addAll(allianceMemberMapper.selectList(null).stream()
                .map(AllianceMember::getFactionId)
                .filter(Objects::nonNull).collect(Collectors.toSet()));
        for (Long factionId : factionIds) {
            refreshMainLevel(factionId);
            refreshMainSectLevel(factionId);
            pruneClosedAxes(factionId);
            pruneInvalidValues(factionId);
        }
    }

    /** 文化占比或尺度变化后，刷新引用它的阵营的主流派生与失效选择 */
    public void pruneForCulture(Long cultureId) {
        if (cultureId == null) return;
        List<CultureReference> refs = cultureReferenceMapper.selectList(
                Wrappers.lambdaQuery(CultureReference.class).eq(CultureReference::getCultureId, cultureId));
        Set<Long> factionIds = refs.stream().map(CultureReference::getFactionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        for (Long factionId : factionIds) {
            refreshMainLevel(factionId);
            pruneClosedAxes(factionId);
            pruneInvalidValues(factionId);
        }
    }

    /** 派系尺度变化后，刷新引用该派系的阵营的失效选择 */
    public void pruneForSect(Long sectId) {
        if (sectId == null) return;
        Set<Long> factionIds = factionFaithMapper.selectList(
                        Wrappers.lambdaQuery(FactionFaithReference.class)
                                .eq(FactionFaithReference::getSectId, sectId))
                .stream().map(FactionFaithReference::getFactionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        for (Long factionId : factionIds) {
            pruneClosedAxes(factionId);
            pruneInvalidValues(factionId);
        }
    }
}
