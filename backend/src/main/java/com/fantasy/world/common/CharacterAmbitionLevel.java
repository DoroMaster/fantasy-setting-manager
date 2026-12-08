package com.fantasy.world.common;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 角色野心等级：由累计声望经验决定。
 * 0 级尚无声望；达到 100 / 250 / 450 / 700 / 1000 声望分别获得 1~5 级。
 */
public final class CharacterAmbitionLevel {

    public static final int MAX = 5;
    public static final int[] RENOWN_THRESHOLDS = {100, 250, 450, 700, 1000};
    private static final String[] NAMES = {"尚无声望", "默默无闻", "初露锋芒", "声名渐起", "名扬四海", "无远弗届"};

    private CharacterAmbitionLevel() {}

    public static int normalize(int level) {
        return Math.max(0, Math.min(MAX, level));
    }

    /** 按累计声望经验返回野心等级；不足 100 为 0 级。 */
    public static int levelOf(int renown) {
        int value = Math.max(0, renown);
        int[] thresholds = com.fantasy.world.util.GlobalConfigRuntime.ambitionThresholds();
        for (int i = thresholds.length - 1; i >= 0; i--) {
            if (value >= thresholds[i]) return i + 1;
        }
        return 0;
    }

    /** 当前等级下一级所需声望；已满级返回 null。 */
    public static Integer nextThreshold(int level) {
        int normalized = normalize(level);
        int[] thresholds = com.fantasy.world.util.GlobalConfigRuntime.ambitionThresholds();
        return normalized >= thresholds.length ? null : thresholds[normalized];
    }

    public static String nameOf(int level) {
        return NAMES[normalize(level)];
    }

    public static List<Map<String, Object>> options() {
        List<Map<String, Object>> list = new ArrayList<>();
        int[] thresholds = com.fantasy.world.util.GlobalConfigRuntime.ambitionThresholds();
        for (int i = 0; i < NAMES.length; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("level", i);
            item.put("name", NAMES[i]);
            item.put("renown", i == 0 ? 0 : (i - 1 < thresholds.length ? thresholds[i - 1] : RENOWN_THRESHOLDS[i - 1]));
            list.add(item);
        }
        return list;
    }
}
