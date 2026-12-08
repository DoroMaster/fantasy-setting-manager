package com.fantasy.world.dto;

import lombok.Data;

/** 联盟目的在某一团结度等级下产生的五项社会理念加成。 */
@Data
public class AlliancePurposeLevelEffect {

    /** 联盟等级 1~5 */
    private int level;

    private int destruction;
    private int fusion;
    private int order;
    private int reason;
    private int nature;
}
