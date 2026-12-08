package com.fantasy.world.common;

import java.util.Set;

/** 形象部件类型：头部与身体服饰。 */
public final class PortraitPartType {

    public static final String HEAD = "HEAD";
    public static final String BODY = "BODY";

    public static final Set<String> VALID = Set.of(HEAD, BODY);

    private PortraitPartType() {}

    public static boolean isValid(String value) {
        return value != null && VALID.contains(value);
    }

    public static String label(String value) {
        if (HEAD.equals(value)) return "头部";
        if (BODY.equals(value)) return "身体服饰";
        return value;
    }
}
