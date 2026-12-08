package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.Era;
import com.fantasy.world.entity.AlliancePurpose;
import com.fantasy.world.entity.AllianceValueSelection;
import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.CultureValue;
import com.fantasy.world.entity.FactionValue;
import com.fantasy.world.entity.Faith;
import com.fantasy.world.entity.FaithValue;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.entity.ValueOption;
import com.fantasy.world.mapper.AlliancePurposeMapper;
import com.fantasy.world.mapper.AllianceValueSelectionMapper;
import com.fantasy.world.mapper.CultureMapper;
import com.fantasy.world.mapper.CultureValueMapper;
import com.fantasy.world.mapper.FactionValueMapper;
import com.fantasy.world.mapper.FaithMapper;
import com.fantasy.world.mapper.FaithValueMapper;
import com.fantasy.world.mapper.ValueAxisMapper;
import com.fantasy.world.mapper.ValueOptionMapper;
import com.fantasy.world.service.ValueAxisService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 价值观模块业务实现：轴与尺度的维护、合计为 0 校验、文化特有轴的权限隔离
 */
@Service
@RequiredArgsConstructor
public class ValueAxisServiceImpl implements ValueAxisService {

    private static final String CATEGORY_COMMON = "COMMON";
    private static final String CATEGORY_CULTURE = "CULTURE";
    private static final String CATEGORY_FAITH = "FAITH";
    private static final String CATEGORY_ALLIANCE_PURPOSE = "ALLIANCE_PURPOSE";
    private static final String[] OPTION_CODES = {
            "EXTREME_A", "MODERATE_A", "NEUTRAL", "MODERATE_B", "EXTREME_B"
    };
    private static final String[] IDEOLOGY_LABELS = {"毁灭", "融合", "秩序", "理性", "自然"};

    /** 五档四字成语：[名称, 释义]，与前端 values.js、迁移脚本保持一致 */
    private static final String[][] GENERIC_IDIOM_SCALES = {
            {"一意孤行", "固执己见、不顾其他"},
            {"厚此薄彼", "对一端有所偏重"},
            {"不偏不倚", "持守中间、毫无偏私"},
            {"随波逐流", "顺应另一端的变化"},
            {"剑走偏锋", "彻底倒向另一端"}
    };
    private static final Map<String, String[][]> IDIOM_SCALES = new HashMap<>();

