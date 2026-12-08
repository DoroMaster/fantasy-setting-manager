package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 合约主体：阵营或联盟。 */
@Data
@TableName("t_treaty_party")
public class TreatyParty {

    public static final String TYPE_FACTION = "FACTION";
    public static final String TYPE_ALLIANCE = "ALLIANCE";

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long treatyId;
    private String partyType;
    private Long partyId;
    private String role;
    private Integer sortOrder;

    @TableField(exist = false)
    private String partyName;
}
