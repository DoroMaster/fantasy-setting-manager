package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.DoctrineTypes;
import com.fantasy.world.entity.CharacterTrait;
import com.fantasy.world.entity.FactionFaithReference;
import com.fantasy.world.entity.Faith;
import com.fantasy.world.entity.FaithClassic;
import com.fantasy.world.entity.FaithClassicLink;
import com.fantasy.world.entity.FaithDoctrine;
import com.fantasy.world.entity.FaithDoctrineLink;
import com.fantasy.world.entity.FaithSect;
import com.fantasy.world.entity.FaithSectClassicLink;
import com.fantasy.world.entity.FaithSectTrait;
import com.fantasy.world.entity.FaithValue;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.entity.ValueOption;
import com.fantasy.world.mapper.CharacterTraitMapper;
import com.fantasy.world.mapper.FactionFaithMapper;
import com.fantasy.world.mapper.FaithClassicLinkMapper;
import com.fantasy.world.mapper.FaithClassicMapper;
import com.fantasy.world.mapper.FaithDoctrineLinkMapper;
import com.fantasy.world.mapper.FaithDoctrineMapper;
import com.fantasy.world.mapper.FaithMapper;
import com.fantasy.world.mapper.FaithSectClassicLinkMapper;
import com.fantasy.world.mapper.FaithSectMapper;
import com.fantasy.world.mapper.FaithSectTraitMapper;
import com.fantasy.world.mapper.FaithValueMapper;
import com.fantasy.world.mapper.ValueAxisMapper;
import com.fantasy.world.mapper.ValueOptionMapper;
import com.fantasy.world.service.FaithIdealEffectService;
import com.fantasy.world.service.FaithSectRelationService;
import com.fantasy.world.service.FaithSectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** 信仰派系业务实现：基础设定、认可经典、派系组织引用与价值观档位 */
@Service
@RequiredArgsConstructor
public class FaithSectServiceImpl implements FaithSectService {

    private final FaithSectMapper faithSectMapper;
    private final FaithMapper faithMapper;
    private final FaithDoctrineMapper faithDoctrineMapper;
    private final FaithDoctrineLinkMapper faithDoctrineLinkMapper;
    private final FaithValueMapper faithValueMapper;
    private final FaithClassicMapper faithClassicMapper;
    private final FaithClassicLinkMapper faithClassicLinkMapper;
    private final FaithSectClassicLinkMapper faithSectClassicLinkMapper;
    private final FactionFaithMapper factionFaithMapper;
    private final ValueAxisMapper valueAxisMapper;
    private final ValueOptionMapper valueOptionMapper;
    private final FactionValueScopeService factionValueScopeService;
    private final FaithIdealEffectService faithIdealEffectService;
    private final FaithSectRelationService faithSectRelationService;
    private final FaithSectTraitMapper faithSectTraitMapper;
    private final CharacterTraitMapper characterTraitMapper;

    @Override
    public List<FaithSect> listAll() {
        List<FaithSect> sects = faithSectMapper.selectList(
                Wrappers.lambdaQuery(FaithSect.class)
                        .orderByAsc(FaithSect::getFaithId)
                        .orderByAsc(FaithSect::getSortOrder)
                        .orderByAsc(FaithSect::getId));
        fillListInfo(sects);
        return sects;
    }

    @Override
    public List<FaithSect> listByFaith(Long faithId) {
        if (faithId == null) {
            return Collections.emptyList();
        }
        List<FaithSect> sects = faithSectMapper.selectList(
                Wrappers.lambdaQuery(FaithSect.class)
                        .eq(FaithSect::getFaithId, faithId)
                        .orderByAsc(FaithSect::getSortOrder)
                        .orderByAsc(FaithSect::getId));
        fillListInfo(sects);
        return sects;
    }