    static {
        IDIOM_SCALES.put("OFFENSE_DEFENSE", new String[][]{
                {"穷兵黩武", "穷尽兵力、滥用武力"}, {"先发制人", "抢先出手掌握主动"},
                {"按兵不动", "克制待机、不偏不倚"}, {"以逸待劳", "养精蓄锐、后发制人"},
                {"固若金汤", "城防坚固、难以攻破"}});
        IDIOM_SCALES.put("SPIRITUAL_SECULAR", new String[][]{
                {"超凡入圣", "超越凡俗、追求神圣"}, {"清心寡欲", "心境清净、减少俗欲"},
                {"不即不离", "与两端保持等距"}, {"入乡随俗", "融入现实社会的习俗"},
                {"追名逐利", "一心追逐世俗名利"}});
        IDIOM_SCALES.put("RESTRAINT_FREEDOM", new String[][]{
                {"严刑峻法", "以严苛法令约束众人"}, {"循规蹈矩", "遵循既有规矩行事"},
                {"不偏不倚", "持守中间、毫无偏私"}, {"无拘无束", "不受束缚、自在行动"},
                {"放浪形骸", "放任自我、突破所有拘束"}});
        IDIOM_SCALES.put("TEACHING_INSPIRATION", new String[][]{
                {"薪火相传", "代代传授知识与信念"}, {"循循善诱", "循序渐进地引导学习"},
                {"兼容并包", "教学与灵感并重"}, {"妙手偶得", "灵感偶然化为巧思"},
                {"天马行空", "想象奔放、灵感无边"}});
        IDIOM_SCALES.put("QUALITY_QUANTITY", new String[][]{
                {"精益求精", "已经很好仍求更好"}, {"百里挑一", "从众多中精选少数"},
                {"恰如其分", "质量与数量各得其所"}, {"多多益善", "数量越多越好"},
                {"滥竽充数", "以次充好、只求凑数"}});
        IDIOM_SCALES.put("INDIVIDUAL_COLLECTIVE", new String[][]{
                {"唯我独尊", "以个人意志为最高"}, {"特立独行", "坚持个人独特操守"},
                {"一视同仁", "个人与集体同等看待"}, {"同舟共济", "众人同心共渡难关"},
                {"舍己为公", "牺牲小我成全集体"}});
        IDIOM_SCALES.put("MORAL_LAW", new String[][]{
                {"仁至义尽", "仁爱与道义发挥到极致"}, {"以德服人", "依靠德行使人信服"},
                {"恩威并施", "教化与惩戒并用"}, {"令行禁止", "法纪严明、令出必行"},
                {"铁面无私", "执法刚正、不徇私情"}});
        IDIOM_SCALES.put("MONISTIC_PLURALISTIC", new String[][]{
                {"万法归一", "万物归向同一根本"}, {"一以贯之", "以单一原则贯穿始终"},
                {"求同存异", "统一与多样彼此调和"}, {"百花齐放", "多种思潮竞相发展"},
                {"百家争鸣", "各种主张充分争鸣"}});
        IDIOM_SCALES.put("INNOVATION_TRADITION", new String[][]{
                {"革故鼎新", "破除旧制、建立新规"}, {"推陈出新", "在旧有基础上生长新意"},
                {"继往开来", "承接传统又开辟未来"}, {"述而不作", "只传承旧说、不另创作"},
                {"墨守成规", "拘泥旧规、拒绝变化"}});
        IDIOM_SCALES.put("AMITY_BELLIGERENCE", new String[][]{
                {"以德报怨", "以善意回报敌意"}, {"与人为善", "待人友善、乐于相助"},
                {"不卑不亢", "既不谄媚也不傲慢"}, {"好勇斗狠", "逞强争斗、易于冲突"},
                {"大动干戈", "大规模诉诸武力"}});
    }

    private final ValueAxisMapper axisMapper;
    private final ValueOptionMapper optionMapper;
    private final FactionValueMapper factionValueMapper;
    private final CultureValueMapper cultureValueMapper;
    private final CultureMapper cultureMapper;
    private final FaithValueMapper faithValueMapper;
    private final FaithMapper faithMapper;
    private final AlliancePurposeMapper alliancePurposeMapper;
    private final AllianceValueSelectionMapper allianceValueSelectionMapper;
    private final FactionValueScopeService factionValueScopeService;

    @Override
    public List<ValueAxis> listAll() {
        List<ValueAxis> axes = axisMapper.selectList(
                Wrappers.lambdaQuery(ValueAxis.class)
                        .orderByAsc(ValueAxis::getSortOrder)
                        .orderByAsc(ValueAxis::getId));
        axes.forEach(this::fillOptions);
        return axes;
    }

