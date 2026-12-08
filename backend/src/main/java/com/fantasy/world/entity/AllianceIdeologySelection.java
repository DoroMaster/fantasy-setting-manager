package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 联盟已设置的理念与等级；等级越高效果越强（暂为文字说明）。 */
@Data
@TableName("t_alliance_ideology_selection")
public class AllianceIdeologySelection {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long allianceId;
    private Long ideologyId;
    private Integer level;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 理念名称与五级效果，查询时回填，不落库 */
    @TableField(exist = false)
    private String ideologyName;

    @TableField(exist = false)
    private String description;

    @TableField(exist = false)
    private List<String> effects;
}
