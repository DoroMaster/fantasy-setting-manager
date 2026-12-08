package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阵营-种族权利选择。raceId=0 表示预设次要种族权利。
 */
@Data
@TableName("t_faction_race_right")
public class FactionRaceRight {

    public static final Long PRESET_MINORITY_RACE_ID = 0L;

    private Long factionId;

    private Long raceId;
    private Long rightId;
    private Long optionId;
    private LocalDateTime createdAt;
}
