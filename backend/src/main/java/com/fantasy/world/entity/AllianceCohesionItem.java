package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fantasy.world.dto.AllianceCohesionRule;
import lombok.Data;

import java.time.LocalDateTime;

/** 团结度条目库：列出构成团结度的六项客观维度，并保存各自的基础值与特有计算规则。 */
@Data
@TableName("t_alliance_cohesion_item")
public class AllianceCohesionItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String description;

    /** 条目基础值，特有规则的计算起点 */
    private Integer baseValue;

    /** 该条目特有计算规则 JSON */
    private String ruleConfig;

    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 解析后的规则，查询时回填，不落库 */
    @TableField(exist = false)
    private AllianceCohesionRule rule;
}
