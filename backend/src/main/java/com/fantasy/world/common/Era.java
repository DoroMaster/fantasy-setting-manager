package com.fantasy.world.common;

/**
 * 时代体系：部落 → 城邦 → 帝国 → 工业 → 界域。
 *
 * <p>社会发展度每 20 点晋升一个时代：部落 0~20 / 城邦 21~40 / 帝国 41~60 / 工业 61~80 / 界域 81 以上。
 * 门槛取区间下限（0 / 21 / 41 / 61 / 81），用于按社会发展度（五项有效理念合计）推导阵营当前时代；
 * 科技研发、价值观、政体与种族权利的时代限制均以此为准。
 */
public final class Era {

    public static final String TRIBE = "TRIBE";
    public static final String CITY_STATE = "CITY_STATE";
    public static final String EMPIRE = "EMPIRE";
    public static final String INDUSTRIAL = "INDUSTRIAL";
    public static final String REALM = "REALM";

    private static final String[] CODES = {TRIBE, CITY_STATE, EMPIRE, INDUSTRIAL, REALM};
    private static final String[] NAMES = {"部落", "城邦", "帝国", "工业", "界域"};
    private static final int[] THRESHOLDS = {0, 21, 41, 61, 81};
    private static final String[] RANGES = {"0~20", "21~40", "41~60", "61~80", "81以上"};
    private static final String[] DESCRIPTIONS = {
            "氏族聚居、以石木器与口传经验为根基的起点时代",
            "城郭林立、制度与分工初成，社会理念开始积累",
            "疆域合并、集权与常备力量成形，理念沉淀深厚",
            "机械与规模化生产普及，理性与秩序成为主轴",
            "跨越旧世界边界，理念运用臻于化境的终局时代"
    };

    private Era() {}

    public static boolean isValid(String code) {
        if (code == null) return false;
        for (String c : CODES) {
            if (c.equals(code)) return true;
        }
        return false;
    }

    public static int indexOf(String code) {
        for (int i = 0; i < CODES.length; i++) {
            if (CODES[i].equals(code)) return i;
        }
        return 0;
    }

    /** 时代门槛：社会发展度区间的下限 */
    public static int thresholdOf(String code) {
        int i = indexOf(code);
        int[] thresholds = com.fantasy.world.util.GlobalConfigRuntime.eraThresholds();
        return i < thresholds.length ? thresholds[i] : THRESHOLDS[i];
    }

    /** 社会发展度区间，如「21~40」 */
    public static String rangeOf(String code) {
        int i = indexOf(code);
        int[] thresholds = com.fantasy.world.util.GlobalConfigRuntime.eraThresholds();
        if (i >= thresholds.length) return RANGES[i];
        return i == thresholds.length - 1 ? thresholds[i] + "以上"
                : thresholds[i] + "~" + (thresholds[i + 1] - 1);
    }

    public static String nameOf(String code) {
        return NAMES[indexOf(code)];
    }

    public static String descriptionOf(String code) {
        return DESCRIPTIONS[indexOf(code)];
    }

    /** 由社会发展度推导时代代号：0~20 部落、21~40 城邦、41~60 帝国、61~80 工业、81 以上界域 */
    public static String eraOf(int socialDevelopment) {
        String result = TRIBE;
        int[] thresholds = com.fantasy.world.util.GlobalConfigRuntime.eraThresholds();
        for (int i = 0; i < CODES.length && i < thresholds.length; i++) {
            if (socialDevelopment >= thresholds[i]) result = CODES[i];
        }
        return result;
    }

    /** 供前端下发的目录项 */
    public static java.util.List<java.util.Map<String, Object>> options() {
        java.util.List<java.util.Map<String, Object>> list = new java.util.ArrayList<>();
        int[] thresholds = com.fantasy.world.util.GlobalConfigRuntime.eraThresholds();
        for (int i = 0; i < CODES.length; i++) {
            java.util.Map<String, Object> item = new java.util.LinkedHashMap<>();
            item.put("code", CODES[i]);
            item.put("name", NAMES[i]);
            item.put("description", DESCRIPTIONS[i]);
            item.put("range", rangeOf(CODES[i]));
            item.put("threshold", i < thresholds.length ? thresholds[i] : THRESHOLDS[i]);
            item.put("index", i);
            list.add(item);
        }
        return list;
    }
}
