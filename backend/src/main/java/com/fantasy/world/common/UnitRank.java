package com.fantasy.world.common;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 单位位阶：核心 → 精英 → 冠军 → 传奇 → 神话。
 *
 * <p>位阶用于区分单位在阵营中的定位与象征高度，不影响单位类型、时代与加入需求。
 * 全局单位模板与阵营单位各自保存位阶；从单位列表导入阵营时继承模板位阶，
 * 操典派生、图纸制造与手动新建默认「核心」，之后可在编辑台手动调整。
 */
public final class UnitRank {

    public static final String CORE = "CORE";
    public static final String ELITE = "ELITE";
    public static final String CHAMPION = "CHAMPION";
    public static final String LEGENDARY = "LEGENDARY";
    public static final String MYTHIC = "MYTHIC";

    private static final String[] CODES = {CORE, ELITE, CHAMPION, LEGENDARY, MYTHIC};
    private static final String[] NAMES = {"核心", "精英", "冠军", "传奇", "神话"};
    private static final String[] DESCRIPTIONS = {
            "阵营最基础、数量最多的常规单位，构成军队与社会的主体",
            "经过选拔与专门训练、承担关键任务的精锐单位",
            "在战绩或技艺上脱颖而出、能够主导局部战局的强者单位",
            "事迹广为流传、足以改变阵营命运的传奇单位",
            "接近传说本身、拥有超凡地位与象征意义的神话单位"
    };
    private static final String[] COLORS = {"#94a3b8", "#22c55e", "#3b82f6", "#a855f7", "#f59e0b"};

    private UnitRank() {}

    public static boolean isValid(String code) {
        if (code == null) return false;
        for (String c : CODES) {
            if (c.equals(code)) return true;
        }
        return false;
    }

    /** 空值归一为核心；非法值直接拒绝，避免静默写成默认位阶。 */
    public static String normalize(String code) {
        if (code == null || code.trim().isEmpty()) return CORE;
        String value = code.trim();
        if (!isValid(value)) throw new IllegalArgumentException("无效的单位位阶：" + code);
        return value;
    }

    public static String nameOf(String code) {
        int index = indexOf(code);
        return NAMES[index];
    }

    public static String descriptionOf(String code) {
        int index = indexOf(code);
        return DESCRIPTIONS[index];
    }

    public static String colorOf(String code) {
        int index = indexOf(code);
        return COLORS[index];
    }

    public static int indexOf(String code) {
        for (int i = 0; i < CODES.length; i++) {
            if (CODES[i].equals(code)) return i;
        }
        return 0;
    }

    /** 供前端下拉直接使用的目录项 */
    public static List<Map<String, Object>> options() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < CODES.length; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", CODES[i]);
            item.put("name", NAMES[i]);
            item.put("description", DESCRIPTIONS[i]);
            item.put("color", COLORS[i]);
            item.put("index", i);
            list.add(item);
        }
        return list;
    }
}
