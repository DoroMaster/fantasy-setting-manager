package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 通用事件。时间点关联历法，绝对年份在查询时回填供时间轴排序。 */
@Data
@TableName("t_world_event")
public class WorldEvent {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    /** 事件说明（解释事件本身的由来与经过） */
    private String description;
    private String color;
    private Long calendarId;
    private Integer calendarYear;
    private Integer calendarMonth;
    private Integer calendarDay;
    private Integer sortOrder;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private List<WorldEventParty> parties;
    /** 查询回填 */
    @TableField(exist = false)
    private Integer absoluteYear;
    @TableField(exist = false)
    private String calendarName;
}
