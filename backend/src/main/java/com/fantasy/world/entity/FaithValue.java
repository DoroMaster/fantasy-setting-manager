package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 派系在一条价值观轴上选中的尺度（复合主键：派系 + 轴）。
 * faith_id 为兼容字段，写入所属信仰 ID。
 */
@Data
@TableName("t_faith_value")
public class FaithValue {

    /** 兼容字段：所属信仰 ID */
    private Long faithId;

    /** 派系 ID */
    @TableField("sect_id")
    private Long sectId;

    private Long axisId;

    private Long optionId;

    private LocalDateTime createdAt;
}