    /** 批量回填所属信仰名称、派系组织与认可经典数量，避免逐条查询 */
    private void fillListInfo(List<FaithSect> sects) {
        if (sects.isEmpty()) {
            return;
        }
        Set<Long> faithIds = sects.stream().map(FaithSect::getFaithId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> faithNames = faithIds.isEmpty() ? Collections.emptyMap()
                : faithMapper.selectBatchIds(faithIds).stream()
                        .collect(Collectors.toMap(Faith::getId, Faith::getName, (a, b) -> a));
        Set<Long> sectIds = sects.stream().map(FaithSect::getId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Integer> counts = new LinkedHashMap<>();
        Map<Long, Integer> classicCounts = new LinkedHashMap<>();
        if (!sectIds.isEmpty()) {
            for (FaithDoctrineLink link : faithDoctrineLinkMapper.selectList(
                    Wrappers.lambdaQuery(FaithDoctrineLink.class).in(FaithDoctrineLink::getSectId, sectIds))) {
                counts.merge(link.getSectId(), 1, Integer::sum);
            }
            for (FaithSectClassicLink link : faithSectClassicLinkMapper.selectList(
                    Wrappers.lambdaQuery(FaithSectClassicLink.class).in(FaithSectClassicLink::getSectId, sectIds))) {
                classicCounts.merge(link.getSectId(), 1, Integer::sum);
            }
        }
        for (FaithSect sect : sects) {
            sect.setFaithName(faithNames.get(sect.getFaithId()));
            sect.setDoctrineCount(counts.getOrDefault(sect.getId(), 0));
            sect.setClassicCount(classicCounts.getOrDefault(sect.getId(), 0));
        }
    }

    @Override
    public FaithSect getById(Long id) {
        FaithSect sect = requireSect(id);
        sect.setFaithName(faithName(sect.getFaithId()));
        List<Long> doctrineIds = faithDoctrineLinkMapper.selectList(
                        Wrappers.lambdaQuery(FaithDoctrineLink.class)
                                .eq(FaithDoctrineLink::getSectId, id))
                .stream().map(FaithDoctrineLink::getDoctrineId)
                .filter(Objects::nonNull).collect(Collectors.toList());
        sect.setDoctrineIds(doctrineIds);
        Map<Long, FaithDoctrine> doctrineMap = faithDoctrineMapper.selectList(null).stream()
                .collect(Collectors.toMap(FaithDoctrine::getId, d -> d, (a, b) -> a));
        sect.setDoctrines(doctrineIds.stream().map(doctrineMap::get).filter(Objects::nonNull)
                .sorted(Comparator.comparingInt((FaithDoctrine d) -> DoctrineTypes.sortKey(d.getCategory()))
                        .thenComparing(d -> d.getSortOrder() == null ? 0 : d.getSortOrder())
                        .thenComparing(FaithDoctrine::getId))
                .collect(Collectors.toList()));

        Map<Long, Long> choices = new LinkedHashMap<>();
        for (FaithValue value : faithValueMapper.selectList(
                Wrappers.lambdaQuery(FaithValue.class).eq(FaithValue::getSectId, id))) {
            if (value.getAxisId() != null && value.getOptionId() != null) {
                choices.put(value.getAxisId(), value.getOptionId());
            }
        }
        sect.setValueChoices(choices);
        sect.setAvailableAxes(listAvailableAxes(id));
        fillClassics(sect);
        fillTraits(sect);
        return sect;
    }

    /** 回填派系美德 / 罪恶的角色特质 ID 与完整信息 */
    private void fillTraits(FaithSect sect) {
        List<FaithSectTrait> links = faithSectTraitMapper.selectList(
                Wrappers.lambdaQuery(FaithSectTrait.class)
                        .eq(FaithSectTrait::getSectId, sect.getId())
                        .orderByAsc(FaithSectTrait::getSortOrder)
                        .orderByAsc(FaithSectTrait::getId));
        Map<Long, CharacterTrait> traitMap = links.isEmpty() ? Collections.emptyMap()
                : characterTraitMapper.selectBatchIds(links.stream().map(FaithSectTrait::getTraitId)
                                .filter(Objects::nonNull).collect(Collectors.toSet()))
                        .stream().collect(Collectors.toMap(CharacterTrait::getId, t -> t, (a, b) -> a));
        List<Long> virtueIds = new ArrayList<>();
        List<Long> viceIds = new ArrayList<>();
        List<CharacterTrait> virtues = new ArrayList<>();
        List<CharacterTrait> vices = new ArrayList<>();
        for (FaithSectTrait link : links) {
            CharacterTrait trait = traitMap.get(link.getTraitId());
            if (trait == null) continue;
            if (FaithSectTrait.KIND_VICE.equals(link.getTraitKind())) {
                viceIds.add(link.getTraitId());
                vices.add(trait);
            } else {
                virtueIds.add(link.getTraitId());
                virtues.add(trait);
            }
        }
        sect.setVirtueTraitIds(virtueIds);
        sect.setViceTraitIds(viceIds);
        sect.setVirtues(virtues);
        sect.setVices(vices);
    }

    /** 回填派系认可的全局经典及其理念影响 */
    private void fillClassics(FaithSect sect) {
        List<FaithSectClassicLink> links = faithSectClassicLinkMapper.selectList(
                Wrappers.lambdaQuery(FaithSectClassicLink.class)
                        .eq(FaithSectClassicLink::getSectId, sect.getId())
                        .orderByAsc(FaithSectClassicLink::getSortOrder)
                        .orderByAsc(FaithSectClassicLink::getId));
        List<Long> classicIds = links.stream().map(FaithSectClassicLink::getClassicId)
                .filter(Objects::nonNull).collect(Collectors.toList());
        sect.setClassicIds(classicIds);
        Map<Long, FaithClassic> classicMap = classicIds.isEmpty() ? Collections.emptyMap()
                : faithClassicMapper.selectBatchIds(classicIds).stream()
                        .collect(Collectors.toMap(FaithClassic::getId, c -> c, (a, b) -> a));
        List<FaithClassic> classics = links.stream().map(link -> classicMap.get(link.getClassicId()))
                .filter(Objects::nonNull).collect(Collectors.toList());
        faithIdealEffectService.attachIdeals(classics);
        sect.setClassics(classics);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithSect create(Long faithId, Long sourceSectId) {
        Faith faith = faithMapper.selectById(faithId);
        if (faith == null) {
            throw new IllegalArgumentException("信仰不存在，ID: " + faithId);
        }
        FaithSect source = sourceSectId == null ? null : faithSectMapper.selectById(sourceSectId);
        if (source == null) {
            source = faithSectMapper.selectList(
                    Wrappers.lambdaQuery(FaithSect.class)
                            .eq(FaithSect::getFaithId, faithId)
                            .orderByAsc(FaithSect::getSortOrder)
                            .orderByAsc(FaithSect::getId))
                    .stream().findFirst().orElse(null);
        }
        FaithSect copy = new FaithSect();
        copy.setFaithId(faithId);
        copy.setCode(newSectCode());
        copy.setName(source == null ? "新派系" : source.getName() + " · 派系");
        copy.setDescription(source == null ? faith.getDescription() : source.getDescription());
        copy.setOrigin(source == null ? faith.getOrigin() : source.getOrigin());
        copy.setRegion(source == null ? faith.getRegion() : source.getRegion());
        copy.setSymbol(source == null ? faith.getSymbol() : source.getSymbol());
        Integer maxOrder = faithSectMapper.selectList(
                        Wrappers.lambdaQuery(FaithSect.class).eq(FaithSect::getFaithId, faithId))
                .stream().map(FaithSect::getSortOrder).filter(Objects::nonNull)
                .max(Comparator.naturalOrder()).orElse(0);
        copy.setSortOrder(maxOrder + 1);
        faithSectMapper.insert(copy);
        Long id = copy.getId();

        if (source != null) {
            for (FaithDoctrineLink link : faithDoctrineLinkMapper.selectList(
                    Wrappers.lambdaQuery(FaithDoctrineLink.class).eq(FaithDoctrineLink::getSectId, source.getId()))) {
                FaithDoctrineLink row = new FaithDoctrineLink();
                row.setSectId(id);
                row.setFaithId(faithId);
                row.setDoctrineId(link.getDoctrineId());
                faithDoctrineLinkMapper.insert(row);
            }
            for (FaithValue value : faithValueMapper.selectList(
                    Wrappers.lambdaQuery(FaithValue.class).eq(FaithValue::getSectId, source.getId()))) {
                FaithValue row = new FaithValue();
                row.setSectId(id);
                row.setFaithId(faithId);
                row.setAxisId(value.getAxisId());
                row.setOptionId(value.getOptionId());
                faithValueMapper.insert(row);
            }
            for (FaithSectTrait link : faithSectTraitMapper.selectList(
                    Wrappers.lambdaQuery(FaithSectTrait.class).eq(FaithSectTrait::getSectId, source.getId()))) {
                FaithSectTrait row = new FaithSectTrait();
                row.setSectId(id);
                row.setTraitId(link.getTraitId());
                row.setTraitKind(link.getTraitKind());
                row.setSortOrder(link.getSortOrder());
                faithSectTraitMapper.insert(row);
            }
        }
        // 认可经典默认与父级信仰一致（即使从其他派系复制，也按信仰当前清单初始化）
        copyFaithClassics(id, faithId);
        return getById(id);
    }

    /** 把所属信仰的经典清单复制到派系（用于新建与重置） */
    private void copyFaithClassics(Long sectId, Long faithId) {
        faithSectClassicLinkMapper.deleteBySectId(sectId);
        int index = 1;
        for (FaithClassicLink link : faithClassicLinkMapper.selectList(
                Wrappers.lambdaQuery(FaithClassicLink.class)
                        .eq(FaithClassicLink::getFaithId, faithId)
                        .orderByAsc(FaithClassicLink::getSortOrder)
                        .orderByAsc(FaithClassicLink::getId))) {
            FaithSectClassicLink row = new FaithSectClassicLink();
            row.setSectId(sectId);
            row.setClassicId(link.getClassicId());
            row.setSortOrder(index++);
            faithSectClassicLinkMapper.insert(row);
        }
    }

    private String newSectCode() {
        return "SECT_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithSect update(Long id, FaithSect input) {
        FaithSect sect = requireSect(id);
        if (input == null || !StringUtils.hasText(input.getName())) {
            throw new IllegalArgumentException("派系名称不能为空");
        }
        sect.setName(input.getName().trim());
        sect.setDescription(input.getDescription());
        sect.setOrigin(input.getOrigin());
        sect.setRegion(input.getRegion());
        sect.setSymbol(input.getSymbol());
        sect.setSortOrder(input.getSortOrder() == null ? sect.getSortOrder() : input.getSortOrder());
        faithSectMapper.updateFull(sect);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        FaithSect sect = requireSect(id);
        Set<Long> factionIds = factionFaithMapper.selectList(
                        Wrappers.lambdaQuery(FactionFaithReference.class)
                                .eq(FactionFaithReference::getSectId, id))
                .stream().map(FactionFaithReference::getFactionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        factionFaithMapper.deleteBySectId(id);
        for (Long factionId : factionIds) {
            factionValueScopeService.pruneClosedAxes(factionId);
            factionValueScopeService.pruneInvalidValues(factionId);
        }
        faithDoctrineLinkMapper.deleteBySectId(id);
        faithSectTraitMapper.deleteBySectId(id);
        faithValueMapper.deleteBySectId(id);
        faithSectClassicLinkMapper.deleteBySectId(id);
        faithSectRelationService.removeSect(id);
        faithSectMapper.deleteById(id);
        // 删除正统派系后，该信仰其余关系不再受全局修正影响
        faithSectRelationService.recalculateForFaith(sect.getFaithId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithSect setOrthodox(Long id, boolean orthodox) {
        FaithSect sect = requireSect(id);
        if (orthodox) {
            faithSectMapper.clearOrthodox(sect.getFaithId(), id);
            sect.setIsOrthodox(true);
        } else {
            sect.setIsOrthodox(false);
        }
        faithSectMapper.updateById(sect);
        // 正统标记的增删会改变该信仰内所有关系的全局百分比修正
        faithSectRelationService.recalculateForFaith(sect.getFaithId());
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithSect saveDoctrines(Long id, List<Long> doctrineIds) {
        FaithSect sect = requireSect(id);
        Set<Long> unique = new LinkedHashSet<>();
        for (Long doctrineId : doctrineIds == null ? new ArrayList<Long>() : doctrineIds) {
            if (doctrineId == null || !unique.add(doctrineId)) continue;
            if (faithDoctrineMapper.selectById(doctrineId) == null) {
                throw new IllegalArgumentException("派系组织不存在，ID: " + doctrineId);
            }
        }
        faithDoctrineLinkMapper.deleteBySectId(id);
        for (Long doctrineId : unique) {
            FaithDoctrineLink link = new FaithDoctrineLink();
            link.setSectId(id);
            link.setFaithId(sect.getFaithId());
            link.setDoctrineId(doctrineId);
            faithDoctrineLinkMapper.insert(link);
        }
        // 组织选项变化会影响涉及该派系的分歧度
        faithSectRelationService.recalculateForSect(id);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithSect saveClassics(Long id, List<Long> classicIds) {
        requireSect(id);
        Set<Long> unique = new LinkedHashSet<>();
        for (Long classicId : classicIds == null ? new ArrayList<Long>() : classicIds) {
            if (classicId == null || !unique.add(classicId)) continue;
            if (faithClassicMapper.selectById(classicId) == null) {
                throw new IllegalArgumentException("经典不存在，ID: " + classicId);
            }
        }
        faithSectClassicLinkMapper.deleteBySectId(id);
        int index = 1;
        for (Long classicId : unique) {
            FaithSectClassicLink link = new FaithSectClassicLink();
            link.setSectId(id);
            link.setClassicId(classicId);
            link.setSortOrder(index++);
            faithSectClassicLinkMapper.insert(link);
        }
        faithSectRelationService.recalculateForSect(id);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithSect saveTraits(Long id, List<Long> virtueTraitIds, List<Long> viceTraitIds) {
        requireSect(id);
        List<Long> virtues = normalizeTraitIds(virtueTraitIds);
        List<Long> vices = normalizeTraitIds(viceTraitIds);
        if (virtues.size() > 7) throw new IllegalArgumentException("美德最多选择 7 项");
        if (vices.size() > 7) throw new IllegalArgumentException("罪恶最多选择 7 项");
        Set<Long> overlap = new LinkedHashSet<>(virtues);
        overlap.retainAll(vices);
        if (!overlap.isEmpty()) throw new IllegalArgumentException("同一特质不能同时作为美德与罪恶");
        List<Long> all = new ArrayList<>(virtues);
        all.addAll(vices);
        if (!all.isEmpty()
                && characterTraitMapper.selectBatchIds(new LinkedHashSet<>(all)).size() != all.size()) {
            throw new IllegalArgumentException("角色特质ID存在无效项");
        }
        faithSectTraitMapper.deleteBySectId(id);
        int index = 1;
        for (Long traitId : virtues) {
            faithSectTraitMapper.insert(buildSectTrait(id, traitId, FaithSectTrait.KIND_VIRTUE, index++));
        }
        for (Long traitId : vices) {
            faithSectTraitMapper.insert(buildSectTrait(id, traitId, FaithSectTrait.KIND_VICE, index++));
        }
        return getById(id);
    }

    private List<Long> normalizeTraitIds(List<Long> ids) {
        Set<Long> unique = new LinkedHashSet<>();
        if (ids != null) ids.stream().filter(Objects::nonNull).forEach(unique::add);
        return new ArrayList<>(unique);
    }

    private FaithSectTrait buildSectTrait(Long sectId, Long traitId, String kind, int sortOrder) {
        FaithSectTrait link = new FaithSectTrait();
        link.setSectId(sectId);
        link.setTraitId(traitId);
        link.setTraitKind(kind);
        link.setSortOrder(sortOrder);
        return link;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithSect resetClassics(Long id) {
        FaithSect sect = requireSect(id);
        copyFaithClassics(id, sect.getFaithId());
        faithSectRelationService.recalculateForSect(id);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithSect setValue(Long id, Long axisId, Long optionId) {
        FaithSect sect = requireSect(id);
        if (axisId == null) {
            throw new IllegalArgumentException("必须指定价值观轴");
        }
        if (optionId == null) {
            faithValueMapper.deleteBySectAndAxis(id, axisId);
            factionValueScopeService.pruneForSect(id);
            faithSectRelationService.recalculateForSect(id);
            return getById(id);
        }
        ValueAxis axis = valueAxisMapper.selectById(axisId);
        boolean usable = axis != null && Boolean.TRUE.equals(axis.getEnabled())
                && ("COMMON".equals(axis.getCategory())
                    || ("FAITH".equals(axis.getCategory()) && Objects.equals(axis.getFaithId(), sect.getFaithId())));
        if (!usable) {
            throw new IllegalArgumentException("该价值观轴不可用于该派系");
        }
        ValueOption option = valueOptionMapper.selectById(optionId);
        if (option == null || !axisId.equals(option.getAxisId())) {
            throw new IllegalArgumentException("尺度不存在或不属于该价值观轴");
        }
        faithValueMapper.deleteBySectAndAxis(id, axisId);
        FaithValue link = new FaithValue();
        link.setSectId(id);
        link.setFaithId(sect.getFaithId());
        link.setAxisId(axisId);
        link.setOptionId(optionId);
        faithValueMapper.insert(link);
        factionValueScopeService.pruneForSect(id);
        faithSectRelationService.recalculateForSect(id);
        return getById(id);
    }

    @Override
    public List<ValueAxis> listAvailableAxes(Long sectId) {
        FaithSect sect = sectId == null ? null : faithSectMapper.selectById(sectId);
        if (sect == null) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<ValueAxis> query = Wrappers.lambdaQuery(ValueAxis.class)
                .eq(ValueAxis::getEnabled, true)
                .and(w -> {
                    w.isNull(ValueAxis::getCultureId).isNull(ValueAxis::getFaithId)
                            .isNull(ValueAxis::getPurposeId);
                    if (sect.getFaithId() != null) {
                        w.or().eq(ValueAxis::getFaithId, sect.getFaithId());
                    }
                })
                .orderByAsc(ValueAxis::getSortOrder)
                .orderByAsc(ValueAxis::getId);
        List<ValueAxis> axes = valueAxisMapper.selectList(query);
        for (ValueAxis axis : axes) {
            axis.setOptions(valueOptionMapper.selectByAxisId(axis.getId()));
        }
        return axes;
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
        if (id == null) {
            return null;
        }
        Faith faith = faithMapper.selectById(id);
        return faith == null ? null : faith.getName();
    }
}
