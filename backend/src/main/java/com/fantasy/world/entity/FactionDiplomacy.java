package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阵营外交关系：单向记录「我方 -> 对方」的态度与评价。
 * 建立关系时正反向成对写入，因此一方建立后双方都会出现对应记录；
 * 态度与评价各自独立，评价由我方姿态、我方态度与触发的影响实时计算。
 */
@Data
@TableName("t_faction_diplomacy")
public class FactionDiplomacy {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 本方阵营 ID */
    private Long factionId;

    /** 对方阵营 ID */
    private Long targetFactionId;

    /** 本方对对方的外交态度 ID */
    private Long attitudeId;

    /** 本方对对方的外交评价，-100~100 */
    private Integer evaluation;

    private String note;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 视角回填：评价等级代码 */
    @TableField(exist = false)
    private String evaluationLevel;

    /** 视角回填：评价等级中文名 */
    @TableField(exist = false)
    private String evaluationLabel;
}
