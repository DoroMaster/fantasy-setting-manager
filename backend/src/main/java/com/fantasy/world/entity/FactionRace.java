package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 阵营-种族关联：主体种族（MAIN）或一个次要种族（MINORITY），ratio 为人口占比。
 */
@Data
@TableName("t_faction_race")
public class FactionRace {

    public static final String ROLE_MAIN = "MAIN";
    public static final String ROLE_MINORITY = "MINORITY";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long factionId;
    private Long raceId;
    private String role;
    private Integer ratio;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 种族名称（查询时回填，不落库） */
    @TableField(exist = false)
    private String raceName;

    /** 该种族选中的权利：rightId -> optionId（查询时回填，不落库） */
    @TableField(exist = false)
    private Map<Long, Long> rights;
}
