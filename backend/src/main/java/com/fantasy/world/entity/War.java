package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 战争。时间点通过关联历法的年月日表达，绝对年份在查询时回填供时间轴排序。 */
@Data
@TableName("t_war")
public class War {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    /** 战争背景（解释这场战争为何爆发） */
    private String background;
    /** 战争结果 */
    private String result;
    /** 战争影响 */
    private String impact;
    private String color;
    private Integer sortOrder;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private List<WarParty> parties;
    @TableField(exist = false)
    private List<WarEvent> events;
    /** 时间轴上该战争的时间跨度（最早事件绝对年份 ~ 最晚事件绝对年份） */
    @TableField(exist = false)
    private Integer startYear;
    @TableField(exist = false)
    private Integer endYear;
}
