package com.fantasy.world.dto;

import lombok.Data;

/** 六项非自定义团结度条目的共同衰减规则说明，查询时回填，不落库。 */
@Data
public class AllianceCohesionGrowth {

    /** 当前联盟采用的目的数量 */
    private int purposeCount;

    /** 增长衰减比例：1 目的 100%，2 目的 90%，3 目的 80%，4 目的 70%，5 目的及以上 60% */
    private int attenuation;

    /** 各项增长统一以首个目的为准，这里记录其代号 */
    private String primaryPurposeCode;

    /** 首个目的名称，便于前端展示 */
    private String primaryPurposeName;
}
