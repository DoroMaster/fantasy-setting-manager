package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.DoctrineTypes;
import com.fantasy.world.entity.Character;
import com.fantasy.world.entity.Faith;
import com.fantasy.world.entity.FaithClassic;
import com.fantasy.world.entity.FaithClassicIdeal;
import com.fantasy.world.entity.FaithClassicLink;
import com.fantasy.world.entity.FaithDoctrine;
import com.fantasy.world.entity.FaithDoctrineGroup;
import com.fantasy.world.entity.FaithDoctrineLink;
import com.fantasy.world.entity.FaithIdeal;
import com.fantasy.world.entity.FaithSect;
import com.fantasy.world.mapper.CharacterMapper;
import com.fantasy.world.mapper.FaithClassicIdealMapper;
import com.fantasy.world.mapper.FaithClassicLinkMapper;
import com.fantasy.world.mapper.FaithClassicMapper;
import com.fantasy.world.mapper.FaithDoctrineGroupMapper;
import com.fantasy.world.mapper.FaithDoctrineLinkMapper;
import com.fantasy.world.mapper.FaithDoctrineMapper;
import com.fantasy.world.mapper.FaithIdealMapper;
import com.fantasy.world.mapper.FaithMapper;
import com.fantasy.world.mapper.FaithSectClassicLinkMapper;
import com.fantasy.world.service.FaithIdealEffectService;
import com.fantasy.world.service.FaithService;
import com.fantasy.world.service.FaithSectRelationService;
import com.fantasy.world.service.FaithSectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 信仰业务实现：基础设定、派系组织库、经典库与理念库。
 * 派系的派系组织 / 价值观由 {@link FaithSectService} 负责。
 */
@Service
@RequiredArgsConstructor
public class FaithServiceImpl implements FaithService {

    private static final Set<String> FAITH_TYPES = new HashSet<>(Arrays.asList(
            "MONOTHEISM", "POLYTHEISM", "PANTHEISM", "ATHEISM", "AGNOSTICISM", "OTHER"));
    private static final Set<String> CLASSIC_CATEGORIES = new HashSet<>(Arrays.asList(
            "SCRIPTURE", "COMMENTARY", "CHRONICLE", "RITUAL", "CODE", "OTHER"));
    private static final List<String> IDEAL_CATEGORIES = Arrays.asList(
            "THEOLOGY", "COSMOLOGY", "ETHICS", "SOCIETY", "LIFE", "MAGIC",
            "RITUAL", "WAR", "KNOWLEDGE", "NATURE", "OTHER");
    private static final String[] IDEOLOGY_LABELS = {"毁灭", "融合", "秩序", "理性", "自然"};

    private final FaithMapper faithMapper;
    private final CharacterMapper characterMapper;
    private final FaithDoctrineMapper faithDoctrineMapper;
    private final FaithDoctrineGroupMapper faithDoctrineGroupMapper;
    private final FaithDoctrineLinkMapper faithDoctrineLinkMapper;
    private final FaithClassicMapper faithClassicMapper;
    private final FaithClassicLinkMapper faithClassicLinkMapper;
    private final FaithIdealMapper faithIdealMapper;
    private final FaithClassicIdealMapper faithClassicIdealMapper;
    private final FaithSectClassicLinkMapper faithSectClassicLinkMapper;
    private final FaithSectService faithSectService;
    private final FaithIdealEffectService faithIdealEffectService;
    private final FaithSectRelationService faithSectRelationService;

    @Override
    public List<Faith> listAll() {
        List<Faith> faiths = faithMapper.selectList(
                Wrappers.lambdaQuery(Faith.class).orderByAsc(Faith::getId));
        List<FaithSect> allSects = faithSectService.listAll();
        Map<Long, List<FaithSect>> sectsByFaith = allSects.stream()
                .collect(Collectors.groupingBy(FaithSect::getFaithId, LinkedHashMap::new, Collectors.toList()));
        for (Faith faith : faiths) {
            faith.setClassicCount(faithClassicLinkMapper.selectCount(
                    Wrappers.lambdaQuery(FaithClassicLink.class)
                            .eq(FaithClassicLink::getFaithId, faith.getId())).intValue());
            List<FaithSect> sects = sectsByFaith.getOrDefault(faith.getId(), Collections.emptyList());
            faith.setSects(sects);
            faith.setSectCount(sects.size());
        }
        return faiths;
    }

