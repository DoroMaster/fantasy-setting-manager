package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.Era;
import com.fantasy.world.dto.FactionRaceConfig;
import com.fantasy.world.dto.FactionRaceRightUpdate;
import com.fantasy.world.dto.FactionRaceUpdate;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.FactionRace;
import com.fantasy.world.entity.FactionRaceRight;
import com.fantasy.world.entity.FactionTech;
import com.fantasy.world.entity.PolityNode;
import com.fantasy.world.entity.Race;
import com.fantasy.world.entity.RaceRight;
import com.fantasy.world.entity.RaceRightOption;
import com.fantasy.world.entity.TechNode;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.mapper.FactionRaceMapper;
import com.fantasy.world.mapper.FactionRaceRightMapper;
import com.fantasy.world.mapper.FactionTechMapper;
import com.fantasy.world.mapper.PolityNodeMapper;
import com.fantasy.world.mapper.RaceMapper;
import com.fantasy.world.mapper.RaceRightMapper;
import com.fantasy.world.mapper.RaceRightOptionMapper;
import com.fantasy.world.mapper.TechNodeMapper;
import com.fantasy.world.service.FactionRaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 阵营种族配置业务实现：主体/次要种族与比例、种族权利选择、解锁规则校验。
 */
@Service
@RequiredArgsConstructor
public class FactionRaceServiceImpl implements FactionRaceService {

    private final FactionMapper factionMapper;
    private final FactionRaceMapper factionRaceMapper;
    private final FactionRaceRightMapper factionRightMapper;
    private final RaceMapper raceMapper;
    private final RaceRightMapper raceRightMapper;
    private final RaceRightOptionMapper optionMapper;
    private final FactionTechMapper factionTechMapper;
    private final PolityNodeMapper polityNodeMapper;
    private final TechNodeMapper techNodeMapper;

