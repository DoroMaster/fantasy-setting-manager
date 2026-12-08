package com.fantasy.world.common;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 派系组织的四大分类：派系目标 / 组织方式 / 礼仪戒律 / 生活方式。
 * 新增与编辑条目均直接使用这四类；历史八个子分类只做读入兼容，迁移脚本会将其收敛为四类。
 */
public final class DoctrineTypes {

    public static final String GOAL = "GOAL";
    public static final String ORGANIZATION = "ORGANIZATION";
    public static final String RITUAL = "RITUAL";
    public static final String LIFESTYLE = "LIFESTYLE";

    /** 可用于新建 / 修改的分类，顺序即前端展示顺序 */
    public static final List<String> CATEGORIES = Collections.unmodifiableList(Arrays.asList(
            GOAL, ORGANIZATION, RITUAL, LIFESTYLE));

    /** 历史子分类 → 四类；仅用于兼容未执行迁移的旧数据 */
    private static final Map<String, String> LEGACY_CATEGORIES = new HashMap<>();

    static {
        LEGACY_CATEGORIES.put("WARFARE", GOAL);
        LEGACY_CATEGORIES.put("MAGIC", GOAL);
        LEGACY_CATEGORIES.put("CLERGY", ORGANIZATION);
        LEGACY_CATEGORIES.put("ORGANIZATION", ORGANIZATION);
        LEGACY_CATEGORIES.put("SACRIFICE", RITUAL);
        LEGACY_CATEGORIES.put("ASCETICISM", RITUAL);
        LEGACY_CATEGORIES.put("AFTERLIFE", RITUAL);
        LEGACY_CATEGORIES.put("MARRIAGE", LIFESTYLE);
    }

    private DoctrineTypes() {
    }

    /** 归一化分类：四类原样返回，历史子分类映射到四类，未知值返回 null */
    public static String normalize(String category) {
        if (category == null) return null;
        String value = category.trim().toUpperCase(Locale.ROOT);
        if (CATEGORIES.contains(value)) return value;
        return LEGACY_CATEGORIES.get(value);
    }

    /** 大类排序键，组内顺序由 sort_order 决定 */
    public static int sortKey(String category) {
        String normalized = normalize(category);
        if (normalized == null) normalized = ORGANIZATION;
        switch (normalized) {
            case GOAL: return 0;
            case ORGANIZATION: return 100;
            case RITUAL: return 200;
            default: return 300;
        }
    }
}
