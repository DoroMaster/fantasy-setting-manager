package com.fantasy.world.common;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** 角色性别枚举。空值/历史自由文本统一归一为 UNDEFINED。 */
public final class CharacterGender {

    public static final String MALE = "MALE";
    public static final String FEMALE = "FEMALE";
    public static final String UNDEFINED = "UNDEFINED";

    public static final Set<String> VALID = Set.of(MALE, FEMALE, UNDEFINED);

    private static final Map<String, String> LEGACY = new LinkedHashMap<>();
    static {
        LEGACY.put("男", MALE);
        LEGACY.put("male", MALE);
        LEGACY.put("m", MALE);
        LEGACY.put("女", FEMALE);
        LEGACY.put("female", FEMALE);
        LEGACY.put("f", FEMALE);
    }

    private CharacterGender() {}

    /** 空值回退 UNDEFINED；历史写法映射；未知值抛异常由全局处理器返回 400。 */
    public static String normalize(String value) {
        if (value == null || value.isBlank()) return UNDEFINED;
        String code = value.trim();
        if (VALID.contains(code)) return code;
        String mapped = LEGACY.get(code.toLowerCase());
        if (mapped != null) return mapped;
        throw new IllegalArgumentException("无效的角色性别：" + value);
    }

    public static String label(String code) {
        if (MALE.equals(code)) return "男性";
        if (FEMALE.equals(code)) return "女性";
        return "未定";
    }

    public static java.util.List<Map<String, Object>> options() {
        java.util.List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (String code : new String[]{MALE, FEMALE, UNDEFINED}) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("value", code);
            item.put("label", label(code));
            result.add(item);
        }
        return result;
    }
}