    @Override
    public FactionRaceConfig getConfig(Long factionId) {
        FactionRaceConfig config = new FactionRaceConfig();
        config.setFactionId(factionId);

        Map<Long, String> raceNames = raceMapper.selectList(null).stream()
                .collect(Collectors.toMap(Race::getId, Race::getName, (a, b) -> a));

        List<FactionRace> links = factionRaceMapper.selectByFactionId(factionId);
        List<FactionRaceRight> rightLinks = factionRightMapper.selectByFactionId(factionId);
        Map<Long, Map<Long, Long>> rightsByRace = new HashMap<>();
        for (FactionRaceRight link : rightLinks) {
            rightsByRace.computeIfAbsent(link.getRaceId(), k -> new LinkedHashMap<>())
                    .put(link.getRightId(), link.getOptionId());
        }

        int assigned = 0;
        for (FactionRace link : links) {
            int ratio = link.getRatio() == null ? 0 : link.getRatio();
            Map<Long, Long> rights = rightsByRace.getOrDefault(link.getRaceId(), new LinkedHashMap<>());
            if (FactionRace.ROLE_MAIN.equals(link.getRole())) {
                config.setMainRaceId(link.getRaceId());
                config.setMainRaceName(raceNames.get(link.getRaceId()));
                config.setMainRatio(ratio);
                config.setMainRights(rights);
                assigned += ratio;
            } else {
                FactionRaceConfig.MinorityEntry entry = new FactionRaceConfig.MinorityEntry();
                entry.setRaceId(link.getRaceId());
                entry.setRaceName(raceNames.get(link.getRaceId()));
                entry.setRatio(ratio);
                entry.setRights(rights);
                config.getMinorities().add(entry);
                assigned += ratio;
            }
        }
        config.setAssignedRatio(assigned);
        config.setOtherRatio(Math.max(0, 100 - assigned));
        config.setPresetRights(rightsByRace.getOrDefault(FactionRaceRight.PRESET_MINORITY_RACE_ID, new LinkedHashMap<>()));

        List<RaceRight> rights = raceRightMapper.selectList(
                Wrappers.lambdaQuery(RaceRight.class).eq(RaceRight::getEnabled, true)
                        .orderByAsc(RaceRight::getSortOrder).orderByAsc(RaceRight::getId));
        for (RaceRight right : rights) {
            right.setOptions(optionMapper.selectByRightId(right.getId()));
        }
        config.setAvailableRights(rights);
        return config;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionRaceConfig saveRaces(Long factionId, FactionRaceUpdate update) {
        requireFaction(factionId);
        if (update == null || update.getMainRaceId() == null) {
            throw new IllegalArgumentException("必须指定一个主体种族");
        }

        List<FactionRaceUpdate.MinorityInput> inputs = update.getMinorities() == null
                ? new ArrayList<>() : update.getMinorities();
        Set<Long> used = new HashSet<>();
        used.add(update.getMainRaceId());
        requireRace(update.getMainRaceId());

        int total = update.getMainRatio() == null ? 0 : update.getMainRatio();
        List<FactionRace> rows = new ArrayList<>();
        FactionRace main = new FactionRace();
        main.setFactionId(factionId);
        main.setRaceId(update.getMainRaceId());
        main.setRole(FactionRace.ROLE_MAIN);
        int mainRatio = update.getMainRatio() == null ? 0 : update.getMainRatio();
        if (mainRatio < 0 || mainRatio > 100) {
            throw new IllegalArgumentException("主体种族占比必须在 0 到 100 之间");
        }
        main.setRatio(mainRatio);
        rows.add(main);

        for (FactionRaceUpdate.MinorityInput input : inputs) {
            if (input == null || input.getRaceId() == null) {
                continue;
            }
            if (!used.add(input.getRaceId())) {
                throw new IllegalArgumentException("同一种族不能在阵营中出现多次，ID: " + input.getRaceId());
            }
            requireRace(input.getRaceId());
            int ratio = input.getRatio() == null ? 0 : input.getRatio();
            if (ratio < 0 || ratio > 100) {
                throw new IllegalArgumentException("种族占比必须在 0 到 100 之间");
            }
            total += ratio;
            FactionRace row = new FactionRace();
            row.setFactionId(factionId);
            row.setRaceId(input.getRaceId());
            row.setRole(FactionRace.ROLE_MINORITY);
            row.setRatio(ratio);
            rows.add(row);
        }
        if (total > 100) {
            throw new IllegalArgumentException("种族占比之和不能超过 100（主体 + 次要，当前 " + total + "）");
        }

        // 清理不再存在的种族的权利选择（保留预设）
        Set<Long> keepRaceIds = used;
        for (FactionRaceRight right : factionRightMapper.selectByFactionId(factionId)) {
            if (!FactionRaceRight.PRESET_MINORITY_RACE_ID.equals(right.getRaceId())
                    && !keepRaceIds.contains(right.getRaceId())) {
                factionRightMapper.deleteByFactionAndRace(factionId, right.getRaceId());
            }
        }
        factionRaceMapper.deleteByFactionId(factionId);
        for (FactionRace row : rows) {
            factionRaceMapper.insert(row);
        }
        return getConfig(factionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionRaceConfig saveRights(Long factionId, FactionRaceRightUpdate update) {
        requireFaction(factionId);
        if (update == null || update.getRaceId() == null) {
            throw new IllegalArgumentException("必须指定种族ID（预设次要种族使用 0）");
        }
        Long raceId = update.getRaceId();
        if (!raceId.equals(FactionRaceRight.PRESET_MINORITY_RACE_ID)) {
            boolean member = factionRaceMapper.selectByFactionId(factionId).stream()
                    .anyMatch(link -> raceId.equals(link.getRaceId()));
            if (!member) {
                throw new IllegalArgumentException("该种族不在当前阵营中，ID: " + raceId);
            }
        }

        Map<Long, Long> choices = update.getChoices() == null
                ? new LinkedHashMap<>() : update.getChoices();

        // 校验选项存在并归属正确
        List<RaceRightOption> options = choices.values().stream().filter(Objects::nonNull)
                .distinct().map(optionMapper::selectById).filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, RaceRightOption> optionMap = options.stream()
                .collect(Collectors.toMap(RaceRightOption::getId, Function.identity(), (a, b) -> a));
        for (Map.Entry<Long, Long> entry : choices.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            RaceRightOption option = optionMap.get(entry.getValue());
            if (option == null) {
                throw new IllegalArgumentException("种族权利档位不存在，ID: " + entry.getValue());
            }
            if (!entry.getKey().equals(option.getRightId())) {
                throw new IllegalArgumentException("档位「" + option.getName() + "」不属于权利 " + entry.getKey());
            }
        }

        // 校验时代 / 所需科技 / 理念下限限制
        validateRestrictions(factionId, options);

        // 校验解锁链：被选中的权利及其前置选项必须形成合法可达链
        validateUnlocks(choices, optionMap);

        factionRightMapper.deleteByFactionAndRace(factionId, raceId);
        for (Map.Entry<Long, Long> entry : choices.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            FactionRaceRight link = new FactionRaceRight();
            link.setFactionId(factionId);
            link.setRaceId(raceId);
            link.setRightId(entry.getKey());
            link.setOptionId(entry.getValue());
            factionRightMapper.insert(link);
        }
        return getConfig(factionId);
    }

    /** 校验所选种族权利档位的时代 / 所需科技 / 理念下限限制 */
    private void validateRestrictions(Long factionId, List<RaceRightOption> options) {
        if (options.isEmpty()) {
            return;
        }
        int[] effective = effectiveOf(factionId);
        int sum = 0;
        for (int v : effective) sum += v;
        String factionEra = Era.eraOf(sum);

        Set<Long> researched = factionTechMapper.selectList(
                Wrappers.lambdaQuery(FactionTech.class).eq(FactionTech::getFactionId, factionId))
                .stream().map(FactionTech::getTechId).collect(Collectors.toSet());
        String[] labels = {"毁灭", "融合", "秩序", "理性", "自然"};

        for (RaceRightOption option : options) {
            String era = option.getEra() == null ? Era.TRIBE : option.getEra();
            if (Era.indexOf(era) > Era.indexOf(factionEra)) {
                throw new IllegalArgumentException("种族权利档位「" + option.getName() + "」属于" + Era.nameOf(era)
                        + "时代，阵营当前为" + Era.nameOf(factionEra) + "时代，尚不可选");
            }
            for (Long techId : option.requiredTechIds()) {
                if (!researched.contains(techId)) {
                    TechNode tech = techNodeMapper.selectById(techId);
                    throw new IllegalArgumentException("种族权利档位「" + option.getName() + "」需要先研发科技："
                            + (tech == null ? techId : tech.getName()));
                }
            }
            for (int i = 0; i < labels.length; i++) {
                Integer min = option.minLimit(i);
                if (min != null && effective[i] < min) {
                    throw new IllegalArgumentException("种族权利档位「" + option.getName() + "」要求"
                            + labels[i] + "至少 " + min + " 点（当前 " + effective[i] + "）");
                }
            }
        }
    }

    /** 阵营有效理念：三个政体节点贡献 + 已研发科技产出 */
    private int[] effectiveOf(Long factionId) {
        int[] effective = new int[5];
        Faction faction = factionMapper.selectById(factionId);
        if (faction != null) {
            List<Long> nodeIds = new ArrayList<>();
            addIfPresent(nodeIds, faction.getOrganizationFormId());
            addIfPresent(nodeIds, faction.getPowerSystemId());
            addIfPresent(nodeIds, faction.getCouncilSystemId());
            for (PolityNode node : polityNodeMapper.selectBatchIds(nodeIds)) {
                effective[0] += nvl(node.getDestruction());
                effective[1] += nvl(node.getFusion());
                effective[2] += nvl(node.getOrder());
                effective[3] += nvl(node.getReason());
                effective[4] += nvl(node.getNature());
            }
        }
        List<FactionTech> links = factionTechMapper.selectList(
                Wrappers.lambdaQuery(FactionTech.class).eq(FactionTech::getFactionId, factionId));
        if (!links.isEmpty()) {
            List<Long> techIds = links.stream().map(FactionTech::getTechId).collect(Collectors.toList());
            for (TechNode tech : techNodeMapper.selectBatchIds(techIds)) {
                effective[0] += nvl(tech.getDestruction());
                effective[1] += nvl(tech.getFusion());
                effective[2] += nvl(tech.getOrder());
                effective[3] += nvl(tech.getReason());
                effective[4] += nvl(tech.getNature());
            }
        }
        return effective;
    }

    private void addIfPresent(List<Long> ids, Long id) {
        if (id != null && !ids.contains(id)) ids.add(id);
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * 解锁校验：从没有任何前置解锁的「根权利」出发，
     * 只有被已选档位解锁的权利才能被配置。按可达闭包迭代。
     */
    private void validateUnlocks(Map<Long, Long> choices, Map<Long, RaceRightOption> optionMap) {
        if (choices.isEmpty()) {
            return;
        }
        Map<Long, RaceRight> rightMap = raceRightMapper.selectList(null).stream()
                .collect(Collectors.toMap(RaceRight::getId, Function.identity(), (a, b) -> a));

        // 所有被任何档位 unlock 的权利ID集合
        Set<Long> unlockable = new HashSet<>();
        for (RaceRightOption option : optionMapper.selectAllOptions()) {
            unlockable.addAll(option.unlockTargets());
        }

        // 可达权利：根权利（未被任何解锁）初始可达
        Set<Long> reachable = new HashSet<>();
        for (RaceRight right : rightMap.values()) {
            if (!unlockable.contains(right.getId())) {
                reachable.add(right.getId());
            }
        }
        // 迭代：已选中的可达权利的档位可解锁新权利
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Map.Entry<Long, Long> entry : choices.entrySet()) {
                Long rightId = entry.getKey();
                if (entry.getValue() == null || !reachable.contains(rightId)) {
                    continue;
                }
                RaceRightOption option = optionMap.get(entry.getValue());
                if (option == null) {
                    continue;
                }
                for (Long target : option.unlockTargets()) {
                    if (reachable.add(target)) {
                        changed = true;
                    }
                }
            }
        }
        for (Map.Entry<Long, Long> entry : choices.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            if (!reachable.contains(entry.getKey())) {
                RaceRight right = rightMap.get(entry.getKey());
                throw new IllegalArgumentException("种族权利「"
                        + (right == null ? entry.getKey() : right.getName())
                        + "」尚未解锁，请先在其他权利中选择能解锁它的档位");
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByFactionId(Long factionId) {
        factionRightMapper.deleteByFactionId(factionId);
        factionRaceMapper.deleteByFactionId(factionId);
    }

    private void requireFaction(Long factionId) {
        if (factionMapper.selectById(factionId) == null) {
            throw new IllegalArgumentException("阵营不存在，ID: " + factionId);
        }
    }

    private void requireRace(Long raceId) {
        if (raceMapper.selectById(raceId) == null) {
            throw new IllegalArgumentException("种族不存在，ID: " + raceId);
        }
    }
}
