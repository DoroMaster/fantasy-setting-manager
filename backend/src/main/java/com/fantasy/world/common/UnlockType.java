package com.fantasy.world.common;

/**
 * 训练操典 / 制造图纸的解锁需求节点类型。
 *
 * <p>解锁需求指向单个节点：科技节点、三类政体节点之一或一项文化。
 * 类型与节点 ID 同时为空表示无限制。</p>
 */
public final class UnlockType {

    /** 科技节点：阵营研发该科技后解锁 */
    public static final String TECH = "TECH";
    /** 组织形态节点：阵营采用该形态后解锁 */
    public static final String ORGANIZATION_FORM = "ORGANIZATION_FORM";
    /** 权力制度节点：阵营采用该制度后解锁 */
    public static final String POWER_SYSTEM = "POWER_SYSTEM";
    /** 议政制度节点：阵营采用该制度后解锁 */
    public static final String COUNCIL_SYSTEM = "COUNCIL_SYSTEM";
    /** 文化节点：阵营拥有该文化且态度为官方文化或认可时解锁 */
    public static final String CULTURE = "CULTURE";

    private UnlockType() {
    }

    public static boolean isValid(String type) {
        return TECH.equals(type)
                || ORGANIZATION_FORM.equals(type)
                || POWER_SYSTEM.equals(type)
                || COUNCIL_SYSTEM.equals(type)
                || CULTURE.equals(type);
    }

    public static boolean isPolity(String type) {
        return ORGANIZATION_FORM.equals(type)
                || POWER_SYSTEM.equals(type)
                || COUNCIL_SYSTEM.equals(type);
    }

    public static String labelOf(String type) {
        if (TECH.equals(type)) return "科技";
        if (ORGANIZATION_FORM.equals(type)) return "组织形态";
        if (POWER_SYSTEM.equals(type)) return "权力制度";
        if (COUNCIL_SYSTEM.equals(type)) return "议政制度";
        if (CULTURE.equals(type)) return "文化";
        return type;
    }
}
