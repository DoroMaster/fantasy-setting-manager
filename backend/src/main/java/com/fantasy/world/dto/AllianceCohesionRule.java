package com.fantasy.world.dto;

import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 六项非自定义团结度条目各自特有的计算规则。
 *
 * <p>一个条目只读取与自己相关的字段：文化 / 种族使用「每多一种减少 + 亚系比例」，
 * 信仰使用「每多一个派系减少 + 异端额外减少」，理念使用最高理念相同 / 相对的成对增减，
 * 外交使用每种外交态度的影响，规模使用每个时代成员的基础值减少，
 * 价值观一致性使用成员逐轴偏离联盟选择 1~4 档时的扣分。</p>
 */
@Data
public class AllianceCohesionRule {

    /** 每多一种文化，基础值减少 */
    private Integer extraCulturePenalty;

    /** 亚文化按普通文化减少值的百分比计入，100 表示同等减少 */
    private Integer subcultureFactorPercent;

    /** 每多一种信仰派系，基础值减少 */
    private Integer extraSectPenalty;

    /** 每出现一对宣布异端的派系关系，额外减少 */
    private Integer heresyPenalty;

    /** 每多一个种族，基础值减少 */
    private Integer extraRacePenalty;

    /** 亚种按普通种族减少值的百分比计入，100 表示同等减少 */
    private Integer subraceFactorPercent;

    /** 一对阵营拥有相同最高社会理念时，基础值增加 */
    private Integer sameTopIdeologyBonus;

    /** 一对阵营拥有不同最高社会理念（相对最高理念）时，基础值减少 */
    private Integer differentTopIdeologyPenalty;

    /** 每种外交态度对基础值的影响，键为外交态度代号 */
    private Map<String, Integer> attitudeImpacts = new LinkedHashMap<>();

    /** 每个时代成员带来的基础值增减，负数表示增加，键为 Era 代号 */
    private Map<String, Integer> eraPenalties = new LinkedHashMap<>();

    /** 成员在一条价值观轴上偏离联盟选择 1~4 档时的扣分，键为偏离档数 */
    private Map<String, Integer> valueDeviationPenalties = new LinkedHashMap<>();

    /** 与迁移脚本一致的默认配置 */
    public static AllianceCohesionRule defaults() {
        AllianceCohesionRule rule = new AllianceCohesionRule();
        rule.setExtraCulturePenalty(15);
        rule.setSubcultureFactorPercent(50);
        rule.setExtraSectPenalty(15);
        rule.setHeresyPenalty(20);
        rule.setExtraRacePenalty(15);
        rule.setSubraceFactorPercent(50);
        rule.setSameTopIdeologyBonus(5);
        rule.setDifferentTopIdeologyPenalty(5);
        rule.getAttitudeImpacts().put("ALLIANCE", 10);
        rule.getAttitudeImpacts().put("COOPERATIVE", 6);
        rule.getAttitudeImpacts().put("INDIFFERENT", 0);
        rule.getAttitudeImpacts().put("WARY", -3);
        rule.getAttitudeImpacts().put("BULLYING", -8);
        rule.getAttitudeImpacts().put("HOSTILE", -12);
        rule.getEraPenalties().put("TRIBE", 5);
        rule.getEraPenalties().put("CITY_STATE", 8);
        rule.getEraPenalties().put("EMPIRE", 12);
        rule.getEraPenalties().put("INDUSTRIAL", 15);
        rule.getEraPenalties().put("REALM", 20);
        rule.getValueDeviationPenalties().put("1", 0);
        rule.getValueDeviationPenalties().put("2", 0);
        rule.getValueDeviationPenalties().put("3", 1);
        rule.getValueDeviationPenalties().put("4", 2);
        return rule;
    }
}
