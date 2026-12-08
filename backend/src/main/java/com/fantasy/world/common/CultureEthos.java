package com.fantasy.world.common;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文化精神特质：每种文化至多选择一项。
 *
 * <p>共十五种：五项对应单一社会理念，十项为两两组合——
 * 五项循环相邻组合（毁灭-融合、融合-秩序、秩序-理性、理性-自然、自然-毁灭），
 * 五项跨位组合（毁灭-秩序、融合-理性、秩序-自然、理性-毁灭、自然-融合）。
 * 编码落库在 t_culture.ethos，前端选项一律通过 options() 获取，避免各处硬编码。</p>
 */
public final class CultureEthos {

    public static final String WARLIKE = "WARLIKE";
    public static final String INCLUSIVE = "INCLUSIVE";
    public static final String ORDERLY = "ORDERLY";
    public static final String INQUISITIVE = "INQUISITIVE";
    public static final String NATURAL = "NATURAL";
    public static final String FANATIC = "FANATIC";
    public static final String RITUAL = "RITUAL";
    public static final String ENLIGHTENED = "ENLIGHTENED";
    public static final String HARMONIOUS = "HARMONIOUS";
    public static final String WILD = "WILD";
    public static final String IRONLAW = "IRONLAW";
    public static final String ECLECTIC = "ECLECTIC";
    public static final String CUSTOMARY = "CUSTOMARY";
    public static final String INCISIVE = "INCISIVE";
    public static final String SYMBIOTIC = "SYMBIOTIC";

    /** 单项 / 组合两种来源类型 */
    public static final String SINGLE = "SINGLE";
    public static final String DUAL = "DUAL";

    private static final List<Option> OPTIONS = Collections.unmodifiableList(Arrays.asList(
            new Option(WARLIKE, "好战", SINGLE, "崇尚冲突与变革，习惯以力量解决争端。", "destruction"),
            new Option(INCLUSIVE, "包容", SINGLE, "消弭彼此边界，接纳不同的族群与信仰。", "fusion"),
            new Option(ORDERLY, "守序", SINGLE, "尊重律令与传统，把稳定视为最高价值。", "order"),
            new Option(INQUISITIVE, "求知", SINGLE, "推崇逻辑、证据与思辨，以理解代替盲从。", "reason"),
            new Option(NATURAL, "顺应", SINGLE, "尊重本能与生长，顺势而为、不违天性。", "nature"),
            new Option(FANATIC, "狂热", DUAL, "以激烈手段推动同化与革新，破旧而后立。", "destruction", "fusion"),
            new Option(RITUAL, "礼法", DUAL, "用仪式与规范维系共同体，融合有序传承。", "fusion", "order"),
            new Option(ENLIGHTENED, "清明", DUAL, "以理性阐明秩序，清明治理、赏罚有据。", "order", "reason"),
            new Option(HARMONIOUS, "和谐", DUAL, "理性与本能相调和，在思辨与天性之间取舍有度。", "reason", "nature"),
            new Option(WILD, "野性", DUAL, "在破坏与生长之间保持原始活力，不受拘束。", "nature", "destruction"),
            new Option(IRONLAW, "铁律", DUAL, "以严苛律令推动革故鼎新，违令者受迅疾惩戒。", "destruction", "order"),
            new Option(ECLECTIC, "会通", DUAL, "博采众长而以理辨之，在交流中提炼共通的原则。", "fusion", "reason"),
            new Option(CUSTOMARY, "循常", DUAL, "视传统为自然之序，依岁时与旧例维系共同体。", "order", "nature"),
            new Option(INCISIVE, "锐断", DUAL, "以冷静思辨切开旧弊，宁可断绝也不容忍含混。", "reason", "destruction"),
            new Option(SYMBIOTIC, "共生", DUAL, "人与人、人与万物互为滋养，在交融中各自繁盛。", "nature", "fusion")
    ));

    private CultureEthos() {
    }

    /** 供接口返回的可序列化选项列表，顺序即前端展示顺序 */
    public static List<Map<String, Object>> options() {
        return OPTIONS.stream().map(option -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("code", option.code);
            map.put("label", option.label);
            map.put("type", option.type);
            map.put("description", option.description);
            map.put("ideologies", option.ideologies);
            return map;
        }).collect(Collectors.toList());
    }

    /** 归一化编码：空值返回 null，未知编码返回 null */
    public static String normalize(String code) {
        if (code == null) return null;
        String value = code.trim().toUpperCase(Locale.ROOT);
        if (value.isEmpty()) return null;
        for (Option option : OPTIONS) {
            if (option.code.equals(value)) return value;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return normalize(code) != null;
    }

    public static String label(String code) {
        String normalized = normalize(code);
        if (normalized == null) return null;
        return OPTIONS.stream()
                .filter(option -> option.code.equals(normalized))
                .map(option -> option.label)
                .findFirst()
                .orElse(null);
    }

    private static final class Option {
        private final String code;
        private final String label;
        private final String type;
        private final String description;
        private final List<String> ideologies;

        private Option(String code, String label, String type, String description, String... ideologies) {
            this.code = code;
            this.label = label;
            this.type = type;
            this.description = description;
            this.ideologies = Collections.unmodifiableList(Arrays.asList(ideologies));
        }
    }
}
