package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 联盟成员关系。 */
@Data
@TableName("t_alliance_member")
public class AllianceMember {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long allianceId;
    private Long factionId;
    /** 设定内加入时间（关联历法年月日），与绝对年份换算供时间轴展示 */
    private Long joinCalendarId;
    private Integer joinCalendarYear;
    private Integer joinCalendarMonth;
    private Integer joinCalendarDay;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 查询时回填，不落库 */
    @TableField(exist = false)
    private String factionName;

    @TableField(exist = false)
    private Boolean founder;
}
