package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.SectDiplomacy;
import com.fantasy.world.entity.Faith;
import com.fantasy.world.entity.FaithClassicLink;
import com.fantasy.world.entity.FaithDoctrineLink;
import com.fantasy.world.entity.FaithSect;
import com.fantasy.world.entity.FaithSectClassicLink;
import com.fantasy.world.entity.FaithSectRelation;
import com.fantasy.world.entity.FaithValue;
import com.fantasy.world.entity.ValueOption;
import com.fantasy.world.mapper.FaithClassicLinkMapper;
import com.fantasy.world.mapper.FaithDoctrineLinkMapper;
import com.fantasy.world.mapper.FaithMapper;
import com.fantasy.world.mapper.FaithSectClassicLinkMapper;
import com.fantasy.world.mapper.FaithSectMapper;
import com.fantasy.world.mapper.FaithSectRelationMapper;
import com.fantasy.world.mapper.FaithValueMapper;
import com.fantasy.world.mapper.ValueOptionMapper;
import com.fantasy.world.service.FaithSectRelationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 派系关系业务实现。
 *
 * <p>分歧度按四项加权：从属信仰不同计 40；认可经典按 Jaccard 距离最高 30；
 * 同信仰内双方各自独占的非本信仰经典（异典）首部 50、每增一部 +10、最高 70；
 * 派系组织选项按集合 Jaccard 距离最高 10；共同价值观轴上按选中档位的归一化距离平方取平均，
 * 相邻档位分歧很小、极端对立仍达满分，最高 30。
 * 五项合计截断到 0~100 得到基础分歧 divergence_base。正统派系对同信仰某派系发出的外交态度
 * （结盟 -40% / 友好 -30% / 容忍 -25% / 冷漠 0% / 敌对 +15% / 异端 +25%）会全局作用于该派系
 * 与同信仰其他派系的关系，双方叠加并截断到 ±50%，得到最终分歧 divergence。
 * 同信仰且分歧度 >= 50 时才允许把对方视作异端（正统派系可直接认定），分歧度下降后自动降级为冷漠。</p>
 */
@Service
@RequiredArgsConstructor
public class FaithSectRelationServiceImpl implements FaithSectRelationService {

    private final FaithSectRelationMapper relationMapper;
    private final FaithSectMapper faithSectMapper;
    private final FaithMapper faithMapper;
    private final FaithClassicLinkMapper faithClassicLinkMapper;
    private final FaithDoctrineLinkMapper doctrineLinkMapper;
    private final FaithSectClassicLinkMapper classicLinkMapper;
    private final FaithValueMapper faithValueMapper;
    private final ValueOptionMapper valueOptionMapper;

