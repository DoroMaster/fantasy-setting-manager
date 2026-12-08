package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 外交互动表单元格：某个外交姿态下，某种外交态度面对某项外交互动时的评价增减值。
 */
@Data
@TableName("t_diplomacy_action_matrix")
public class DiplomacyActionMatrix {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long stanceId;
    private Long attitudeId;
    private Long actionId;

    /** 评价增减值，-100~100 */
    private Integer value;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
