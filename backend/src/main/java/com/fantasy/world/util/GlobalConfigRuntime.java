package com.fantasy.world.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 全局配置运行时缓存。配置服务启动时与每次保存后刷新，
 * 其他服务通过静态方法读取，避免在实体与各服务间层层注入。
 * 缓存为空时返回代码内置默认值，保证数据库异常时系统仍可启动。
 */
public final class GlobalConfigRuntime {

    private static volatile Map<String, Object> values = new ConcurrentHashMap<>();

    private GlobalConfigRuntime() {}

    public static void refresh(Map<String, Object> loaded) {
        values = loaded == null ? new ConcurrentHashMap<>() : new ConcurrentHashMap<>(loaded);
    }

    public static Object get(String code) {
        return values.get(code);
    }

    public static boolean ideologyEnabled() {
        Object value = values.get("ideology.enabled");
        if (value instanceof Boolean) return (Boolean) value;
        return true;
    }

    public static int[] eraThresholds() {
        return intArray("era.thresholds", new int[]{0, 21, 41, 61, 81});
    }

    public static int[] ambitionThresholds() {
        return intArray("ambition.renown_thresholds", new int[]{100, 250, 450, 700, 1000});
    }

    public static int[] cohesionLevels() {
        return intArray("alliance.cohesion.levels", new int[]{40, 60, 75, 90});
    }

    public static int[] diplomacyLevels() {
        return intArray("diplomacy.evaluation.levels", new int[]{-60, -20, 20, 60});
    }

    public static int[] perkSlots() {
        return intArray("character.perk_slots_by_rank", new int[]{0, 1, 2, 3, 4});
    }

    public static Map<String, Integer> developmentWeights() {
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("organization", 1);
        result.put("tech", 1);
        result.put("alliance", 1);
        result.put("value", 0);
        Object value = values.get("social_development.weights");
        if (value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            for (String key : result.keySet()) {
                if (map.get(key) instanceof Number) result.put(key, ((Number) map.get(key)).intValue());
            }
        }
        return result;
    }

    public static int[] purposeDecay() {
        int step = 10;
        int min = 60;
        Object value = values.get("alliance.cohesion.purpose_decay");
        if (value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            if (map.get("step") instanceof Number) step = ((Number) map.get("step")).intValue();
            if (map.get("min") instanceof Number) min = ((Number) map.get("min")).intValue();
        }
        return new int[]{step, min};
    }

    public static Map<String, Integer> sectWeights() {
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("faith", 40);
        result.put("classic", 30);
        result.put("value", 30);
        result.put("organization", 10);
        result.put("heresy", 50);
        Object value = values.get("faith.sect.divergence_weights");
        if (value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            for (String key : result.keySet()) {
                if (map.get(key) instanceof Number) result.put(key, ((Number) map.get(key)).intValue());
            }
        }
        return result;
    }

    private static int[] intArray(String code, int[] fallback) {
        Object value = values.get(code);
        if (!(value instanceof List)) return fallback.clone();
        List<?> list = (List<?>) value;
        if (list.size() != fallback.length) return fallback.clone();
        int[] result = new int[fallback.length];
        for (int i = 0; i < result.length; i++) {
            if (!(list.get(i) instanceof Number)) return fallback.clone();
            result[i] = ((Number) list.get(i)).intValue();
        }
        return result;
    }
}
