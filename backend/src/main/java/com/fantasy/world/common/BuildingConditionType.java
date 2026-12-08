package com.fantasy.world.common;

/**
 * 建筑解锁条件类型。
 *
 * <p>一座建筑可配置多条条件，必须全部满足才对某阵营解锁；没有任何条件视为无条件解锁。
 * ERA 使用 eraCode，其余类型使用 nodeId 指向对应模块节点。</p>
 */
public final class BuildingConditionType {

    /** 阵营时代达到指定时代 */
    public static final String ERA = "ERA";
    /** 已研发科技节点 */
    public static final String TECH = "TECH";
    /** 已采用组织形态节点 */
    public static final String ORGANIZATION_FORM = "ORGANIZATION_FORM";
    /** 已采用权力制度节点 */
    public static final String POWER_SYSTEM = "POWER_SYSTEM";
    /** 已采用议政制度节点 */
    public static final String COUNCIL_SYSTEM = "COUNCIL_SYSTEM";
    /** 官方或认可的文化 */
    public static final String CULTURE = "CULTURE";
    /** 国教或认可的信仰 */
    public static final String FAITH = "FAITH";

    private BuildingConditionType() {
    }

    public static boolean isValid(String type) {
        return ERA.equals(type)
                || TECH.equals(type)
                || ORGANIZATION_FORM.equals(type)
                || POWER_SYSTEM.equals(type)
                || COUNCIL_SYSTEM.equals(type)
                || CULTURE.equals(type)
                || FAITH.equals(type);
    }

    /** ERA 用时代代号，其余条件用节点 ID */
    public static boolean usesEra(String type) {
        return ERA.equals(type);
    }

    public static boolean isPolity(String type) {
        return ORGANIZATION_FORM.equals(type)
                || POWER_SYSTEM.equals(type)
                || COUNCIL_SYSTEM.equals(type);
    }

    public static String labelOf(String type) {
        if (ERA.equals(type)) return "阵营时代";
        if (TECH.equals(type)) return "科技";
        if (ORGANIZATION_FORM.equals(type)) return "组织形态";
        if (POWER_SYSTEM.equals(type)) return "权力制度";
        if (COUNCIL_SYSTEM.equals(type)) return "议政制度";
        if (CULTURE.equals(type)) return "文化";
        if (FAITH.equals(type)) return "信仰";
        return type;
    }
}
