package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 阵营种族配置更新请求（一次提交主体、次要种族、比例与预设权利） */
@Data
public class FactionRaceUpdate {

    private Long mainRaceId;

    /** 主体种族人口占比 */
    private Integer mainRatio;

    private List<MinorityInput> minorities = new ArrayList<>();

    @Data
    public static class MinorityInput {
        private Long raceId;
        private Integer ratio;
    }
}

/** 阵营种群权利选择更新请求：scope=MAIN / MINORITY / PRESET，raceId 在 MINORITY 时必填 */
