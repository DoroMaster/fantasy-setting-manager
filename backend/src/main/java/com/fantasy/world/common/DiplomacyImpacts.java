package com.fantasy.world.common;

/** 固定外交影响（触发条件）代号，与迁移脚本中的种子一一对应。 */
public final class DiplomacyImpacts {

    public static final String SAME_TOP_IDEOLOGY = "SAME_TOP_IDEOLOGY";
    public static final String RELATIVE_TOP_IDEOLOGY = "RELATIVE_TOP_IDEOLOGY";
    public static final String SAME_MAIN_CULTURE = "SAME_MAIN_CULTURE";
    public static final String SAME_OFFICIAL_CULTURE = "SAME_OFFICIAL_CULTURE";
    public static final String SAME_MAIN_FAITH = "SAME_MAIN_FAITH";
    public static final String SAME_STATE_FAITH = "SAME_STATE_FAITH";
    public static final String STATE_FAITH_HERESY = "STATE_FAITH_HERESY";
    public static final String FAITH_SUPPRESSED = "FAITH_SUPPRESSED";
    public static final String TARGET_SOCIAL_DEVELOPMENT_HIGHER = "TARGET_SOCIAL_DEVELOPMENT_HIGHER";
    public static final String TARGET_SOCIAL_DEVELOPMENT_LOWER = "TARGET_SOCIAL_DEVELOPMENT_LOWER";

    private DiplomacyImpacts() {
    }
}
