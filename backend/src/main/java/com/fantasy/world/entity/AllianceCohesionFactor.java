package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 用户自定义的影响团结度条目。 */
@Data
@TableName("t_alliance_cohesion_factor")
public class AllianceCohesionFactor {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long allianceId;
    private String name;
    private String description;
    private Integer value;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
