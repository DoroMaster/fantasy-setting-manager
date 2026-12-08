package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 外交影响：产生正负向外交评价的固定触发条件，作为外交影响表的横轴。
 * 影响由系统按固定规则判定是否触发，界面不开放增删改。
 */
@Data
@TableName("t_diplomacy_impact")
public class DiplomacyImpact {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String description;

    /** 默认评价增减值 */
    private Integer baseValue;

    /** POSITIVE 正向 / NEGATIVE 负向，仅作展示分类 */
    private String kind;

    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
