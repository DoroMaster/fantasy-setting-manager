package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 角色理念特技全局库：达成理念与来源限制后，在对应位阶槽位中选择。 */
@Data
@TableName("t_character_perk")
public class CharacterPerk {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String description;
    private String color;
    private String allowedRaceIds;
    private String requiredCareerIds;
    private String requiredLegendIds;
    private Integer minDestruction;
    private Integer minFusion;
    private Integer minOrder;
    private Integer minReason;
    private Integer minNature;
    private Integer effectDestruction;
    private Integer effectFusion;
    private Integer effectOrder;
    private Integer effectReason;
    private Integer effectNature;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
