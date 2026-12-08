package com.fantasy.world.common;

/**
 * 政体节点类型常量
 */
public final class PolityType {

    public static final String ORGANIZATION_FORM = "ORGANIZATION_FORM";
    public static final String POWER_SYSTEM = "POWER_SYSTEM";
    public static final String COUNCIL_SYSTEM = "COUNCIL_SYSTEM";

    private PolityType() {
    }

    public static boolean isValid(String type) {
        return ORGANIZATION_FORM.equals(type)
                || POWER_SYSTEM.equals(type)
                || COUNCIL_SYSTEM.equals(type);
    }
}
