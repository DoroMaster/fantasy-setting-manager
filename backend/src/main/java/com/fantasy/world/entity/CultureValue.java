package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文化在一条价值观轴上选中的尺度（复合主键：文化 + 轴）
 */
@Data
@TableName("t_culture_value")
public class CultureValue {

    private Long cultureId;

    private Long axisId;

    private Long optionId;

    private LocalDateTime createdAt;
}
