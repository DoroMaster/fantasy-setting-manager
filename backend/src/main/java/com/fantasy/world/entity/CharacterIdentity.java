package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 角色身份全局库：贵族、平民、学者等可多选的社会身份。 */
@Data
@TableName("t_character_identity")
public class CharacterIdentity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String description;
    private String color;
    private Integer effectDestruction;
    private Integer effectFusion;
    private Integer effectOrder;
    private Integer effectReason;
    private Integer effectNature;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
