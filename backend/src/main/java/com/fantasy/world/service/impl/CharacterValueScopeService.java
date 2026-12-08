package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.entity.CultureValue;
import com.fantasy.world.entity.FaithValue;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.entity.ValueOption;
import com.fantasy.world.mapper.CultureValueMapper;
import com.fantasy.world.mapper.FaithValueMapper;
import com.fantasy.world.mapper.ValueAxisMapper;
import com.fantasy.world.mapper.ValueOptionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 角色价值观的可用范围与档位约束。
 *
 * <p>可用轴 = 通用轴 + 角色所属文化的文化特有轴 + 角色所属信仰的信仰特有轴；
 * 角色没有信仰时不含信仰特有轴，文化特有轴以文化 ID 为准，通用轴按 category=COMMON 判定。</p>
 *
 * <p>档位约束：所属文化与所属信仰在某条轴上的选择，各自展开为「该档位前后各 2 档」
 * （截断到五档边界）的可选范围，两个范围取交集即为角色在该轴的可选档位。
 * 例如来源选「穷兵黩武」（极端 A）则可选极端 A / 一般 A / 中立；
 * 来源选中立档时 ±2 覆盖全部五档，等价于不约束。</p>
 */
@Component
@RequiredArgsConstructor
public class CharacterValueScopeService {

    private static final List<String> SCALE_CODES = Arrays.asList(
            "EXTREME_A", "MODERATE_A", "NEUTRAL", "MODERATE_B", "EXTREME_B");

    private final ValueAxisMapper valueAxisMapper;
    private final ValueOptionMapper valueOptionMapper;
    private final CultureValueMapper cultureValueMapper;
    private final FaithValueMapper faithValueMapper;

    /** 角色可用轴 ID：通用轴 + 所属文化特有轴 + 所属信仰特有轴 */
    public Set<Long> allowedAxisIds(Long cultureId, Long faithId) {
        LambdaQueryWrapper<ValueAxis> query = Wrappers.lambdaQuery(ValueAxis.class)
                .eq(ValueAxis::getEnabled, true)
                .and(w -> {
                    w.isNull(ValueAxis::getCultureId).isNull(ValueAxis::getFaithId)
                            .isNull(ValueAxis::getPurposeId);
                    if (cultureId != null) {
                        w.or().eq(ValueAxis::getCultureId, cultureId);
                    }
                    if (faithId != null) {
                        w.or().eq(ValueAxis::getFaithId, faithId);
                    }
                });
        return valueAxisMapper.selectList(query).stream()
                .map(ValueAxis::getId).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    /** 角色可用轴（含五档尺度与受限档位白名单），供前端弹窗展示 */
    public List<ValueAxis> listAvailableAxes(Long cultureId, Long faithId) {
        Set<Long> allowedAxisIds = allowedAxisIds(cultureId, faithId);
        if (allowedAxisIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<ValueAxis> axes = valueAxisMapper.selectList(
                Wrappers.lambdaQuery(ValueAxis.class)
                        .in(ValueAxis::getId, allowedAxisIds)
                        .eq(ValueAxis::getEnabled, true)
                        .orderByAsc(ValueAxis::getSortOrder)
                        .orderByAsc(ValueAxis::getId));
        Map<Long, Set<Long>> allowedOptions = allowedOptionIdsByAxis(cultureId, faithId);
        for (ValueAxis axis : axes) {
            axis.setOptions(valueOptionMapper.selectByAxisId(axis.getId()));
            Set<Long> ids = allowedOptions.get(axis.getId());
            if (ids != null) {
                axis.setAllowedOptionIds(new ArrayList<>(ids));
            }
        }
        return axes;
    }

    /** 每条轴允许的档位 ID：文化 / 信仰所选档位 ±2 范围的交集；无约束的轴不出现在结果中，表示五档全开 */
    public Map<Long, Set<Long>> allowedOptionIdsByAxis(Long cultureId, Long faithId) {
        Map<Long, Set<Long>> chosenByAxis = new HashMap<>();
        if (cultureId != null) {
            for (CultureValue link : cultureValueMapper.selectList(
                    Wrappers.lambdaQuery(CultureValue.class).eq(CultureValue::getCultureId, cultureId))) {
                if (link.getAxisId() != null && link.getOptionId() != null) {
                    chosenByAxis.computeIfAbsent(link.getAxisId(), k -> new HashSet<>()).add(link.getOptionId());
                }
            }
        }
        if (faithId != null) {
            for (FaithValue link : faithValueMapper.selectList(
                    Wrappers.lambdaQuery(FaithValue.class).eq(FaithValue::getFaithId, faithId))) {
                if (link.getAxisId() != null && link.getOptionId() != null) {
                    chosenByAxis.computeIfAbsent(link.getAxisId(), k -> new HashSet<>()).add(link.getOptionId());
                }
            }
        }
        if (chosenByAxis.isEmpty()) {
            return new HashMap<>();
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
                // 角色可选范围：来源档位前后各 2 档（截断到五档边界）。
                // 中立档 ±2 即覆盖全部五档，等价于不约束。
                Set<Integer> range = new HashSet<>();
                for (int i = Math.max(0, index - 2); i <= Math.min(SCALE_CODES.size() - 1, index + 2); i++) {
                    range.add(i);
                }
                allowedIndexes.merge(entry.getKey(), range, (left, right) -> {
                    left.retainAll(right);
                    return left;
                });
            }
        }
        Map<Long, Set<Long>> result = new HashMap<>();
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

    /** 该档位在当前文化 / 信仰约束下是否可选；无白名单时五档全开 */
    public boolean isAllowed(Map<Long, Set<Long>> allowed, Long axisId, Long optionId) {
        Set<Long> ids = allowed.get(axisId);
        return ids == null || ids.contains(optionId);
    }
}
