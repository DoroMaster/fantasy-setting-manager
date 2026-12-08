package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 联盟目的对某项非自定义团结度条目的百分比影响。 */
@Data
@TableName("t_alliance_purpose_cohesion_modifier")
public class AlliancePurposeCohesionModifier {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long purposeId;
    private String cohesionItemCode;
    private Integer percentage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
