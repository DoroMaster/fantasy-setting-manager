package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 种族。
 *
 * <p>parent_id 表达「主种族 -> 亚种」关系：为空表示主种族，非空表示亚种。
 * 创建或更新亚种时，必须至少保留一个主种族的特性（业务校验在 RaceServiceImpl）。</p>
 */
@Data
@TableName("t_race")
public class Race {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 种族名称 */
    private String name;

    /** 种族描述 */
    private String description;

    /** 主种族ID（亚种指向主种族），为空表示主种族 */
    private Long parentId;

    /** 性别限制：BOTH 男女两性 / MALE_ONLY 只有男性 / FEMALE_ONLY 只有女性 / HERMAPHRODITE 双性别 / NONE 无性别 */
    private String genderLimit;

    /** 绑定的角色形象模板ID，可空；亚种未绑定时继承主种族 */
    private Long portraitTemplateId;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 拥有的特性ID列表（查询时回填，不落库） */
    @TableField(exist = false)
    private List<Long> traitIds;

    /** 拥有的特性详情（查询时回填，不落库） */
    @TableField(exist = false)
    private List<RaceTrait> traits;

    /** 主种族名称（查询时回填，不落库） */
    @TableField(exist = false)
    private String parentName;
}
