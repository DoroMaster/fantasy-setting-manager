package com.fantasy.world.dto;

import lombok.Data;

import java.util.Map;

/**
 * 阵营种族权利选择更新请求。
 * raceId 为具体种族ID，0 表示预设次要种族权利。
 * choices: rightId -> optionId（未选的权利不提交；提交 null 值表示清除该权利选择）。
 */
@Data
public class FactionRaceRightUpdate {

    private Long raceId;

    private Map<Long, Long> choices;
}
