package com.fantasy.world.common;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** 部件适用性别：与种族性别限制（gender_limit）配合过滤。 */
public final class PortraitGender {

    public static final String ANY = "ANY";
    public static final String MALE = "MALE";
    public static final String FEMALE = "FEMALE";
    public static final String HERMAPHRODITE = "HERMAPHRODITE";

    public static final Set<String> VALID = Set.of(ANY, MALE, FEMALE, HERMAPHRODITE);

    private PortraitGender() {}

    public static String normalize(String value) {
        if (value == null || value.isBlank()) return ANY;
        String code = value.trim();
        if (!VALID.contains(code)) throw new IllegalArgumentException("无效的部件性别：" + value);
        return code;
    }

    public static String label(String code) {
        if (MALE.equals(code)) return "男性";
        if (FEMALE.equals(code)) return "女性";
        if (HERMAPHRODITE.equals(code)) return "双性别";
        return "通用";
    }

    public static java.util.List<Map<String, Object>> options() {
        java.util.List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (String code : new String[]{ANY, MALE, FEMALE, HERMAPHRODITE}) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("value", code);
            item.put("label", label(code));
            result.add(item);
        }
        return result;
    }

    /**
     * 种族性别限制为硬约束，角色性别为软筛选。
     * 角色性别未定时展示该种族允许的全部部件。
     */
    public static boolean allowed(String partGender, String genderLimit, String characterGender) {
        String pg = normalize(partGender);
        String limit = genderLimit == null || genderLimit.isBlank() ? "BOTH" : genderLimit.trim();
        if ("BOTH".equals(limit)) {
            if (CharacterGender.MALE.equals(characterGender)) {
                return ANY.equals(pg) || MALE.equals(pg) || HERMAPHRODITE.equals(pg);
            }
            if (CharacterGender.FEMALE.equals(characterGender)) {
                return ANY.equals(pg) || FEMALE.equals(pg) || HERMAPHRODITE.equals(pg);
            }
            return true;
        }
        if ("MALE_ONLY".equals(limit)) return ANY.equals(pg) || MALE.equals(pg);
        if ("FEMALE_ONLY".equals(limit)) return ANY.equals(pg) || FEMALE.equals(pg);
        if ("NONE".equals(limit)) return ANY.equals(pg) || HERMAPHRODITE.equals(pg);
        return true; // HERMAPHRODITE 及未知值：全部可用
    }
}
