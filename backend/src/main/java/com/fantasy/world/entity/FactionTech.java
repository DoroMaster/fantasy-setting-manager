package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阵营与科技的关联（复合主键）
 */
@Data
@TableName("t_faction_tech")
public class FactionTech {

    private Long factionId;

    private Long techId;

    private LocalDateTime createdAt;
}
