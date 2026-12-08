package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 外交互动库：可对已建交阵营发起的行为。
 *
 * <p>与外交影响不同，互动由用户主动发起并记录，产生固定的评价增减值；
 * 同一互动可重复发起，记录可撤销。</p>
 */
@Data
@TableName("t_diplomacy_action")
public class DiplomacyAction {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String description;

    /** 产生的外交评价增减，-100~100 */
    private Integer value;

    /** POSITIVE 正向 / NEGATIVE 负向，仅作展示分类 */
    private String kind;

    private String color;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
