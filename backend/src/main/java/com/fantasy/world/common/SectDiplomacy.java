package com.fantasy.world.common;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 派系外交态度及分歧度计算权重 */
public final class SectDiplomacy {

    public static final String ALLIANCE = "ALLIANCE";
    public static final String FRIENDLY = "FRIENDLY";
    public static final String TOLERATED = "TOLERATED";
    public static final String INDIFFERENT = "INDIFFERENT";
    public static final String HOSTILE = "HOSTILE";
    public static final String HERETICAL = "HERETICAL";

    /** 可用于外交关系的取值，顺序即前端展示顺序 */
    public static final List<String> ATTITUDES = Collections.unmodifiableList(Arrays.asList(
            ALLIANCE, FRIENDLY, TOLERATED, INDIFFERENT, HOSTILE, HERETICAL));

    private static final Map<String, String> LABELS = new LinkedHashMap<>();

    static {
        LABELS.put(ALLIANCE, "结盟");
        LABELS.put(FRIENDLY, "友好");
        LABELS.put(TOLERATED, "容忍");
        LABELS.put(INDIFFERENT, "冷漠");
        LABELS.put(HOSTILE, "敌对");
        LABELS.put(HERETICAL, "异端");
    }

    /** 分歧度权重：从属信仰 / 认可经典 / 价值观；异典与组织另计 */
    public static final int WEIGHT_FAITH = 40;
    public static final int WEIGHT_CLASSIC = 30;
    /** 价值观：共同轴上归一化档位距离的平方，越接近两极对立分歧越大 */
    public static final int WEIGHT_VALUE = 30;

    /** 派系组织选项不同的低权重分歧，按 Jaccard 距离最高 10 */
    public static final int WEIGHT_DOCTRINE = 10;

    /** 同信仰内独占的非本信仰经典（异典）：首部 50，之后每部 +10，最高 70 */
    public static final int EXTERNAL_FIRST = 50;
    public static final int EXTERNAL_STEP = 10;
    public static final int EXTERNAL_MAX = 70;

    /** 同信仰内视作异端的最低分歧度；正统派系可越过分歧门槛直接认定 */
    public static final int HERESY_THRESHOLD = 50;

    /**
     * 正统派系外交态度带来的全局百分比修正：只有正统派系自身发出的态度
     * 才会影响该派系与同信仰其他所有派系的分歧度；普通派系之间仅作本地外交态度。
     * 六种态度按亲疏排列：结盟 &lt; 友好 &lt; 容忍 &lt; 冷漠 &lt; 敌对 &lt; 异端。
     */
    public static final int ORTHODOX_ALLIANCE_PERCENT = -40;
    public static final int ORTHODOX_FRIENDLY_PERCENT = -30;
    public static final int ORTHODOX_TOLERATED_PERCENT = -25;
    public static final int ORTHODOX_INDIFFERENT_PERCENT = 0;
    public static final int ORTHODOX_HOSTILE_PERCENT = 15;
    public static final int ORTHODOX_HERETICAL_PERCENT = 25;
    public static final int ORTHODOX_MODIFIER_MIN = -50;
    public static final int ORTHODOX_MODIFIER_MAX = 50;

    /** 某外交态度对应的正统修正百分比；未知态度按冷漠（0）处理 */
    public static int orthodoxPercent(String attitude) {
        if (ALLIANCE.equals(attitude)) return ORTHODOX_ALLIANCE_PERCENT;
        if (FRIENDLY.equals(attitude)) return ORTHODOX_FRIENDLY_PERCENT;
        if (TOLERATED.equals(attitude)) return ORTHODOX_TOLERATED_PERCENT;
        if (HOSTILE.equals(attitude)) return ORTHODOX_HOSTILE_PERCENT;
        if (HERETICAL.equals(attitude)) return ORTHODOX_HERETICAL_PERCENT;
        return ORTHODOX_INDIFFERENT_PERCENT;
    }

    private SectDiplomacy() {
    }

    /** 按全局配置读取四项分歧权重与异端线，配置未加载时回退内置默认值。 */
    public static java.util.Map<String, Integer> weights() {
        return com.fantasy.world.util.GlobalConfigRuntime.sectWeights();
    }

    public static int heresyThreshold() {
        Integer value = weights().get("heresy");
        return value == null ? HERESY_THRESHOLD : value;
    }

    public static boolean isValid(String attitude) {
        return attitude != null && LABELS.containsKey(attitude.trim().toUpperCase(Locale.ROOT));
    }

    public static String normalize(String attitude) {
        if (attitude == null) return INDIFFERENT;
        return LABELS.containsKey(attitude.trim().toUpperCase(Locale.ROOT))
                ? attitude.trim().toUpperCase(Locale.ROOT) : INDIFFERENT;
    }

    public static String label(String attitude) {
        return LABELS.getOrDefault(attitude == null ? "" : attitude, "冷漠");
    }
}
