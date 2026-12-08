package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 角色特质全局库：性格与品质，可好可坏；互斥特质不可同时拥有。 */
@Data
@TableName("t_character_trait")
public class CharacterTrait {

    public static final String KIND_GOOD = "GOOD";
    public static final String KIND_BAD = "BAD";
    public static final String KIND_NEUTRAL = "NEUTRAL";

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String description;
    private String color;
    private String kind;
    /** 互斥特质ID列表（JSON数组，双向校验） */
    private String conflictIds;
    private Integer effectDestruction;
    private Integer effectFusion;
    private Integer effectOrder;
    private Integer effectReason;
    private Integer effectNature;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
