package com.fantasy.world.common;

import java.util.Set;

/** 通用部件库：背景与通用配件。 */
public final class PortraitUniversalLibrary {

    public static final String BACKGROUND = "BACKGROUND";
    public static final String ACCESSORY = "ACCESSORY";

    public static final Set<String> VALID = Set.of(BACKGROUND, ACCESSORY);

    private PortraitUniversalLibrary() {}

    public static boolean isValid(String value) {
        return value != null && VALID.contains(value);
    }

    public static String label(String value) {
        if (BACKGROUND.equals(value)) return "背景";
        if (ACCESSORY.equals(value)) return "通用配件";
        return value;
    }

    /** 新部件的缺省 Z 层：背景 0，配件 20 */
    public static int defaultZIndex(String value) {
        return ACCESSORY.equals(value) ? 20 : 0;
    }
}
