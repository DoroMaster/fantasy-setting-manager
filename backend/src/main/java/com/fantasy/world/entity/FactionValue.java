package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阵营在一条价值观轴上选中的尺度（复合主键：阵营 + 轴）
 */
@Data
@TableName("t_faction_value")
public class FactionValue {

    private Long factionId;

    private Long axisId;

    private Long optionId;

    private LocalDateTime createdAt;
}