    @Override
    public List<FaithSectRelation> listForSect(Long sectId) {
        FaithSect sect = requireSect(sectId);
        List<FaithSectRelation> relations = relationMapper.selectList(
                Wrappers.lambdaQuery(FaithSectRelation.class)
                        .and(w -> w.eq(FaithSectRelation::getSectAId, sect.getId())
                                .or().eq(FaithSectRelation::getSectBId, sect.getId())));
        List<FaithSectRelation> views = relations.stream()
                .map(r -> view(r, sect.getId())).collect(Collectors.toList());
        views.sort(Comparator.comparing(FaithSectRelation::getOtherFaithName,
                        Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(FaithSectRelation::getOtherSectName,
                        Comparator.nullsFirst(Comparator.naturalOrder())));
        return views;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithSectRelation save(Long sectId, Long targetSectId, String attitude, String note) {
        FaithSect sect = requireSect(sectId);
        FaithSect target = requireSect(targetSectId);
        if (Objects.equals(sect.getId(), target.getId())) {
            throw new IllegalArgumentException("不能与自己建立派系关系");
        }
        if (attitude != null && !SectDiplomacy.isValid(attitude)) {
            throw new IllegalArgumentException("未知的外交关系类型：" + attitude);
        }
        long a = Math.min(sect.getId(), target.getId());
        long b = Math.max(sect.getId(), target.getId());
        FaithSectRelation existing = findRelation(a, b);
        FaithSectRelation row = existing == null ? new FaithSectRelation() : existing;
        row.setSectAId(a);
        row.setSectBId(b);
        row.setAttitude(SectDiplomacy.normalize(attitude));
        row.setNote(StringUtils.hasText(note) ? note.trim() : null);

        boolean hereticDeclaration = SectDiplomacy.HERETICAL.equals(row.getAttitude())
                && Boolean.TRUE.equals(sect.getIsOrthodox())
                && Objects.equals(sect.getFaithId(), target.getFaithId());
        if (SectDiplomacy.HERETICAL.equals(row.getAttitude()) && !hereticDeclaration) {
            Divergence divergence = compute(a, b);
            if (!divergence.sameFaith || divergence.base < SectDiplomacy.heresyThreshold()) {
                throw new IllegalArgumentException("只有同信仰且分歧度不低于 "
                        + SectDiplomacy.heresyThreshold() + " 的派系才能视作异端（正统派系可直接认定）");
            }
        }
        if (existing == null) {
            relationMapper.insert(row);
        } else {
            relationMapper.updateById(row);
        }
        recalculate(row.getId());
        // 正统派系的外交态度会改变同信仰其他派系之间的分歧度
        recalculateForFaith(sect.getFaithId());
        return view(relationMapper.selectById(row.getId()), sect.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long sectId, Long targetSectId) {
        FaithSect sect = requireSect(sectId);
        FaithSect target = requireSect(targetSectId);
        FaithSectRelation relation = findRelation(
                Math.min(sect.getId(), target.getId()), Math.max(sect.getId(), target.getId()));
        if (relation != null) {
            relationMapper.deleteById(relation.getId());
        }
        // 删除正统派系的外交关系后，同信仰其他关系需要撤销全局修正
        recalculateForFaith(sect.getFaithId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recalculateForFaith(Long faithId) {
        if (faithId == null) return;
        List<Long> sectIds = faithSectMapper.selectList(
                        Wrappers.lambdaQuery(FaithSect.class).eq(FaithSect::getFaithId, faithId))
                .stream().map(FaithSect::getId).filter(Objects::nonNull).collect(Collectors.toList());
        if (sectIds.isEmpty()) return;
        List<FaithSectRelation> relations = relationMapper.selectList(
                Wrappers.lambdaQuery(FaithSectRelation.class)
                        .and(w -> w.in(FaithSectRelation::getSectAId, sectIds)
                                .or().in(FaithSectRelation::getSectBId, sectIds)));
        for (FaithSectRelation relation : relations) {
            recalculate(relation.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recalculateForSect(Long sectId) {
        requireSect(sectId);
        for (FaithSectRelation relation : relationMapper.selectList(
                Wrappers.lambdaQuery(FaithSectRelation.class)
                        .and(w -> w.eq(FaithSectRelation::getSectAId, sectId)
                                .or().eq(FaithSectRelation::getSectBId, sectId)))) {
            recalculate(relation.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recalculateAll() {
        for (FaithSectRelation relation : relationMapper.selectList(null)) {
            recalculate(relation.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeSect(Long sectId) {
        if (sectId != null) {
            relationMapper.deleteBySectId(sectId);
        }
    }

    /** 更新一条关系的分歧度；不再满足异端条件时自动降级 */
    private void recalculate(Long relationId) {
        FaithSectRelation relation = relationMapper.selectById(relationId);
        if (relation == null) return;
        FaithSectRelation current = relationMapper.selectById(relationId);
        Divergence divergence = compute(relation.getSectAId(), relation.getSectBId());
        relationMapper.updateDivergence(relationId, divergence.total(), divergence.base,
                divergence.modifier, divergence.faith, divergence.classic, divergence.external,
                divergence.doctrine, divergence.value);
        boolean authoritative = current != null && isOrthodoxDeclaration(current, divergence.sameFaith);
        if (!authoritative && (!divergence.sameFaith || divergence.total() < SectDiplomacy.heresyThreshold())) {
            relationMapper.clearHeresy(relationId);
        }
    }

    /** 正统派系直接认定的异端关系不因分歧度波动自动降级 */
    private boolean isOrthodoxDeclaration(FaithSectRelation relation, boolean sameFaith) {
        if (!sameFaith || !SectDiplomacy.HERETICAL.equals(relation.getAttitude())) return false;
        FaithSect a = faithSectMapper.selectById(relation.getSectAId());
        FaithSect b = faithSectMapper.selectById(relation.getSectBId());
        if (a == null || b == null || !Objects.equals(a.getFaithId(), b.getFaithId())) return false;
        FaithSect orthodox = orthodoxSect(a.getFaithId());
        return orthodox != null && (Objects.equals(orthodox.getId(), a.getId())
                || Objects.equals(orthodox.getId(), b.getId()));
    }

    /** 按当前派系视角回填对方信息与异端标记 */
    private FaithSectRelation view(FaithSectRelation row, Long perspectiveSectId) {
        long otherId = Objects.equals(row.getSectAId(), perspectiveSectId)
                ? row.getSectBId() : row.getSectAId();
        FaithSect other = faithSectMapper.selectById(otherId);
        FaithSect self = faithSectMapper.selectById(perspectiveSectId);
        row.setOtherSectId(otherId);
        row.setOtherSectName(other == null ? "已删除派系" : other.getName());
        Long otherFaithId = other == null ? null : other.getFaithId();
        row.setOtherFaithId(otherFaithId);
        row.setOtherFaithName(faithName(otherFaithId));
        boolean sameFaith = self != null && Objects.equals(self.getFaithId(), otherFaithId);
        row.setSameFaith(sameFaith);
        int total = row.getDivergence() == null ? 0 : row.getDivergence();
        boolean canBeHeretic = sameFaith && (total >= SectDiplomacy.heresyThreshold()
                || isOrthodoxDeclaration(row, sameFaith));
        row.setCanBeHeretic(canBeHeretic);
        row.setAttitudeLabel(SectDiplomacy.label(row.getAttitude()));
        row.setHeretic(SectDiplomacy.HERETICAL.equals(row.getAttitude()) && canBeHeretic);
        return row;
    }

    /** 分歧度计算所需的五项拆分、修正前总分与正统修正 */
    private static final class Divergence {
        private final int faith;
        private final int classic;
        private final int external;
        private final int doctrine;
        private final int value;
        private final int base;
        private final int modifier;
        private final boolean sameFaith;

        private Divergence(int faith, int classic, int external, int doctrine, int value,
                           int base, int modifier, boolean sameFaith) {
            this.faith = faith;
            this.classic = classic;
            this.external = external;
            this.doctrine = doctrine;
            this.value = value;
            this.base = base;
            this.modifier = modifier;
            this.sameFaith = sameFaith;
        }

        /** 最终分歧：基础分歧按正统修正的百分比缩放后截断到 0~100 */
        private int total() {
            return Math.max(0, Math.min(100, (int) Math.round(base * (100 + modifier) / 100.0)));
        }
    }

    /** 从属信仰 40 + 认可经典 30 + 异典最高 70 + 组织最高 10 + 价值观 30，截断到 100；再叠加正统修正 */
    private Divergence compute(Long sectAId, Long sectBId) {
        FaithSect a = faithSectMapper.selectById(sectAId);
        FaithSect b = faithSectMapper.selectById(sectBId);
        if (a == null || b == null) {
            return new Divergence(0, 0, 0, 0, 0, 0, 0, false);
        }
        boolean sameFaith = Objects.equals(a.getFaithId(), b.getFaithId());
        java.util.Map<String, Integer> weights = SectDiplomacy.weights();
        int faith = sameFaith ? 0 : weights.getOrDefault("faith", SectDiplomacy.WEIGHT_FAITH);

        Set<Long> classicsA = classicIds(sectAId);
        Set<Long> classicsB = classicIds(sectBId);
        int classic = (int) Math.round(weights.getOrDefault("classic", SectDiplomacy.WEIGHT_CLASSIC)
                * jaccardDistance(classicsA, classicsB));
        int external = sameFaith
                ? externalDivergence(classicsA, classicsB, faithClassicIds(a.getFaithId())) : 0;
        int doctrine = (int) Math.round(weights.getOrDefault("organization", SectDiplomacy.WEIGHT_DOCTRINE)
                * jaccardDistance(doctrineIds(sectAId), doctrineIds(sectBId)));

        Map<Long, Long> valuesA = valueChoices(sectAId);
        Map<Long, Long> valuesB = valueChoices(sectBId);
        Set<Long> commonAxes = new LinkedHashSet<>(valuesA.keySet());
        commonAxes.retainAll(valuesB.keySet());
        Map<Long, Map<Long, Integer>> optionIndexes = new HashMap<>();
        double distanceSum = 0;
        int compared = 0;
        for (Long axisId : commonAxes) {
            Map<Long, Integer> indexes = optionIndexes.computeIfAbsent(axisId, this::optionIndexMap);
            if (indexes.size() < 2) continue;
            Integer indexA = indexes.get(valuesA.get(axisId));
            Integer indexB = indexes.get(valuesB.get(axisId));
            if (indexA == null || indexB == null) continue;
            // 归一化档位距离取平方：相邻档位分歧很小，越接近两极对立分歧增长越快
            double normalized = Math.abs(indexA - indexB) / (double) (indexes.size() - 1);
            distanceSum += normalized * normalized;
            compared++;
        }
        int value = compared == 0 ? 0
                : (int) Math.round(weights.getOrDefault("value", SectDiplomacy.WEIGHT_VALUE) * distanceSum / compared);
        int base = Math.max(0, Math.min(100, faith + classic + external + doctrine + value));
        int modifier = sameFaith ? orthodoxModifier(a.getFaithId(), a.getId(), b.getId()) : 0;
        return new Divergence(faith, classic, external, doctrine, value, base, modifier, sameFaith);
    }

    /**
     * 同信仰内的全局正统修正：由该信仰的正统派系分别对双方作出的外交态度百分比相加。
     * 六种态度均参与计算（冷漠为 0）；跨信仰、正统派系自身的态度、或非正统派系之间的态度均不产生全局修正。
     */
    private int orthodoxModifier(Long faithId, Long sectAId, Long sectBId) {
        FaithSect orthodox = orthodoxSect(faithId);
        if (orthodox == null) return 0;
        int modifier = 0;
        for (Long sectId : new Long[]{sectAId, sectBId}) {
            if (Objects.equals(orthodox.getId(), sectId)) continue;
            FaithSectRelation declaration = findRelation(
                    Math.min(orthodox.getId(), sectId), Math.max(orthodox.getId(), sectId));
            if (declaration != null) {
                modifier += SectDiplomacy.orthodoxPercent(declaration.getAttitude());
            }
        }
        return Math.max(SectDiplomacy.ORTHODOX_MODIFIER_MIN,
                Math.min(SectDiplomacy.ORTHODOX_MODIFIER_MAX, modifier));
    }

    /** 某信仰的正统派系；唯一性由服务层保证，这里取第一条即可 */
    private FaithSect orthodoxSect(Long faithId) {
        if (faithId == null) return null;
        List<FaithSect> rows = faithSectMapper.selectList(
                Wrappers.lambdaQuery(FaithSect.class)
                        .eq(FaithSect::getFaithId, faithId)
                        .eq(FaithSect::getIsOrthodox, true));
        return rows.isEmpty() ? null : rows.get(0);
    }

    /**
     * 同信仰内的异典分歧：只统计「一方持有、对方不持有、且所属信仰未收录」的经典。
     * 双方都持有或信仰自身收录的经典不算异典；首部即达异端门槛，体现对正统信仰的严重背离。
     */
    private int externalDivergence(Set<Long> a, Set<Long> b, Set<Long> faithClassics) {
        int exclusive = 0;
        for (Long classicId : a) {
            if (!faithClassics.contains(classicId) && !b.contains(classicId)) exclusive++;
        }
        for (Long classicId : b) {
            if (!faithClassics.contains(classicId) && !a.contains(classicId)) exclusive++;
        }
        if (exclusive == 0) return 0;
        return Math.min(SectDiplomacy.EXTERNAL_MAX,
                SectDiplomacy.EXTERNAL_FIRST + (exclusive - 1) * SectDiplomacy.EXTERNAL_STEP);
    }

    /** 信仰自身收录的经典清单 */
    private Set<Long> faithClassicIds(Long faithId) {
        if (faithId == null) return new LinkedHashSet<>();
        return faithClassicLinkMapper.selectList(
                        Wrappers.lambdaQuery(FaithClassicLink.class)
                                .eq(FaithClassicLink::getFaithId, faithId))
                .stream().map(FaithClassicLink::getClassicId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** 交并集距离：完全一致为 0，完全不一致为 1，双方都为空为 0 */
    private double jaccardDistance(Set<Long> a, Set<Long> b) {
        if (a.isEmpty() && b.isEmpty()) return 0;
        Set<Long> union = new LinkedHashSet<>(a);
        union.addAll(b);
        if (union.isEmpty()) return 0;
        Set<Long> intersection = new LinkedHashSet<>(a);
        intersection.retainAll(b);
        return 1 - intersection.size() / (double) union.size();
    }

    private Map<Long, Integer> optionIndexMap(Long axisId) {
        Map<Long, Integer> indexes = new LinkedHashMap<>();
        List<ValueOption> options = valueOptionMapper.selectByAxisId(axisId);
        for (int i = 0; i < options.size(); i++) {
            indexes.put(options.get(i).getId(), i);
        }
        return indexes;
    }

    private Set<Long> classicIds(Long sectId) {
        return classicLinkMapper.selectList(
                        Wrappers.lambdaQuery(FaithSectClassicLink.class)
                                .eq(FaithSectClassicLink::getSectId, sectId))
                .stream().map(FaithSectClassicLink::getClassicId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** 派系持有的派系组织选项集合 */
    private Set<Long> doctrineIds(Long sectId) {
        return doctrineLinkMapper.selectList(
                        Wrappers.lambdaQuery(FaithDoctrineLink.class)
                                .eq(FaithDoctrineLink::getSectId, sectId))
                .stream().map(FaithDoctrineLink::getDoctrineId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Map<Long, Long> valueChoices(Long sectId) {
        Map<Long, Long> choices = new LinkedHashMap<>();
        for (FaithValue value : faithValueMapper.selectList(
                Wrappers.lambdaQuery(FaithValue.class).eq(FaithValue::getSectId, sectId))) {
            if (value.getAxisId() != null && value.getOptionId() != null) {
                choices.put(value.getAxisId(), value.getOptionId());
            }
        }
        return choices;
    }

    private FaithSectRelation findRelation(long a, long b) {
        List<FaithSectRelation> rows = relationMapper.selectList(
                Wrappers.lambdaQuery(FaithSectRelation.class)
                        .eq(FaithSectRelation::getSectAId, a)
                        .eq(FaithSectRelation::getSectBId, b));
        return rows.isEmpty() ? null : rows.get(0);
    }

    private FaithSect requireSect(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("派系ID不能为空");
        }
        FaithSect sect = faithSectMapper.selectById(id);
        if (sect == null) {
            throw new IllegalArgumentException("派系不存在，ID: " + id);
        }
        return sect;
    }

    private String faithName(Long id) {
        if (id == null) return null;
        Faith faith = faithMapper.selectById(id);
        return faith == null ? null : faith.getName();
    }
}
