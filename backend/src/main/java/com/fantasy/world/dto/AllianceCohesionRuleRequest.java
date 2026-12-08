package com.fantasy.world.dto;

import lombok.Data;

/** 保存单个非自定义团结度条目的基础值与特有规则。 */
@Data
public class AllianceCohesionRuleRequest {

    /** 条目基础值，0~100 */
    private Integer baseValue;

    /** 该条目特有计算规则 */
    private AllianceCohesionRule rule;
}
