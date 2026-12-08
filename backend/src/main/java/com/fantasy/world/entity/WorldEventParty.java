package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 事件参与者：阵营、联盟或角色。 */
@Data
@TableName("t_world_event_party")
public class WorldEventParty {

    public static final String TYPE_FACTION = "FACTION";
    public static final String TYPE_ALLIANCE = "ALLIANCE";
    public static final String TYPE_CHARACTER = "CHARACTER";

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long eventId;
    private String partyType;
    private Long partyId;
    /** 参与角色/立场，如 发起者、见证者 */
    private String role;
    private Integer sortOrder;

    /** 查询回填 */
    @TableField(exist = false)
    private String partyName;
}