    @Override
    public List<ValueAxis> listForFaction(Long factionId) {
        Set<Long> allowedAxisIds = factionId == null
                ? axisMapper.selectList(Wrappers.lambdaQuery(ValueAxis.class).eq(ValueAxis::getEnabled, true)
                        .and(w -> w.isNull(ValueAxis::getCultureId).isNull(ValueAxis::getFaithId)
                                .isNull(ValueAxis::getPurposeId)))
                        .stream().map(ValueAxis::getId).collect(Collectors.toSet())
                : factionValueScopeService.allowedAxisIds(factionId);
        if (allowedAxisIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<ValueAxis> axes = axisMapper.selectList(
                Wrappers.lambdaQuery(ValueAxis.class)
                        .in(ValueAxis::getId, allowedAxisIds)
                        .eq(ValueAxis::getEnabled, true)
                        .orderByAsc(ValueAxis::getSortOrder)
                        .orderByAsc(ValueAxis::getId));
        axes.forEach(this::fillOptions);
        if (factionId != null) {
            Map<Long, Set<Long>> allowed = factionValueScopeService.allowedOptionIdsByAxis(factionId);
            for (ValueAxis axis : axes) {
                Set<Long> ids = allowed.get(axis.getId());
                if (ids != null) {
                    axis.setAllowedOptionIds(new ArrayList<>(ids));
                }
            }
        }
        return axes;
    }

    @Override
    public ValueAxis getById(Long id) {
        ValueAxis axis = axisMapper.selectById(id);
        if (axis != null) {
            fillOptions(axis);
        }
        return axis;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ValueAxis create(ValueAxis axis) {
        if (axis.getEra() == null) {
            axis.setEra(Era.TRIBE);
        }
        validateAxis(axis, null);
        axis.setId(null);
        axisMapper.insert(axis);

        List<ValueOption> options = axis.getOptions();
        if (options == null || options.isEmpty()) {
            options = defaultOptions(axis);
        }
        if (options.size() != OPTION_CODES.length) {
            throw new IllegalArgumentException("每条价值观轴必须恰好有五个尺度");
        }
        Set<String> codes = new HashSet<>();
        for (ValueOption option : options) {
            if (option.getCode() == null || !codes.add(option.getCode())) {
                throw new IllegalArgumentException("五个尺度的代号不能为空且不能重复");
            }
            option.setId(null);
            option.setAxisId(axis.getId());
            validateOption(option);
            optionMapper.insert(option);
        }
        if (!codes.containsAll(Arrays.asList(OPTION_CODES))) {
            throw new IllegalArgumentException("尺度代号必须为 " + String.join(" / ", OPTION_CODES));
        }
        return getById(axis.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ValueAxis update(Long id, ValueAxis axis) {
        ValueAxis existing = axisMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("价值观轴不存在，ID: " + id);
        }
        if (axis.getEra() == null) {
            axis.setEra(existing.getEra() == null ? Era.TRIBE : existing.getEra());
        }
        validateAxis(axis, id);

        boolean scopeChanged = !normalizeCategory(axis.getCategory()).equals(existing.getCategory())
                || !java.util.Objects.equals(
                        CATEGORY_CULTURE.equals(axis.getCategory()) ? axis.getCultureId() : null,
                        existing.getCultureId())
                || !java.util.Objects.equals(
                        CATEGORY_FAITH.equals(axis.getCategory()) ? axis.getFaithId() : null,
                        existing.getFaithId())
                || !java.util.Objects.equals(
                        CATEGORY_ALLIANCE_PURPOSE.equals(axis.getCategory()) ? axis.getPurposeId() : null,
                        existing.getPurposeId());
        if (scopeChanged) {
            LambdaQueryWrapper<FactionValue> used = Wrappers.lambdaQuery(FactionValue.class)
                    .eq(FactionValue::getAxisId, id);
            if (factionValueMapper.selectCount(used) > 0) {
                throw new IllegalArgumentException("该轴已被阵营选择，不能修改适用范围");
            }
            LambdaQueryWrapper<CultureValue> cultureUsed = Wrappers.lambdaQuery(CultureValue.class)
                    .eq(CultureValue::getAxisId, id);
            if (cultureValueMapper.selectCount(cultureUsed) > 0) {
                throw new IllegalArgumentException("该轴已被文化选择，不能修改适用范围");
            }
            LambdaQueryWrapper<FaithValue> faithUsed = Wrappers.lambdaQuery(FaithValue.class)
                    .eq(FaithValue::getAxisId, id);
            if (faithValueMapper.selectCount(faithUsed) > 0) {
                throw new IllegalArgumentException("该轴已被信仰选择，不能修改适用范围");
            }
            LambdaQueryWrapper<AllianceValueSelection> allianceUsed = Wrappers.lambdaQuery(AllianceValueSelection.class)
                    .eq(AllianceValueSelection::getAxisId, id);
            if (allianceValueSelectionMapper.selectCount(allianceUsed) > 0) {
                throw new IllegalArgumentException("该轴已被联盟选择，不能修改适用范围");
            }
        }

        axis.setId(id);
        axisMapper.updateById(axis);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (axisMapper.selectById(id) == null) {
            return;
        }
        factionValueMapper.deleteByAxisId(id);
        cultureValueMapper.deleteByAxisId(id);
        faithValueMapper.deleteByAxisId(id);
        allianceValueSelectionMapper.delete(Wrappers.lambdaQuery(AllianceValueSelection.class)
                .eq(AllianceValueSelection::getAxisId, id));
        optionMapper.deleteByAxisId(id);
        axisMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ValueOption updateOption(Long axisId, Long optionId, ValueOption option) {
        ValueAxis axis = axisMapper.selectById(axisId);
        if (axis == null) {
            throw new IllegalArgumentException("价值观轴不存在，ID: " + axisId);
        }
        ValueOption existing = optionMapper.selectById(optionId);
        if (existing == null || !axisId.equals(existing.getAxisId())) {
            throw new IllegalArgumentException("尺度不属于该价值观轴");
        }
        option.setId(optionId);
        option.setAxisId(axisId);
        option.setCode(existing.getCode());
        option.setSortOrder(existing.getSortOrder());
        validateOption(option);
        optionMapper.updateById(option);
        return optionMapper.selectById(optionId);
    }

    /** 查询时为每个轴回填五个尺度 */
    private void fillOptions(ValueAxis axis) {
        axis.setOptions(optionMapper.selectByAxisId(axis.getId()));
    }

    /** 轴基本信息校验 */
    private void validateAxis(ValueAxis axis, Long id) {
        if (!StringUtils.hasText(axis.getName())) {
            throw new IllegalArgumentException("价值观轴名称不能为空");
        }
        if (!StringUtils.hasText(axis.getCode())) {
            throw new IllegalArgumentException("价值观轴代号不能为空");
        }
        axis.setCode(axis.getCode().trim().toUpperCase(Locale.ROOT));
        LambdaQueryWrapper<ValueAxis> duplicate = Wrappers.lambdaQuery(ValueAxis.class)
                .eq(ValueAxis::getCode, axis.getCode());
        if (id != null) {
            duplicate.ne(ValueAxis::getId, id);
        }
        if (axisMapper.selectCount(duplicate) > 0) {
            throw new IllegalArgumentException("价值观轴代号已存在: " + axis.getCode());
        }
        if (!StringUtils.hasText(axis.getLeftName()) || !StringUtils.hasText(axis.getRightName())) {
            throw new IllegalArgumentException("价值观轴的两端倾向名称不能为空");
        }
        if (axis.getSortOrder() == null) {
            axis.setSortOrder(0);
        }
        if (axis.getEnabled() == null) {
            axis.setEnabled(true);
        }
        if (!Era.isValid(axis.getEra())) {
            throw new IllegalArgumentException("时代设置无效，请选择部落 / 城邦 / 帝国 / 工业 / 界域之一");
        }

        String category = normalizeCategory(axis.getCategory());
        axis.setCategory(category);
        if (CATEGORY_CULTURE.equals(category)) {
            if (axis.getCultureId() == null) {
                throw new IllegalArgumentException("文化特有的价值观轴必须指定所属文化");
            }
            Culture culture = cultureMapper.selectById(axis.getCultureId());
            if (culture == null) {
                throw new IllegalArgumentException("所属文化不存在: " + axis.getCultureId());
            }
            axis.setFaithId(null);
            axis.setPurposeId(null);
        } else if (CATEGORY_FAITH.equals(category)) {
            if (axis.getFaithId() == null) {
                throw new IllegalArgumentException("信仰特有的价值观轴必须指定所属信仰");
            }
            Faith faith = faithMapper.selectById(axis.getFaithId());
            if (faith == null) {
                throw new IllegalArgumentException("所属信仰不存在: " + axis.getFaithId());
            }
            axis.setCultureId(null);
            axis.setPurposeId(null);
        } else if (CATEGORY_ALLIANCE_PURPOSE.equals(category)) {
            if (axis.getPurposeId() == null) {
                throw new IllegalArgumentException("联盟目的特有的价值观轴必须指定所属联盟目的");
            }
            AlliancePurpose purpose = alliancePurposeMapper.selectById(axis.getPurposeId());
            if (purpose == null) {
                throw new IllegalArgumentException("所属联盟目的不存在: " + axis.getPurposeId());
            }
            axis.setCultureId(null);
            axis.setFaithId(null);
        } else {
            axis.setCultureId(null);
            axis.setFaithId(null);
            axis.setPurposeId(null);
        }
    }

    /** 尺度校验：五项增减必须在 -10~10 且合计为 0 */
    private void validateOption(ValueOption option) {
        if (!StringUtils.hasText(option.getName())) {
            throw new IllegalArgumentException("价值观尺度名称不能为空");
        }
        for (int i = 0; i < IDEOLOGY_LABELS.length; i++) {
            int value = option.effect(i);
            if (value < -10 || value > 10) {
                throw new IllegalArgumentException(
                        option.getName() + "的" + IDEOLOGY_LABELS[i] + "增减必须在 -10 到 10 之间");
            }
        }
        int sum = option.effectSum();
        if (sum != 0 && com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled()) {
            throw new IllegalArgumentException(
                    "「" + option.getName() + "」五项理念增减合计必须为 0（当前为 " + sum + "）");
        }
    }

    /** 未显式提供尺度时，生成五档零值尺度，名称与说明按轴的成语尺度推导 */
    private List<ValueOption> defaultOptions(ValueAxis axis) {
        String[][] scales = IDIOM_SCALES.getOrDefault(axis.getCode(), GENERIC_IDIOM_SCALES);
        List<ValueOption> result = new ArrayList<>();
        for (int i = 0; i < OPTION_CODES.length; i++) {
            ValueOption option = new ValueOption();
            option.setCode(OPTION_CODES[i]);
            option.setName(scales[i][0]);
            option.setDescription(idiomDescription(axis, scales[i], i));
            option.setDestruction(0);
            option.setFusion(0);
            option.setOrder(0);
            option.setReason(0);
            option.setNature(0);
            option.setSortOrder(i + 1);
            result.add(option);
        }
        return result;
    }

    /** 成语释义 + 档位强弱 + 两端倾向，不描述理念数值 */
    private String idiomDescription(ValueAxis axis, String[] scale, int index) {
        String idiom = scale[0];
        String gloss = scale[1];
        String left = StringUtils.hasText(axis.getLeftName()) ? axis.getLeftName() : "左端";
        String right = StringUtils.hasText(axis.getRightName()) ? axis.getRightName() : "右端";
        String axisName = StringUtils.hasText(axis.getName()) ? axis.getName() : "该轴";
        if (index == 2) {
            return "「" + idiom + "」" + gloss + "；在「" + axisName + "」上不偏向" + left
                    + "或" + right + "任一端。";
        }
        String side = index < 2 ? left : right;
        String degree = index == 0 || index == 4 ? "极端" : "温和";
        return "「" + idiom + "」" + gloss + "；在「" + axisName + "」上" + degree
                + "偏向" + side + "一端。";
    }

    private String normalizeCategory(String category) {
        if (!StringUtils.hasText(category)) {
            return CATEGORY_COMMON;
        }
        String value = category.trim().toUpperCase(Locale.ROOT);
        if (!CATEGORY_COMMON.equals(value) && !CATEGORY_CULTURE.equals(value)
                && !CATEGORY_FAITH.equals(value) && !CATEGORY_ALLIANCE_PURPOSE.equals(value)) {
            throw new IllegalArgumentException("价值观轴类别只能是 COMMON / CULTURE / FAITH / ALLIANCE_PURPOSE");
        }
        return value;
    }
}
