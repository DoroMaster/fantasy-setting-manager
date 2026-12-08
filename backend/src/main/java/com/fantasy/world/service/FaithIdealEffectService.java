package com.fantasy.world.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.entity.FaithClassic;
import com.fantasy.world.entity.FaithClassicIdeal;
import com.fantasy.world.entity.FaithIdeal;
import com.fantasy.world.mapper.FaithClassicIdealMapper;
import com.fantasy.world.mapper.FaithIdealMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 经典所含理念与五项社会理念影响的统一回填，供信仰与派系共用 */
@Service
@RequiredArgsConstructor
public class FaithIdealEffectService {

    private static final String[] IDEOLOGY_KEYS = {"destruction", "fusion", "order", "reason", "nature"};

    private final FaithClassicIdealMapper faithClassicIdealMapper;
    private final FaithIdealMapper faithIdealMapper;

    /** 为经典列表批量回填所含理念及叠加影响，避免逐条查询 */
    public void attachIdeals(List<FaithClassic> classics) {
        if (classics == null || classics.isEmpty()) return;
        List<Long> classicIds = classics.stream().map(FaithClassic::getId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (classicIds.isEmpty()) return;
        List<FaithClassicIdeal> links = faithClassicIdealMapper.selectList(
                Wrappers.lambdaQuery(FaithClassicIdeal.class)
                        .in(FaithClassicIdeal::getClassicId, classicIds)
                        .orderByAsc(FaithClassicIdeal::getSortOrder)
                        .orderByAsc(FaithClassicIdeal::getId));
        Map<Long, List<Long>> idsByClassic = new LinkedHashMap<>();
        Set<Long> idealIds = new LinkedHashSet<>();
        for (FaithClassicIdeal link : links) {
            if (link.getClassicId() == null || link.getIdealId() == null) continue;
            idsByClassic.computeIfAbsent(link.getClassicId(), k -> new ArrayList<>()).add(link.getIdealId());
            idealIds.add(link.getIdealId());
        }
        Map<Long, FaithIdeal> idealMap = idealIds.isEmpty() ? Collections.emptyMap()
                : faithIdealMapper.selectBatchIds(idealIds).stream()
                        .collect(Collectors.toMap(FaithIdeal::getId, i -> i, (a, b) -> a));
        for (FaithClassic classic : classics) {
            List<Long> ids = idsByClassic.getOrDefault(classic.getId(), Collections.emptyList());
            classic.setIdealIds(ids);
            List<FaithIdeal> ideals = ids.stream().map(idealMap::get).filter(Objects::nonNull)
                    .collect(Collectors.toList());
            classic.setIdeals(ideals);
            Map<String, Integer> effects = new LinkedHashMap<>();
            for (String key : IDEOLOGY_KEYS) effects.put(key, 0);
            for (FaithIdeal ideal : ideals) {
                for (int i = 0; i < IDEOLOGY_KEYS.length; i++) {
                    effects.put(IDEOLOGY_KEYS[i], effects.get(IDEOLOGY_KEYS[i]) + ideal.effect(i));
                }
            }
            classic.setIdealEffects(effects);
        }
    }
}
