package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.CultureEthos;
import com.fantasy.world.common.UnlockType;
import com.fantasy.world.entity.Blueprint;
import com.fantasy.world.entity.Character;
import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.Drill;
import com.fantasy.world.entity.EquipmentEnhancement;
import com.fantasy.world.entity.CultureCustom;
import com.fantasy.world.entity.CultureCustomLink;
import com.fantasy.world.entity.CultureReference;
import com.fantasy.world.entity.CultureValue;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.entity.ValueOption;
import com.fantasy.world.mapper.BlueprintMapper;
import com.fantasy.world.mapper.CharacterMapper;
import com.fantasy.world.mapper.CultureCustomLinkMapper;
import com.fantasy.world.mapper.CultureCustomMapper;
import com.fantasy.world.mapper.CultureMapper;
import com.fantasy.world.mapper.CultureReferenceMapper;
import com.fantasy.world.mapper.CultureValueMapper;
import com.fantasy.world.mapper.DrillMapper;
import com.fantasy.world.mapper.EquipmentEnhancementMapper;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.mapper.ValueAxisMapper;
import com.fantasy.world.mapper.ValueOptionMapper;
import com.fantasy.world.service.CultureService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 文化模块业务实现。文化是社群意识形态，不与种族绑定；价值尺度复用通用价值观轴。
 */
@Service
@RequiredArgsConstructor
public class CultureServiceImpl implements CultureService {

    private static final List<String> ATTITUDES = Arrays.asList("OFFICIAL", "RECOGNIZED", "TOLERATED", "OPPOSED");

    private final CultureMapper cultureMapper;
    private final CultureValueMapper cultureValueMapper;
    private final CultureCustomMapper cultureCustomMapper;
    private final CultureCustomLinkMapper cultureCustomLinkMapper;
    private final CultureReferenceMapper cultureReferenceMapper;
    private final ValueAxisMapper valueAxisMapper;
    private final ValueOptionMapper valueOptionMapper;
    private final FactionMapper factionMapper;
    private final DrillMapper drillMapper;
    private final BlueprintMapper blueprintMapper;
    private final EquipmentEnhancementMapper equipmentEnhancementMapper;
    private final CharacterMapper characterMapper;
    private final FactionValueScopeService factionValueScopeService;

    @Override
    public List<Culture> listAll() {
        List<Culture> list = cultureMapper.selectList(
                Wrappers.lambdaQuery(Culture.class).orderByAsc(Culture::getId));
        for (Culture culture : list) {
            culture.setReferenceCount(Math.toIntExact(
                    cultureReferenceMapper.selectCount(
                            Wrappers.lambdaQuery(CultureReference.class)
                                    .eq(CultureReference::getCultureId, culture.getId()))));
            enrichHierarchy(culture);
        }
        return list;
    }

