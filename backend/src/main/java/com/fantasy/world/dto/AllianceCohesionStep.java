package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 单个非自定义团结度条目的计算过程，查询时回填，不落库。 */
@Data
public class AllianceCohesionStep {

    private String code;
    private String name;
    private String description;

    /** 未叠加目的修正前的基础分 */
    private int base;

    /** 当前联盟各目的在该条目上的原始百分比合计（仅用于展示） */
    private int percent;

    /** 作为增长基准的首个目的代号 */
    private String primaryPurposeCode;

    /** 作为增长基准的首个目的名称 */
    private String primaryPurposeName;

    /** 首个目的在该条目上的原始百分比 */
    private int primaryPercent;

    /** 当前联盟采用的目的数量 */
    private int purposeCount;

    /** 多目的增长衰减比例（百分比）：1 目的 100%，每多 1 目的 -10，最低 60% */
    private int attenuation;

    /** 首个目的百分比按目的数量衰减后实际参与计算的百分比；负向修正不衰减 */
    private int effectivePercent;

    /** 有效百分比对应的分值增减（截断前） */
    private int delta;

    /** 叠加百分比并截断到 0~100 后的展示值 */
    private int adjusted;

    /** 当前联盟各目的分别提供的百分比修正（仅用于展示，后续目的不抬高增长） */
    private List<Modifier> modifiers = new ArrayList<>();

    @Data
    public static class Modifier {
        private String purposeCode;
        private String purposeName;
        private int percent;
        private int delta;
    }
}
