package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fantasy.world.common.IdeologyValues;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色：可属于多个阵营或独立存在；位阶与单位一致。
 * 技能构成 = 职业（必选其一）+ 传奇类型（传奇及以上可选其一）+ 理念特技（按位阶开放槽位）。
 */
@Data
@TableName("t_character")
public class Character {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String title;
    /** 角色位阶，复用单位位阶五档；接口字段名为 rank */
    @JsonProperty("rank")
    @TableField("unit_rank")
    private String unitRank;
    private String gender;
    private Long raceId;
    /** 所属文化ID：有且只有一个，来自 t_culture */
    private Long cultureId;
    /** 角色信仰ID：至多一个，来自 t_faith，允许为空 */
    private Long faithId;
    private String appearance;
    /** 角色个人信条（自由文本） */
    @TableField("value_beliefs")
    private String valueBeliefs;
    /** 角色价值观选择（JSON 对象：价值观轴ID -> 档位ID） */
    private String valueSelections;
    private String description;
    /** 所属阵营ID列表（JSON数组，可为空） */
    private String factionIds;
    /** 身份ID列表（JSON数组） */
    private String identityIds;
    /** 特质ID列表（JSON数组） */
    private String traitIds;
    private Long careerId;
    private Long legendId;
    /** 理念特技ID列表（JSON数组，数量受位阶槽位限制） */
    private String perkIds;
    private Long ambitionId;
    private Integer ambitionLevel;
    private Integer smallGoalCompletions;
    private Boolean finalGoalCompleted;
    /** 目标进度（JSON对象：{ambitionId, small: {索引 -> 进度}, final: 进度}） */
    private String goalProgress;
    /** 职业技能加点（JSON对象：nodeId -> level） */
    private String careerSkills;
    /** 传奇技能加点（JSON对象：nodeId -> level） */
    private String legendSkills;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 查询时回填的五项社会理念汇总（不落库） */
    @TableField(exist = false)
    private IdeologyValues ideology;
}
