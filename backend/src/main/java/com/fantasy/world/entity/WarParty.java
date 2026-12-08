package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 战争参战方：阵营或联盟。加入/退出时间均关联历法年月日。 */
@Data
@TableName("t_war_party")
public class WarParty {

    public static final String TYPE_FACTION = "FACTION";
    public static final String TYPE_ALLIANCE = "ALLIANCE";

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long warId;
    private String partyType;
    private Long partyId;
    /** 立场/称谓，如 发起方、被侵略方 */
    private String side;

    private Long joinCalendarId;
    private Integer joinCalendarYear;
    private Integer joinCalendarMonth;
    private Integer joinCalendarDay;
    private Long exitCalendarId;
    private Integer exitCalendarYear;
    private Integer exitCalendarMonth;
    private Integer exitCalendarDay;
    private Integer sortOrder;

    /** 查询回填 */
    @TableField(exist = false)
    private String partyName;
    @TableField(exist = false)
    private Integer joinAbsoluteYear;
    @TableField(exist = false)
    private Integer exitAbsoluteYear;
}