    @Override
    public Faith getById(Long id) {
        Faith faith = requireFaith(id);
        faith.setSects(faithSectService.listByFaith(id));

        List<FaithClassicLink> classicLinks = faithClassicLinkMapper.selectList(
                Wrappers.lambdaQuery(FaithClassicLink.class)
                        .eq(FaithClassicLink::getFaithId, id)
                        .orderByAsc(FaithClassicLink::getSortOrder)
                        .orderByAsc(FaithClassicLink::getId));
        faith.setClassicIds(classicLinks.stream().map(FaithClassicLink::getClassicId)
                .filter(Objects::nonNull).collect(Collectors.toList()));
        Map<Long, FaithClassic> classicMap = classicLinks.isEmpty()
                ? Collections.emptyMap()
                : faithClassicMapper.selectBatchIds(faith.getClassicIds()).stream()
                        .collect(Collectors.toMap(FaithClassic::getId, c -> c, (a, b) -> a));
        faith.setClassics(classicLinks.stream().map(link -> classicMap.get(link.getClassicId()))
                .filter(Objects::nonNull).collect(Collectors.toList()));
        faithIdealEffectService.attachIdeals(faith.getClassics());
        return faith;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Faith create() {
        Faith faith = new Faith();
        faith.setCode(newFaithCode());
        faith.setName("新信仰");
        faith.setFaithType("POLYTHEISM");
        faithMapper.insert(faith);
        faithSectService.create(faith.getId(), null);
        return getById(faith.getId());
    }

    private String newFaithCode() {
        return "FAITH_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Faith update(Long id, Faith input) {
        Faith faith = requireFaith(id);
        if (input == null || !StringUtils.hasText(input.getName())) {
            throw new IllegalArgumentException("信仰名称不能为空");
        }
        faith.setName(input.getName().trim());
        faith.setFaithType(normalizeFaithType(input.getFaithType()));
        faith.setDescription(input.getDescription());
        faith.setOrigin(input.getOrigin());
        faith.setRegion(input.getRegion());
        faith.setSymbol(input.getSymbol());
        faithMapper.updateById(faith);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireFaith(id);
        long characterCount = characterMapper.selectCount(Wrappers.lambdaQuery(Character.class)
                .eq(Character::getFaithId, id));
        if (characterCount > 0) {
            throw new IllegalArgumentException("该信仰仍被 " + characterCount
                    + " 位角色选用，请先在角色页面改选或清空信仰后再删除");
        }
        for (FaithSect sect : faithSectService.listByFaith(id)) {
            faithSectService.delete(sect.getId());
        }
        faithClassicLinkMapper.deleteByFaithId(id);
        faithMapper.deleteById(id);
    }

    @Override
    public List<FaithDoctrineGroup> listDoctrineGroups() {
        return faithDoctrineGroupMapper.selectList(null).stream()
                .sorted(Comparator.comparingInt((FaithDoctrineGroup g) -> DoctrineTypes.sortKey(g.getCategory()))
                        .thenComparing(g -> g.getSortOrder() == null ? 0 : g.getSortOrder())
                        .thenComparing(FaithDoctrineGroup::getId))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithDoctrineGroup createDoctrineGroup(FaithDoctrineGroup group) {
        validateDoctrineGroup(group, null);
        if (!StringUtils.hasText(group.getCode())) {
            group.setCode("DG_" + UUID.randomUUID().toString().replace("-", "")
                    .substring(0, 12).toUpperCase(Locale.ROOT));
        }
        group.setId(null);
        if (group.getSortOrder() == null) {
            List<FaithDoctrineGroup> peers = faithDoctrineGroupMapper.selectList(
                    Wrappers.lambdaQuery(FaithDoctrineGroup.class)
                            .eq(FaithDoctrineGroup::getCategory, group.getCategory())
                            .orderByDesc(FaithDoctrineGroup::getSortOrder));
            group.setSortOrder(maxSortOrder(peers.stream().map(FaithDoctrineGroup::getSortOrder)
                    .collect(Collectors.toList())) + 10);
        }
        faithDoctrineGroupMapper.insert(group);
        return faithDoctrineGroupMapper.selectById(group.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithDoctrineGroup updateDoctrineGroup(Long id, FaithDoctrineGroup input) {
        FaithDoctrineGroup existing = faithDoctrineGroupMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("派系组织分组不存在，ID: " + id);
        }
        validateDoctrineGroup(input, id);
        if (!StringUtils.hasText(input.getCode())) {
            input.setCode(existing.getCode());
        }
        if (input.getSortOrder() == null) {
            input.setSortOrder(existing.getSortOrder());
        }
        input.setId(id);
        faithDoctrineGroupMapper.updateById(input);
        // 分组改归其他大类时，子选项分类同步跟随
        faithDoctrineMapper.update(new FaithDoctrine(),
                Wrappers.lambdaUpdate(FaithDoctrine.class)
                        .eq(FaithDoctrine::getGroupId, id)
                        .set(FaithDoctrine::getCategory, input.getCategory()));
        return faithDoctrineGroupMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDoctrineGroup(Long id) {
        if (faithDoctrineGroupMapper.selectById(id) == null) {
            return;
        }
        List<FaithDoctrine> options = faithDoctrineMapper.selectList(
                Wrappers.lambdaQuery(FaithDoctrine.class).eq(FaithDoctrine::getGroupId, id));
        for (FaithDoctrine option : options) {
            faithDoctrineLinkMapper.deleteByDoctrineId(option.getId());
        }
        faithDoctrineMapper.delete(Wrappers.lambdaQuery(FaithDoctrine.class).eq(FaithDoctrine::getGroupId, id));
        faithDoctrineGroupMapper.deleteById(id);
        faithSectRelationService.recalculateAll();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<FaithDoctrineGroup> moveDoctrineGroup(Long id, String direction) {
        FaithDoctrineGroup current = faithDoctrineGroupMapper.selectById(id);
        if (current == null) {
            throw new IllegalArgumentException("派系组织分组不存在，ID: " + id);
        }
        boolean up = "up".equalsIgnoreCase(direction);
        boolean down = "down".equalsIgnoreCase(direction);
        if (!up && !down) {
            throw new IllegalArgumentException("移动方向不合法，仅支持 up / down");
        }
        List<FaithDoctrineGroup> peers = faithDoctrineGroupMapper.selectList(
                Wrappers.lambdaQuery(FaithDoctrineGroup.class)
                        .eq(FaithDoctrineGroup::getCategory, current.getCategory())
                        .orderByAsc(FaithDoctrineGroup::getSortOrder)
                        .orderByAsc(FaithDoctrineGroup::getId));
        int index = -1;
        for (int i = 0; i < peers.size(); i++) {
            if (id.equals(peers.get(i).getId())) {
                index = i;
                break;
            }
        }
        int target = index + (up ? -1 : 1);
        if (index >= 0 && target >= 0 && target < peers.size()) {
            FaithDoctrineGroup moved = peers.remove(index);
            peers.add(target, moved);
            int order = 10;
            for (FaithDoctrineGroup group : peers) {
                FaithDoctrineGroup update = new FaithDoctrineGroup();
                update.setId(group.getId());
                update.setSortOrder(order);
                order += 10;
                faithDoctrineGroupMapper.updateById(update);
            }
        }
        return listDoctrineGroups();
    }

    @Override
    public List<FaithDoctrine> listDoctrines() {
        Map<Long, FaithDoctrineGroup> groupMap = faithDoctrineGroupMapper.selectList(null).stream()
                .collect(Collectors.toMap(FaithDoctrineGroup::getId, g -> g, (a, b) -> a));
        List<FaithDoctrine> doctrines = faithDoctrineMapper.selectList(null);
        Comparator<FaithDoctrine> comparator = Comparator
                .comparingInt((FaithDoctrine d) -> DoctrineTypes.sortKey(d.getCategory()))
                .thenComparingInt(d -> {
                    FaithDoctrineGroup g = groupMap.get(d.getGroupId());
                    return g == null || g.getSortOrder() == null ? 0 : g.getSortOrder();
                })
                .thenComparingInt(d -> d.getSortOrder() == null ? 0 : d.getSortOrder())
                .thenComparing(FaithDoctrine::getId);
        for (FaithDoctrine doctrine : doctrines) {
            FaithDoctrineGroup group = groupMap.get(doctrine.getGroupId());
            if (group != null) doctrine.setGroupName(group.getName());
        }
        return doctrines.stream().sorted(comparator).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithDoctrine createDoctrine(FaithDoctrine doctrine) {
        validateDoctrine(doctrine, null);
        if (!StringUtils.hasText(doctrine.getCode())) {
            doctrine.setCode("TENET_" + UUID.randomUUID().toString().replace("-", "")
                    .substring(0, 12).toUpperCase(Locale.ROOT));
        }
        doctrine.setId(null);
        if (doctrine.getSortOrder() == null) {
            List<FaithDoctrine> peers = faithDoctrineMapper.selectList(
                    Wrappers.lambdaQuery(FaithDoctrine.class)
                            .eq(FaithDoctrine::getGroupId, doctrine.getGroupId())
                            .orderByDesc(FaithDoctrine::getSortOrder));
            doctrine.setSortOrder(maxSortOrder(peers.stream().map(FaithDoctrine::getSortOrder)
                    .collect(Collectors.toList())) + 10);
        }
        faithDoctrineMapper.insert(doctrine);
        return faithDoctrineMapper.selectById(doctrine.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithDoctrine updateDoctrine(Long id, FaithDoctrine input) {
        FaithDoctrine existing = faithDoctrineMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("派系组织不存在，ID: " + id);
        }
        if (input.getGroupId() == null) {
            input.setGroupId(existing.getGroupId());
        }
        if (!StringUtils.hasText(input.getCode())) {
            input.setCode(existing.getCode());
        }
        validateDoctrine(input, id);
        input.setId(id);
        faithDoctrineMapper.updateById(input);
        return faithDoctrineMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDoctrine(Long id) {
        if (faithDoctrineMapper.selectById(id) == null) {
            return;
        }
        faithDoctrineLinkMapper.deleteByDoctrineId(id);
        faithDoctrineMapper.deleteById(id);
        faithSectRelationService.recalculateAll();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<FaithDoctrine> moveDoctrine(Long id, String direction) {
        FaithDoctrine current = faithDoctrineMapper.selectById(id);
        if (current == null) {
            throw new IllegalArgumentException("派系组织不存在，ID: " + id);
        }
        boolean up = "up".equalsIgnoreCase(direction);
        boolean down = "down".equalsIgnoreCase(direction);
        if (!up && !down) {
            throw new IllegalArgumentException("移动方向不合法，仅支持 up / down");
        }
        if (current.getGroupId() == null) {
            return listDoctrines();
        }
        List<FaithDoctrine> peers = faithDoctrineMapper.selectList(
                Wrappers.lambdaQuery(FaithDoctrine.class)
                        .eq(FaithDoctrine::getGroupId, current.getGroupId())
                        .orderByAsc(FaithDoctrine::getSortOrder)
                        .orderByAsc(FaithDoctrine::getId));
        int index = -1;
        for (int i = 0; i < peers.size(); i++) {
            if (id.equals(peers.get(i).getId())) {
                index = i;
                break;
            }
        }
        int target = index + (up ? -1 : 1);
        if (index >= 0 && target >= 0 && target < peers.size()) {
            FaithDoctrine moved = peers.remove(index);
            peers.add(target, moved);
            int order = 10;
            for (FaithDoctrine doctrine : peers) {
                FaithDoctrine update = new FaithDoctrine();
                update.setId(doctrine.getId());
                update.setSortOrder(order);
                order += 10;
                faithDoctrineMapper.updateById(update);
            }
        }
        return listDoctrines();
    }

    private void validateDoctrineGroup(FaithDoctrineGroup group, Long id) {
        if (group == null || !StringUtils.hasText(group.getName())) {
            throw new IllegalArgumentException("派系组织分组名称不能为空");
        }
        group.setCategory(normalizeCategory(group.getCategory()));
        if (!StringUtils.hasText(group.getCode())) {
            return;
        }
        String code = group.getCode().trim().toUpperCase(Locale.ROOT);
        LambdaQueryWrapper<FaithDoctrineGroup> dup = Wrappers.lambdaQuery(FaithDoctrineGroup.class)
                .eq(FaithDoctrineGroup::getCode, code);
        if (id != null) dup.ne(FaithDoctrineGroup::getId, id);
        if (faithDoctrineGroupMapper.selectCount(dup) > 0) {
            throw new IllegalArgumentException("派系组织分组代号已存在: " + code);
        }
        group.setCode(code);
    }

    private void validateDoctrine(FaithDoctrine doctrine, Long id) {
        if (doctrine == null || !StringUtils.hasText(doctrine.getName())) {
            throw new IllegalArgumentException("派系组织名称不能为空");
        }
        if (doctrine.getGroupId() == null) {
            String category = normalizeCategory(doctrine.getCategory());
            List<FaithDoctrineGroup> candidates = listDoctrineGroups().stream()
                    .filter(g -> category.equals(g.getCategory()))
                    .collect(Collectors.toList());
            if (candidates.isEmpty()) {
                throw new IllegalArgumentException("派系组织分组不存在，请先在该分类下新建分组");
            }
            doctrine.setGroupId(candidates.get(0).getId());
        }
        FaithDoctrineGroup group = faithDoctrineGroupMapper.selectById(doctrine.getGroupId());
        if (group == null) {
            throw new IllegalArgumentException("派系组织分组不存在，ID: " + doctrine.getGroupId());
        }
        doctrine.setCategory(group.getCategory());
        if (!StringUtils.hasText(doctrine.getCode())) {
            return;
        }
        String code = doctrine.getCode().trim().toUpperCase(Locale.ROOT);
        LambdaQueryWrapper<FaithDoctrine> dup = Wrappers.lambdaQuery(FaithDoctrine.class).eq(FaithDoctrine::getCode, code);
        if (id != null) dup.ne(FaithDoctrine::getId, id);
        if (faithDoctrineMapper.selectCount(dup) > 0) {
            throw new IllegalArgumentException("派系组织代号已存在: " + code);
        }
        doctrine.setCode(code);
    }

    private int maxSortOrder(List<Integer> orders) {
        return orders.stream().filter(Objects::nonNull).mapToInt(Integer::intValue).max().orElse(0);
    }

    @Override
    public List<FaithClassic> listClassics() {
        List<FaithClassic> classics = faithClassicMapper.selectList(
                Wrappers.lambdaQuery(FaithClassic.class)
                        .orderByAsc(FaithClassic::getSortOrder)
                        .orderByAsc(FaithClassic::getId));
        faithIdealEffectService.attachIdeals(classics);
        return classics;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithClassic createClassic(FaithClassic classic) {
        validateClassic(classic);
        classic.setId(null);
        classic.setCategory(normalizeClassicCategory(classic.getCategory()));
        if (classic.getSortOrder() == null) {
            classic.setSortOrder(listClassics().size() + 1);
        }
        faithClassicMapper.insert(classic);
        return faithClassicMapper.selectById(classic.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithClassic updateClassic(Long id, FaithClassic input) {
        FaithClassic existing = faithClassicMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("经典不存在，ID: " + id);
        }
        validateClassic(input);
        input.setId(id);
        input.setCategory(normalizeClassicCategory(input.getCategory()));
        if (input.getSortOrder() == null) {
            input.setSortOrder(existing.getSortOrder() == null ? 0 : existing.getSortOrder());
        }
        faithClassicMapper.updateFull(input);
        return faithClassicMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteClassic(Long id) {
        if (faithClassicMapper.selectById(id) == null) {
            return;
        }
        faithClassicLinkMapper.deleteByClassicId(id);
        faithSectClassicLinkMapper.deleteByClassicId(id);
        faithClassicMapper.deleteById(id);
        // 经典引用变化会影响所有派系关系的分歧度
        faithSectRelationService.recalculateAll();
    }

    private void validateClassic(FaithClassic classic) {
        if (classic == null || !StringUtils.hasText(classic.getTitle())) {
            throw new IllegalArgumentException("经典名称不能为空");
        }
        classic.setTitle(classic.getTitle().trim());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Faith saveClassics(Long id, List<Long> classicIds) {
        requireFaith(id);
        Set<Long> unique = new LinkedHashSet<>();
        for (Long classicId : classicIds == null ? new ArrayList<Long>() : classicIds) {
            if (classicId == null || !unique.add(classicId)) continue;
            if (faithClassicMapper.selectById(classicId) == null) {
                throw new IllegalArgumentException("经典不存在，ID: " + classicId);
            }
        }
        faithClassicLinkMapper.deleteByFaithId(id);
        int index = 1;
        for (Long classicId : unique) {
            FaithClassicLink link = new FaithClassicLink();
            link.setFaithId(id);
            link.setClassicId(classicId);
            link.setSortOrder(index++);
            faithClassicLinkMapper.insert(link);
        }
        // 信仰正典清单变化会改变同信仰派系的异典判定
        faithSectRelationService.recalculateAll();
        return getById(id);
    }

    @Override
    public List<FaithIdeal> listIdeals() {
        List<FaithIdeal> ideals = faithIdealMapper.selectList(null);
        return ideals.stream()
                .sorted(Comparator.comparingInt((FaithIdeal i) ->
                                IDEAL_CATEGORIES.indexOf(normalizeIdealCategoryForSort(i.getCategory())))
                        .thenComparing(i -> i.getSortOrder() == null ? 0 : i.getSortOrder())
                        .thenComparing(FaithIdeal::getId))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithIdeal createIdeal(FaithIdeal ideal) {
        validateIdeal(ideal, null);
        ideal.setId(null);
        ideal.setCategory(normalizeIdealCategory(ideal.getCategory()));
        if (!StringUtils.hasText(ideal.getCode())) {
            ideal.setCode("IDEAL_" + UUID.randomUUID().toString().replace("-", "")
                    .substring(0, 12).toUpperCase(Locale.ROOT));
        }
        if (ideal.getSortOrder() == null) {
            ideal.setSortOrder(listIdeals().size() + 1);
        }
        faithIdealMapper.insert(ideal);
        return faithIdealMapper.selectById(ideal.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithIdeal updateIdeal(Long id, FaithIdeal input) {
        FaithIdeal existing = faithIdealMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("理念不存在，ID: " + id);
        }
        if (!StringUtils.hasText(input.getCode())) {
            input.setCode(existing.getCode());
        }
        validateIdeal(input, id);
        input.setId(id);
        input.setCategory(normalizeIdealCategory(input.getCategory()));
        if (input.getSortOrder() == null) {
            input.setSortOrder(existing.getSortOrder() == null ? 0 : existing.getSortOrder());
        }
        faithIdealMapper.updateFull(input);
        return faithIdealMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteIdeal(Long id) {
        if (faithIdealMapper.selectById(id) == null) {
            return;
        }
        faithClassicIdealMapper.deleteByIdealId(id);
        faithIdealMapper.deleteById(id);
    }

    @Override
    public List<FaithIdeal> listClassicIdeals(Long classicId) {
        FaithClassic classic = faithClassicMapper.selectById(classicId);
        if (classic == null) {
            throw new IllegalArgumentException("经典不存在，ID: " + classicId);
        }
        faithIdealEffectService.attachIdeals(Collections.singletonList(classic));
        return classic.getIdeals() == null ? Collections.emptyList() : classic.getIdeals();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FaithClassic saveClassicIdeals(Long classicId, List<Long> idealIds) {
        if (faithClassicMapper.selectById(classicId) == null) {
            throw new IllegalArgumentException("经典不存在，ID: " + classicId);
        }
        Set<Long> unique = new LinkedHashSet<>();
        for (Long idealId : idealIds == null ? new ArrayList<Long>() : idealIds) {
            if (idealId == null || !unique.add(idealId)) continue;
            if (faithIdealMapper.selectById(idealId) == null) {
                throw new IllegalArgumentException("理念不存在，ID: " + idealId);
            }
        }
        faithClassicIdealMapper.deleteByClassicId(classicId);
        int index = 1;
        for (Long idealId : unique) {
            FaithClassicIdeal link = new FaithClassicIdeal();
            link.setClassicId(classicId);
            link.setIdealId(idealId);
            link.setSortOrder(index++);
            faithClassicIdealMapper.insert(link);
        }
        return listClassics().stream().filter(c -> classicId.equals(c.getId()))
                .findFirst().orElse(null);
    }

    private void validateIdeal(FaithIdeal ideal, Long id) {
        if (ideal == null || !StringUtils.hasText(ideal.getName())) {
            throw new IllegalArgumentException("理念名称不能为空");
        }
        ideal.setName(ideal.getName().trim());
        ideal.setCategory(normalizeIdealCategory(ideal.getCategory()));
        validateIdealEffects(ideal);
        if (!StringUtils.hasText(ideal.getCode())) {
            return;
        }
        String code = ideal.getCode().trim().toUpperCase(Locale.ROOT);
        LambdaQueryWrapper<FaithIdeal> dup = Wrappers.lambdaQuery(FaithIdeal.class).eq(FaithIdeal::getCode, code);
        if (id != null) dup.ne(FaithIdeal::getId, id);
        if (faithIdealMapper.selectCount(dup) > 0) {
            throw new IllegalArgumentException("理念代号已存在: " + code);
        }
        ideal.setCode(code);
    }

    /** 每条理念五项增减各在 -5~5，且合计为 0；空值按 0 归一化后落库 */
    private void validateIdealEffects(FaithIdeal ideal) {
        Integer[] values = {
                ideal.getDestruction(), ideal.getFusion(), ideal.getOrder(),
                ideal.getReason(), ideal.getNature()
        };
        int sum = 0;
        for (int i = 0; i < values.length; i++) {
            int value = values[i] == null ? 0 : values[i];
            if (value < -5 || value > 5) {
                throw new IllegalArgumentException("「" + IDEOLOGY_LABELS[i] + "」增减须在 -5 ~ 5 之间");
            }
            sum += value;
        }
        if (sum != 0 && com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled()) {
            throw new IllegalArgumentException("五项社会理念合计必须为 0（当前合计 " + sum + "）");
        }
        ideal.setDestruction(values[0] == null ? 0 : values[0]);
        ideal.setFusion(values[1] == null ? 0 : values[1]);
        ideal.setOrder(values[2] == null ? 0 : values[2]);
        ideal.setReason(values[3] == null ? 0 : values[3]);
        ideal.setNature(values[4] == null ? 0 : values[4]);
    }

    private Faith requireFaith(Long id) {
        if (id == null) throw new IllegalArgumentException("信仰ID不能为空");
        Faith faith = faithMapper.selectById(id);
        if (faith == null) throw new IllegalArgumentException("信仰不存在，ID: " + id);
        return faith;
    }

    private String normalizeFaithType(String value) {
        if (!StringUtils.hasText(value)) return "POLYTHEISM";
        String type = value.trim().toUpperCase(Locale.ROOT);
        if (!FAITH_TYPES.contains(type)) {
            throw new IllegalArgumentException("信仰类型不合法：" + value);
        }
        return type;
    }

    private String normalizeCategory(String value) {
        if (!StringUtils.hasText(value)) return DoctrineTypes.ORGANIZATION;
        String category = DoctrineTypes.normalize(value);
        if (category == null) {
            throw new IllegalArgumentException("派系组织分类不合法：" + value);
        }
        return category;
    }

    private String normalizeClassicCategory(String value) {
        if (!StringUtils.hasText(value)) return "OTHER";
        String category = value.trim().toUpperCase(Locale.ROOT);
        if (!CLASSIC_CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("经典类别不合法：" + value);
        }
        return category;
    }

    private String normalizeIdealCategory(String value) {
        if (!StringUtils.hasText(value)) return "OTHER";
        String category = value.trim().toUpperCase(Locale.ROOT);
        if (!IDEAL_CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("理念类型不合法：" + value);
        }
        return category;
    }

    private String normalizeIdealCategoryForSort(String value) {
        return IDEAL_CATEGORIES.contains(value) ? value : "OTHER";
    }
}
