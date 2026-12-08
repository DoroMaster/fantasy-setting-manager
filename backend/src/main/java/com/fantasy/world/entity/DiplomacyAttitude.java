package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 外交态度：我方对某个对方阵营的态度，作为外交影响表的纵轴。
 * weight 为影响倍率（可为负），不同态度对同一影响有不同权重系数。
 */
@Data
@TableName("t_diplomacy_attitude")
public class DiplomacyAttitude {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String description;
    private String color;

    /** 影响倍率百分比，100 为原值，负值反转影响方向 */
    private Integer weight;

    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
