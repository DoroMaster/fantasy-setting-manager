package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 战争重大事件年表条目。时间关联历法年月日。 */
@Data
@TableName("t_war_event")
public class WarEvent {

    /** 事件类型（与前端 WAR_EVENT_TYPES 同构） */
    public static final String TYPE_CAUSE = "CAUSE";
    public static final String TYPE_BATTLE = "BATTLE";
    public static final String TYPE_JOIN = "JOIN";
    public static final String TYPE_EXIT = "EXIT";
    public static final String TYPE_END = "END";
    public static final String TYPE_OTHER = "OTHER";

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long warId;
    private String eventType;
    private String title;
    private String description;
    private Long calendarId;
    private Integer calendarYear;
    private Integer calendarMonth;
    private Integer calendarDay;
    /** 关联阵营ID（JOIN/EXIT 事件的加入/退出方） */
    private Long factionId;
    private Integer sortOrder;

    /** 查询回填：关联阵营名称 */
    @TableField(exist = false)
    private String factionName;
    /** 查询回填：按历法偏移换算的绝对年份，供时间轴排序 */
    @TableField(exist = false)
    private Integer absoluteYear;
    /** 查询回填：历法名称 */
    @TableField(exist = false)
    private String calendarName;
}
