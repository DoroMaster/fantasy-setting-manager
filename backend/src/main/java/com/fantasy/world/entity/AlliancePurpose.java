package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fantasy.world.dto.AlliancePurposeLevelEffect;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 联盟目的：军事同盟 / 商贸联合 / 神圣契约 / 研究合作 / 至高秩序。 */
@Data
@TableName("t_alliance_purpose")
public class AlliancePurpose {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String description;

    /** 对应的五项社会理念键 */
    private String ideology;

    /** 按团结度等级 1~5 产生的五项社会理念加成 JSON 数组 */
    private String levelEffects;

    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 对六项非自定义团结度条目的百分比影响，查询时回填，不落库 */
    @TableField(exist = false)
    private Map<String, Integer> cohesionModifiers;

    /** 由 levelEffects 解析出的五级效果，查询时回填，不落库 */
    @TableField(exist = false)
    private List<AlliancePurposeLevelEffect> levelEffectRows;
}
