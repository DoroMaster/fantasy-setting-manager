package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 角色传奇类型全局库：位阶达到传奇后方可选择，可限制种族、职业与五项理念下限。 */
@Data
@TableName("t_character_legend")
public class CharacterLegend {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String description;
    private String color;
    /** 种族限制ID列表（JSON数组，空表示不限） */
    private String allowedRaceIds;
    /** 职业限制ID列表（JSON数组，空表示不限） */
    private String allowedCareerIds;
    private Integer minDestruction;
    private Integer minFusion;
    private Integer minOrder;
    private Integer minReason;
    private Integer minNature;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
