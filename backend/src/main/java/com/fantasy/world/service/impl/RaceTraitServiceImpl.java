package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.entity.Race;
import com.fantasy.world.entity.RaceTrait;
import com.fantasy.world.mapper.RaceMapper;
import com.fantasy.world.mapper.RaceTraitExclusiveMapper;
import com.fantasy.world.mapper.RaceTraitLinkMapper;
import com.fantasy.world.mapper.RaceTraitMapper;
import com.fantasy.world.service.RaceTraitService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 种族特性业务实现：理念取值校验、互斥双向维护、删除时的亚种约束保护。
 */
@Service
@RequiredArgsConstructor
public class RaceTraitServiceImpl implements RaceTraitService {

    private static final String[] IDEOLOGY_LABELS = {"毁灭", "融合", "秩序", "理性", "自然"};

    private final RaceTraitMapper traitMapper;
    private final RaceTraitExclusiveMapper exclusiveMapper;
    private final RaceTraitLinkMapper linkMapper;
    private final RaceMapper raceMapper;

    @Override
    public List<RaceTrait> listAll() {
        List<RaceTrait> traits = traitMapper.selectList(
                Wrappers.lambdaQuery(RaceTrait.class).orderByAsc(RaceTrait::getId));
        for (RaceTrait trait : traits) {
            trait.setExclusiveIds(loadExclusiveIds(trait.getId()));
        }
        return traits;
    }

    @Override
    public RaceTrait getById(Long id) {
        RaceTrait trait = traitMapper.selectById(id);
        if (trait != null) {
            trait.setExclusiveIds(loadExclusiveIds(id));
        }
        return trait;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RaceTrait create(RaceTrait trait) {
        trait.setId(null);
        validate(trait);
        traitMapper.insert(trait);
        saveExclusives(trait.getId(), trait.getExclusiveIds());
        return getById(trait.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RaceTrait update(Long id, RaceTrait trait) {
        RaceTrait existing = traitMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("种族特性不存在，ID: " + id);
        }
        trait.setId(id);
        validate(trait);
        traitMapper.updateById(trait);
        saveExclusives(id, trait.getExclusiveIds());
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        RaceTrait trait = traitMapper.selectById(id);
        if (trait == null) {
            return;
        }
        // 若某亚种仅靠本特性维持「至少保留一个主种族特性」，则拒绝删除
        for (Long raceId : distinct(linkMapper.selectRaceIdsByTraitId(id))) {
            Race race = raceMapper.selectById(raceId);
            if (race == null || race.getParentId() == null) {
                continue;
            }
            List<Long> parentTraits = linkMapper.selectTraitIdsByRaceId(race.getParentId());
            if (parentTraits.isEmpty()) {
                continue;
            }
            List<Long> remaining = linkMapper.selectTraitIdsByRaceId(raceId);
            remaining.remove(id);
            remaining.retainAll(parentTraits);
            if (remaining.isEmpty()) {
                throw new IllegalArgumentException("特性「" + trait.getName() + "」是亚种「" + race.getName()
                        + "」保留的最后一项主种族特性，无法删除");
            }
        }
        exclusiveMapper.deleteByTraitId(id);
        linkMapper.deleteByTraitId(id);
        traitMapper.deleteById(id);
    }

    /** 校验：名称、类型、理念取值范围、互斥特性存在性 */
    private void validate(RaceTrait trait) {
        if (!StringUtils.hasText(trait.getName())) {
            throw new IllegalArgumentException("种族特性名称不能为空");
        }
        if (!StringUtils.hasText(trait.getType()) || !RaceTrait.TYPE_CODES.contains(trait.getType())) {
            throw new IllegalArgumentException("特性类型不合法，可选值：" + String.join("/", RaceTrait.TYPE_CODES));
        }
        for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
            int value = trait.effect(i);
            if (value < -10 || value > 10) {
                throw new IllegalArgumentException(IDEOLOGY_LABELS[i] + "理念值必须在 -10 到 10 之间");
            }
        }
        if (trait.getExclusiveIds() != null) {
            for (Long exId : trait.getExclusiveIds()) {
                if (exId == null) {
                    continue;
                }
                if (exId.equals(trait.getId())) {
                    throw new IllegalArgumentException("特性不能与自己互斥");
                }
                if (traitMapper.selectById(exId) == null) {
                    throw new IllegalArgumentException("互斥特性不存在，ID: " + exId);
                }
            }
        }
    }

    /** 重写互斥关系：先清双向旧关系，再双向写入新关系 */
    private void saveExclusives(Long traitId, List<Long> exclusiveIds) {
        exclusiveMapper.deleteByTraitId(traitId);
        if (exclusiveIds == null) {
            return;
        }
        for (Long exId : new LinkedHashSet<>(exclusiveIds)) {
            if (exId == null || exId.equals(traitId)) {
                continue;
            }
            exclusiveMapper.insertPair(traitId, exId);
            exclusiveMapper.insertPair(exId, traitId);
        }
    }

    private List<Long> loadExclusiveIds(Long traitId) {
        List<Long> ids = exclusiveMapper.selectExclusiveTraitIds(Collections.singletonList(traitId));
        return ids == null ? new ArrayList<>() : new ArrayList<>(new LinkedHashSet<>(ids));
    }

    private List<Long> distinct(List<Long> ids) {
        return ids == null ? Collections.emptyList() : new ArrayList<>(new LinkedHashSet<>(ids));
    }
}
