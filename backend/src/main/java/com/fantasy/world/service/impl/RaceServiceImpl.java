package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.entity.Race;
import com.fantasy.world.entity.RaceTrait;
import com.fantasy.world.mapper.RaceMapper;
import com.fantasy.world.mapper.RaceTraitExclusiveMapper;
import com.fantasy.world.mapper.RaceTraitLinkMapper;
import com.fantasy.world.mapper.RaceTraitMapper;
import com.fantasy.world.service.RaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 种族业务实现：特性关联维护、互斥校验、亚种保留主种族特性校验、主种族关系无环校验。
 */
@Service
@RequiredArgsConstructor
public class RaceServiceImpl implements RaceService {

    /** 性别限制合法取值：男女两性 / 只有男性 / 只有女性 / 双性别 / 无性别 */
    private static final Set<String> GENDER_LIMITS = new HashSet<>(Arrays.asList(
            "BOTH", "MALE_ONLY", "FEMALE_ONLY", "HERMAPHRODITE", "NONE"));
    private static final String GENDER_LIMIT_DEFAULT = "BOTH";

    private final RaceMapper raceMapper;
    private final RaceTraitMapper traitMapper;
    private final RaceTraitLinkMapper linkMapper;
    private final RaceTraitExclusiveMapper exclusiveMapper;

    @Override
    public List<Race> listAll() {
        List<Race> races = raceMapper.selectList(Wrappers.lambdaQuery(Race.class).orderByAsc(Race::getId));
        for (Race race : races) {
            enrich(race);
        }
        return races;
    }

    @Override
    public Race getById(Long id) {
        Race race = raceMapper.selectById(id);
        if (race != null) {
            enrich(race);
        }
        return race;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Race create(Race race) {
        race.setId(null);
        validate(race);
        raceMapper.insert(race);
        saveLinks(race.getId(), race.getTraitIds());
        return getById(race.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Race update(Long id, Race race) {
        if (raceMapper.selectById(id) == null) {
            throw new IllegalArgumentException("种族不存在，ID: " + id);
        }
        race.setId(id);
        validate(race);
        raceMapper.updateById(race);
        saveLinks(id, race.getTraitIds());
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (raceMapper.selectById(id) == null) {
            return;
        }
        if (raceMapper.countChildren(id) > 0) {
            throw new IllegalArgumentException("该种族存在亚种，请先调整或删除亚种后再删除主种族");
        }
        linkMapper.deleteByRaceId(id);
        raceMapper.deleteById(id);
    }

    /** 校验：名称、主种族存在性与无环、特性存在性与互斥、亚种保留约束 */
    private void validate(Race race) {
        if (!StringUtils.hasText(race.getName())) {
            throw new IllegalArgumentException("种族名称不能为空");
        }

        String genderLimit = StringUtils.hasText(race.getGenderLimit())
                ? race.getGenderLimit().trim() : GENDER_LIMIT_DEFAULT;
        if (!GENDER_LIMITS.contains(genderLimit)) {
            throw new IllegalArgumentException("性别限制只能是 BOTH / MALE_ONLY / FEMALE_ONLY / HERMAPHRODITE / NONE");
        }
        race.setGenderLimit(genderLimit);

        Long parentId = race.getParentId();
        if (parentId != null) {
            if (parentId.equals(race.getId())) {
                throw new IllegalArgumentException("种族不能将自身设为主种族");
            }
            if (raceMapper.selectById(parentId) == null) {
                throw new IllegalArgumentException("主种族不存在，ID: " + parentId);
            }
            checkNoCycle(race.getId(), parentId);
        }

        List<Long> traitIds = normalizeIds(race.getTraitIds());
        race.setTraitIds(traitIds);
        for (Long traitId : traitIds) {
            if (traitMapper.selectById(traitId) == null) {
                throw new IllegalArgumentException("种族特性不存在，ID: " + traitId);
            }
        }

        if (!traitIds.isEmpty()) {
            for (Long exclusiveId : exclusiveMapper.selectExclusiveTraitIds(traitIds)) {
                if (traitIds.contains(exclusiveId)) {
                    RaceTrait first = traitMapper.selectById(exclusiveId);
                    throw new IllegalArgumentException("特性「" + (first == null ? exclusiveId : first.getName())
                            + "」与另一已选特性互斥，不能同时赋予同一种族");
                }
            }
        }

        if (parentId != null) {
            boolean kept = !traitIds.isEmpty() && linkMapper.countIntersection(parentId, traitIds) > 0;
            if (!kept) {
                throw new IllegalArgumentException("亚种必须保留至少一个主种族的特性");
            }
        }
    }

    /** 沿主种族链向上追溯，防止形成循环层级 */
    private void checkNoCycle(Long selfId, Long parentId) {
        Set<Long> visited = new HashSet<>();
        Long current = parentId;
        while (current != null) {
            if ((selfId != null && selfId.equals(current)) || !visited.add(current)) {
                throw new IllegalArgumentException("主种族关系不能形成循环");
            }
            Race parent = raceMapper.selectById(current);
            current = parent == null ? null : parent.getParentId();
        }
    }

    private void saveLinks(Long raceId, List<Long> traitIds) {
        linkMapper.deleteByRaceId(raceId);
        if (traitIds != null && !traitIds.isEmpty()) {
            linkMapper.insertBatch(raceId, traitIds);
        }
    }

    private void enrich(Race race) {
        List<Long> traitIds = linkMapper.selectTraitIdsByRaceId(race.getId());
        race.setTraitIds(traitIds);
        race.setTraits(traitIds.isEmpty() ? new ArrayList<>()
                : new ArrayList<>(traitMapper.selectBatchIds(traitIds)));
        if (race.getParentId() != null) {
            Race parent = raceMapper.selectById(race.getParentId());
            race.setParentName(parent == null ? null : parent.getName());
        }
    }

    private List<Long> normalizeIds(List<Long> ids) {
        return ids == null ? new ArrayList<>() : new ArrayList<>(new LinkedHashSet<>(ids));
    }
}
