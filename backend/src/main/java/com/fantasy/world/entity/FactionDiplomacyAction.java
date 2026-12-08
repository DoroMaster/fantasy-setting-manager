package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阵营外交互动记录：单向「我方 -> 对方」，撤销后不再计入评价。
 * value 为发起时的快照，后续调整互动库不会改写既有记录。
 */
@Data
@TableName("t_faction_diplomacy_action")
public class FactionDiplomacyAction {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 发起方阵营 ID */
    private Long factionId;

    /** 目标阵营 ID */
    private Long targetFactionId;

    /** 外交互动 ID */
    private Long actionId;

    /** 发起时快照的评价增减值 */
    private Integer value;

    private String note;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
