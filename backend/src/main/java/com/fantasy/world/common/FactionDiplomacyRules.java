package com.fantasy.world.common;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 阵营外交规则常量：评价区间、五级评价与默认姿态 / 态度。
 *
 * <p>外交评价由当前阵营采用的外交姿态页中「对对方外交态度行 × 已触发外交影响列」的
 * 数值累加得到，最终截断到 -100~100 并映射五级。</p>
 */
public final class FactionDiplomacyRules {

    public static final String DEFAULT_STANCE_CODE = "PEACEFUL";
    public static final String DEFAULT_ATTITUDE_CODE = "INDIFFERENT";

    public static final int EVALUATION_MIN = -100;
    public static final int EVALUATION_MAX = 100;

    public static final String LEVEL_HOSTILE = "HOSTILE";
    public static final String LEVEL_POOR = "POOR";
    public static final String LEVEL_NEUTRAL = "NEUTRAL";
    public static final String LEVEL_GOOD = "GOOD";
    public static final String LEVEL_FRIENDLY = "FRIENDLY";

    private static final Map<String, String> LEVEL_LABELS = new LinkedHashMap<>();

    static {
        LEVEL_LABELS.put(LEVEL_HOSTILE, "敌对");
        LEVEL_LABELS.put(LEVEL_POOR, "恶劣");
        LEVEL_LABELS.put(LEVEL_NEUTRAL, "中立");
        LEVEL_LABELS.put(LEVEL_GOOD, "良好");
        LEVEL_LABELS.put(LEVEL_FRIENDLY, "友善");
    }

    private FactionDiplomacyRules() {
    }

    /** 截断评价到 -100~100 */
    public static int clamp(int value) {
        return Math.max(EVALUATION_MIN, Math.min(EVALUATION_MAX, value));
    }

    /** -100~-60 敌对，-59~-20 恶劣，-19~19 中立，20~59 良好，60~100 友善 */
    public static String levelOf(int value) {
        int v = clamp(value);
        int[] levels = com.fantasy.world.util.GlobalConfigRuntime.diplomacyLevels();
        if (v <= levels[0]) return LEVEL_HOSTILE;
        if (v <= levels[1]) return LEVEL_POOR;
        if (v < levels[2]) return LEVEL_NEUTRAL;
        if (v < levels[3]) return LEVEL_GOOD;
        return LEVEL_FRIENDLY;
    }

    public static String levelLabel(String code) {
        return LEVEL_LABELS.getOrDefault(code == null ? "" : code, "中立");
    }

    /** 单元格 / 倍率均为整数百分比，按四舍五入计算默认值 */
    public static int defaultValue(int baseValue, int weightPercent, int factorPercent) {
        return clamp((int) Math.round(baseValue * weightPercent / 100.0 * factorPercent / 100.0));
    }
}
