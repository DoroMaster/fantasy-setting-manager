package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 角色职业 / 传奇技能树节点：每级加点都会影响角色五项社会理念。 */
@Data
@TableName("t_character_skill_node")
public class CharacterSkillNode {

    public static final String OWNER_CAREER = "CAREER";
    public static final String OWNER_LEGEND = "LEGEND";

    @TableId(type = IdType.AUTO)
    private Long id;
    private String ownerType;
    private Long ownerId;
    private String code;
    private String name;
    private String description;
    /** 前置节点ID列表（JSON数组，须在同一棵树内） */
    private String preIds;
    /** 前置节点等级需求（JSON对象：前置节点ID -> 所需等级，缺省为 1） */
    private String preLevelRequirements;
    private Integer maxLevel;
    private Integer effectDestruction;
    private Integer effectFusion;
    private Integer effectOrder;
    private Integer effectReason;
    private Integer effectNature;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