    @Override
    public Culture getById(Long id) {
        Culture culture = requireCulture(id);
        Map<Long, Long> choices = new LinkedHashMap<>();
        for (CultureValue link : cultureValueMapper.selectList(
                Wrappers.lambdaQuery(CultureValue.class).eq(CultureValue::getCultureId, id))) {
            choices.put(link.getAxisId(), link.getOptionId());
        }
        culture.setValueChoices(choices);
        culture.setCustoms(customViewsOf(id));
        culture.setReferences(cultureReferenceMapper.selectList(
                Wrappers.lambdaQuery(CultureReference.class)
                        .eq(CultureReference::getCultureId, id)
                        .orderByAsc(CultureReference::getId)));
        culture.setAvailableAxes(listAvailableAxesForCulture(id));
        culture.setReferenceCount(culture.getReferences().size());
        enrichHierarchy(culture);
        return culture;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Culture create() {
        return createSub(null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Culture createSub(Long parentId) {
        Culture parent = null;
        if (parentId != null) {
            parent = requireCulture(parentId);
        }
        Culture culture = new Culture();
        culture.setName(parent == null ? "未命名文化" : "未命名亚文化");
        culture.setDescription("");
        culture.setCommunityScale(parent == null ? "城邦" : parent.getCommunityScale());
        culture.setCreed("");
        culture.setOrigin(parent == null ? "" : parent.getOrigin());
        culture.setRegion(parent == null ? "" : parent.getRegion());
        culture.setCarrier("");
        // 亚文化以主文化的精神特质为起点，之后可独立改选
        culture.setEthos(parent == null ? null : parent.getEthos());
        culture.setParentId(parentId);
        cultureMapper.insert(culture);

        // 亚文化创建时以上级文化为模板，复制一份价值尺度与习俗作为起点，之后各自独立编辑
        if (parent != null) {
            List<CultureValue> values = cultureValueMapper.selectList(
                    Wrappers.lambdaQuery(CultureValue.class).eq(CultureValue::getCultureId, parentId));
            for (CultureValue value : values) {
                CultureValue copy = new CultureValue();
                copy.setCultureId(culture.getId());
                copy.setAxisId(value.getAxisId());
                copy.setOptionId(value.getOptionId());
                cultureValueMapper.insert(copy);
            }
            // 亚文化继承主文化的习俗引用（共享库条目，不复制内容）
            List<CultureCustomLink> links = cultureCustomLinkMapper.selectList(
                    Wrappers.lambdaQuery(CultureCustomLink.class)
                            .eq(CultureCustomLink::getCultureId, parentId)
                            .orderByAsc(CultureCustomLink::getSortOrder));
            for (CultureCustomLink link : links) {
                CultureCustomLink copy = new CultureCustomLink();
                copy.setCultureId(culture.getId());
                copy.setCustomId(link.getCustomId());
                copy.setSortOrder(link.getSortOrder());
                cultureCustomLinkMapper.insert(copy);
            }
        }
        return getById(culture.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Culture update(Long id, Culture input) {
        Culture culture = requireCulture(id);
        if (input == null || !StringUtils.hasText(input.getName())) {
            throw new IllegalArgumentException("文化名称不能为空");
        }
        culture.setName(input.getName());
        culture.setDescription(input.getDescription());
        culture.setCommunityScale(input.getCommunityScale());
        culture.setCreed(input.getCreed());
        culture.setOrigin(input.getOrigin());
        culture.setRegion(input.getRegion());
        culture.setCarrier(input.getCarrier());

        Long newParentId = input.getParentId();
        if (newParentId != null) {
            if (newParentId.equals(id)) {
                throw new IllegalArgumentException("文化不能将自身设为主文化");
            }
            requireCulture(newParentId);
            checkNoCycle(id, newParentId);
        }
        boolean parentChanged = !Objects.equals(culture.getParentId(), newParentId);
        culture.setParentId(newParentId);
        cultureMapper.updateById(culture);
        if (parentChanged) {
            // 父链变化会影响「主文化 + 亚文化」的合计口径，需重算所有阵营的主流派生
            factionValueScopeService.refreshAllFactions();
        }
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireCulture(id);
        if (cultureMapper.countChildren(id) > 0) {
            throw new IllegalArgumentException("该文化存在亚文化，请先调整亚文化归属或删除亚文化后再删除主文化");
        }
        List<CultureReference> refs = cultureReferenceMapper.selectList(
                Wrappers.lambdaQuery(CultureReference.class).eq(CultureReference::getCultureId, id));
        if (!refs.isEmpty()) {
            throw new IllegalArgumentException("该文化仍被 " + refs.size()
                    + " 个阵营引用，请先在各阵营的文化配置中移除并重新分配占比后再删除");
        }
        long drillCount = drillMapper.selectCount(Wrappers.lambdaQuery(Drill.class)
                .eq(Drill::getUnlockType, UnlockType.CULTURE).eq(Drill::getUnlockNodeId, id));
        long blueprintCount = blueprintMapper.selectCount(Wrappers.lambdaQuery(Blueprint.class)
                .eq(Blueprint::getUnlockType, UnlockType.CULTURE).eq(Blueprint::getUnlockNodeId, id));
        long enhancementCount = equipmentEnhancementMapper.selectCount(Wrappers.lambdaQuery(EquipmentEnhancement.class)
                .eq(EquipmentEnhancement::getUnlockType, UnlockType.CULTURE)
                .eq(EquipmentEnhancement::getUnlockNodeId, id));
        if (drillCount + blueprintCount + enhancementCount > 0) {
            throw new IllegalArgumentException("该文化仍绑定 " + drillCount + " 个训练操典、"
                    + blueprintCount + " 个制造图纸与 " + enhancementCount
                    + " 项装备强化，请先在文化编辑页删除或改绑后再删除文化");
        }
        long characterCount = characterMapper.selectCount(Wrappers.lambdaQuery(Character.class)
                .eq(Character::getCultureId, id));
        if (characterCount > 0) {
            throw new IllegalArgumentException("该文化仍被 " + characterCount
                    + " 位角色作为所属文化，请先在角色页面改选其他文化后再删除");
        }
        cultureValueMapper.deleteByCultureId(id);
        cultureCustomLinkMapper.deleteByCultureId(id);
        cultureMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Culture setValue(Long id, Long axisId, Long optionId) {
        requireCulture(id);
        if (axisId == null) {
            throw new IllegalArgumentException("必须指定价值观轴");
        }
        if (optionId == null) {
            cultureValueMapper.deleteByCultureAndAxis(id, axisId);
            factionValueScopeService.pruneForCulture(id);
            return getById(id);
        }
        ValueAxis axis = valueAxisMapper.selectById(axisId);
        boolean usable = axis != null && Boolean.TRUE.equals(axis.getEnabled())
                && ("COMMON".equals(axis.getCategory())
                    || ("CULTURE".equals(axis.getCategory()) && id.equals(axis.getCultureId())));
        if (!usable) {
            throw new IllegalArgumentException("该价值观轴不可用于该文化");
        }
        ValueOption option = valueOptionMapper.selectById(optionId);
        if (option == null || !axisId.equals(option.getAxisId())) {
            throw new IllegalArgumentException("尺度不存在或不属于该价值观轴");
        }
        cultureValueMapper.deleteByCultureAndAxis(id, axisId);
        CultureValue link = new CultureValue();
        link.setCultureId(id);
        link.setAxisId(axisId);
        link.setOptionId(optionId);
        cultureValueMapper.insert(link);
        // 尺度收窄后，引用该文化的主流 / 官方阵营可能有越界选择，及时清理
        factionValueScopeService.pruneForCulture(id);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Culture saveCustoms(Long id, List<Long> customIds) {
        requireCulture(id);
        Set<Long> unique = new LinkedHashSet<>();
        for (Long customId : customIds == null ? new ArrayList<Long>() : customIds) {
            if (customId == null || !unique.add(customId)) continue;
            if (cultureCustomMapper.selectById(customId) == null) {
                throw new IllegalArgumentException("习俗库条目不存在，ID: " + customId);
            }
        }
        cultureCustomLinkMapper.deleteByCultureId(id);
        int index = 1;
        for (Long customId : unique) {
            CultureCustomLink link = new CultureCustomLink();
            link.setCultureId(id);
            link.setCustomId(customId);
            link.setSortOrder(index++);
            cultureCustomLinkMapper.insert(link);
        }
        return getById(id);
    }

    @Override
    public List<Map<String, Object>> listEthoses() {
        return CultureEthos.options();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Culture saveEthos(Long id, String code) {
        Culture culture = requireCulture(id);
        String normalized = CultureEthos.normalize(code);
        if (code != null && !code.trim().isEmpty() && normalized == null) {
            throw new IllegalArgumentException("未知的精神特质编码：" + code);
        }
        // updateById 会忽略 null，清除特质必须用显式 set，否则旧值清不掉
        cultureMapper.update(null, Wrappers.lambdaUpdate(Culture.class)
                .eq(Culture::getId, id)
                .set(Culture::getEthos, normalized));
        return getById(id);
    }

    @Override
    public List<CultureCustom> listCustoms() {
        return cultureCustomMapper.selectList(
                Wrappers.lambdaQuery(CultureCustom.class)
                        .orderByAsc(CultureCustom::getSortOrder)
                        .orderByAsc(CultureCustom::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CultureCustom createCustom(CultureCustom custom) {
        validateCustom(custom);
        custom.setId(null);
        if (custom.getSortOrder() == null) {
            custom.setSortOrder(listCustoms().size() + 1);
        }
        cultureCustomMapper.insert(custom);
        return cultureCustomMapper.selectById(custom.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CultureCustom updateCustom(Long id, CultureCustom input) {
        CultureCustom existing = cultureCustomMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("习俗库条目不存在，ID: " + id);
        }
        validateCustom(input);
        input.setId(id);
        if (input.getSortOrder() == null) {
            input.setSortOrder(existing.getSortOrder() == null ? 0 : existing.getSortOrder());
        }
        cultureCustomMapper.updateById(input);
        return cultureCustomMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCustom(Long id) {
        if (cultureCustomMapper.selectById(id) == null) {
            return;
        }
        cultureCustomLinkMapper.deleteByCustomId(id);
        cultureCustomMapper.deleteById(id);
    }

    private void validateCustom(CultureCustom custom) {
        if (custom == null || !StringUtils.hasText(custom.getTitle())) {
            throw new IllegalArgumentException("习俗名称不能为空");
        }
        custom.setTitle(custom.getTitle().trim());
        if (!StringUtils.hasText(custom.getCategory())) {
            custom.setCategory("习俗");
        }
    }

    /** 某文化引用的习俗视图：带库条目字段与自定义 ID / 顺序 */
    private List<CultureCustom> customViewsOf(Long cultureId) {
        List<CultureCustomLink> links = cultureCustomLinkMapper.selectList(
                Wrappers.lambdaQuery(CultureCustomLink.class)
                        .eq(CultureCustomLink::getCultureId, cultureId)
                        .orderByAsc(CultureCustomLink::getSortOrder)
                        .orderByAsc(CultureCustomLink::getId));
        List<CultureCustom> views = new ArrayList<>();
        for (CultureCustomLink link : links) {
            CultureCustom custom = cultureCustomMapper.selectById(link.getCustomId());
            if (custom == null) continue;
            CultureCustom view = new CultureCustom();
            view.setId(link.getCustomId());
            view.setCustomId(link.getCustomId());
            view.setCategory(custom.getCategory());
            view.setTitle(custom.getTitle());
            view.setContent(custom.getContent());
            view.setSortOrder(link.getSortOrder());
            view.setLinkSortOrder(link.getSortOrder());
            views.add(view);
        }
        return views;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Culture saveReferences(Long id, List<CultureReference> input) {
        requireCulture(id);
        // 重建引用行前先保留原占比与态度；规模 reference_level 由占比派生，不再接收前端写入
        Map<Long, String> attitudes = new LinkedHashMap<>();
        Map<Long, Integer> ratios = new LinkedHashMap<>();
        List<CultureReference> oldRefs = cultureReferenceMapper.selectList(
                Wrappers.lambdaQuery(CultureReference.class).eq(CultureReference::getCultureId, id));
        for (CultureReference old : oldRefs) {
            if (old.getFactionId() == null) {
                continue;
            }
            if (old.getAttitude() != null) {
                attitudes.put(old.getFactionId(), old.getAttitude());
            }
            ratios.put(old.getFactionId(), old.getRatio() == null ? 0 : old.getRatio());
        }
        cultureReferenceMapper.deleteByCultureId(id);
        List<CultureReference> rows = input == null ? new ArrayList<>() : input;
        Set<Long> used = new LinkedHashSet<>();
        Set<Long> affectedFactions = new LinkedHashSet<>(ratios.keySet());
        for (CultureReference item : rows) {
            if (item == null || item.getFactionId() == null || !used.add(item.getFactionId())) {
                continue;
            }
            Faction faction = factionMapper.selectById(item.getFactionId());
            if (faction == null) {
                throw new IllegalArgumentException("阵营不存在，ID: " + item.getFactionId());
            }
            Integer ratio = item.getRatio() == null
                    ? ratios.getOrDefault(item.getFactionId(), 0) : item.getRatio();
            if (ratio < 0 || ratio > 100) {
                throw new IllegalArgumentException("文化占比必须是 0~100 的整数：" + faction.getName());
            }
            String attitude = StringUtils.hasText(item.getAttitude())
                    ? item.getAttitude() : attitudes.getOrDefault(item.getFactionId(), "RECOGNIZED");
            if (!ATTITUDES.contains(attitude)) {
                throw new IllegalArgumentException("阵营态度不合法：" + attitude);
            }
            item.setId(null);
            item.setCultureId(id);
            item.setRatio(ratio);
            item.setReferenceLevel("PARTIAL");
            item.setAttitude(attitude);
            cultureReferenceMapper.insert(item);
            affectedFactions.add(item.getFactionId());
        }

        for (Long factionId : affectedFactions) {
            List<CultureReference> all = cultureReferenceMapper.selectList(
                    Wrappers.lambdaQuery(CultureReference.class).eq(CultureReference::getFactionId, factionId));
            if (all.isEmpty()) {
                continue;
            }
            int total = all.stream().mapToInt(ref -> ref.getRatio() == null ? 0 : ref.getRatio()).sum();
            if (total != 100) {
                throw new IllegalArgumentException("阵营「" + factionMapper.selectById(factionId).getName()
                        + "」的文化占比合计必须为 100%（当前 " + total + "%），请在阵营编辑页调整");
            }
            factionValueScopeService.refreshMainLevel(factionId);
            factionValueScopeService.pruneClosedAxes(factionId);
            factionValueScopeService.pruneInvalidValues(factionId);
        }
        return getById(id);
    }

    @Override
    public List<ValueAxis> listAvailableAxes() {
        List<ValueAxis> axes = valueAxisMapper.selectList(
                Wrappers.lambdaQuery(ValueAxis.class)
                        .eq(ValueAxis::getCategory, "COMMON")
                        .eq(ValueAxis::getEnabled, true)
                        .orderByAsc(ValueAxis::getSortOrder)
                        .orderByAsc(ValueAxis::getId));
        for (ValueAxis axis : axes) {
            axis.setOptions(valueOptionMapper.selectByAxisId(axis.getId()));
        }
        return axes;
    }

    @Override
    public List<ValueAxis> listAvailableAxesForCulture(Long cultureId) {
        List<ValueAxis> axes = valueAxisMapper.selectList(
                Wrappers.lambdaQuery(ValueAxis.class)
                        .eq(ValueAxis::getEnabled, true)
                        .orderByAsc(ValueAxis::getSortOrder)
                        .orderByAsc(ValueAxis::getId));
        axes.removeIf((ValueAxis axis) -> !"COMMON".equals(axis.getCategory())
                && !(cultureId != null && "CULTURE".equals(axis.getCategory())
                     && cultureId.equals(axis.getCultureId())));
        for (ValueAxis axis : axes) {
            axis.setOptions(valueOptionMapper.selectByAxisId(axis.getId()));
        }
        return axes;
    }

    /** 回填主文化名称与下级亚文化数量 */
    private void enrichHierarchy(Culture culture) {
        culture.setSubCultureCount(cultureMapper.countChildren(culture.getId()));
        if (culture.getParentId() != null) {
            Culture parent = cultureMapper.selectById(culture.getParentId());
            culture.setParentName(parent == null ? null : parent.getName());
        }
    }

    /** 沿主文化链向上追溯，防止形成循环层级 */
    private void checkNoCycle(Long selfId, Long parentId) {
        Set<Long> visited = new HashSet<>();
        Long current = parentId;
        while (current != null) {
            if ((selfId != null && selfId.equals(current)) || !visited.add(current)) {
                throw new IllegalArgumentException("主文化关系不能形成循环");
            }
            Culture parent = cultureMapper.selectById(current);
            current = parent == null ? null : parent.getParentId();
        }
    }

    private Culture requireCulture(Long id) {
        Culture culture = cultureMapper.selectById(id);
        if (culture == null) {
            throw new IllegalArgumentException("文化不存在，ID: " + id);
        }
        return culture;
    }
}
