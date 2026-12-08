package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 角色野心全局库：多个小目标与一个终极目标，完成进度决定五级野心等级。 */
@Data
@TableName("t_character_ambition")
public class CharacterAmbition {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String description;
    private String color;
    /** 小目标列表 JSON：[{name,description}] */
    private String smallGoals;
    /** 终极目标 JSON：{name,description} */
    private String finalGoal;
    /** 五级理念影响 JSON：[{destruction,fusion,order,reason,nature} × 5] */
    private String levelEffects;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
