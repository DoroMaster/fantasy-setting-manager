package com.fantasy.world.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.entity.Calendar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 历法别称计算（与前端 utils/calendars.js 同构）。
 *
 * <p>别称只影响展示，不改变历法年份与绝对年份的换算关系。</p>
 */
public final class CalendarAliases {

    /** 年份别称模式（与前端 YEAR_ALIAS_MODES 同构） */
    public static final Set<String> VALID_MODES = Set.of(
            "NONE", "SEXAGENARY", "EARTHLY_BRANCH", "CUSTOM");

    private static final String[] HEAVENLY_STEMS = {
            "甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸"
    };
    private static final String[] EARTHLY_BRANCHES = {
            "子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥"
    };

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private CalendarAliases() {
    }

    /** 六十甲子：天干 10 × 地支 12 的最小公倍数 60 轮转 */
    public static List<String> sexagenary() {
        List<String> result = new ArrayList<>(60);
        for (int i = 0; i < 60; i++) {
            result.add(HEAVENLY_STEMS[i % 10] + EARTHLY_BRANCHES[i % 12]);
        }
        return result;
    }

    /** 十二地支 */
    public static List<String> earthlyBranches() {
        List<String> result = new ArrayList<>(12);
        Collections.addAll(result, EARTHLY_BRANCHES);
        return result;
    }

    /** 按模式生成预设循环；NONE / CUSTOM 返回空列表 */
    public static List<String> preset(String mode) {
        if ("SEXAGENARY".equals(mode)) return sexagenary();
        if ("EARTHLY_BRANCH".equals(mode)) return earthlyBranches();
        return Collections.emptyList();
    }

    /** 安全解析 JSON 数组，非法内容返回空列表 */
    public static List<String> parse(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            List<String> values = MAPPER.readValue(json, new TypeReference<List<String>>() { });
            return values == null ? Collections.emptyList() : values;
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    /** 序列化为 JSON 数组字符串 */
    public static String toJson(List<String> aliases) {
        try {
            return MAPPER.writeValueAsString(aliases == null ? Collections.emptyList() : aliases);
        } catch (Exception ignored) {
            return "[]";
        }
    }

    /** 月份别称：超出数组长度或非正整数回退为「第 N 月」 */
    public static String monthAlias(Calendar calendar, int month) {
        if (month < 1) return "";
        List<String> aliases = parse(calendar == null ? null : calendar.getMonthAliases());
        if (month <= aliases.size()) {
            String value = aliases.get(month - 1);
            if (value != null && !value.isBlank()) return value;
        }
        return "第 " + month + " 月";
    }

    /** 年份别称：按循环数组取模，负数年份同样循环 */
    public static String yearAlias(Calendar calendar, int year) {
        if (calendar == null) return "";
        String mode = calendar.getYearAliasMode();
        if (mode == null || mode.isBlank()) mode = "NONE";
        List<String> aliases;
        if ("SEXAGENARY".equals(mode) || "EARTHLY_BRANCH".equals(mode)) {
            aliases = preset(mode);
        } else if ("CUSTOM".equals(mode)) {
            aliases = parse(calendar.getYearAliases());
        } else {
            return "";
        }
        if (aliases.isEmpty()) return "";
        int size = aliases.size();
        int index = ((year - 1) % size + size) % size;
        return aliases.get(index);
    }
}
