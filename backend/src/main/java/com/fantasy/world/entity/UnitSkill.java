package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 单位技能（全局库）：给训练操典、单位图纸、全局单位与阵营单位共用的可复用技能。
 * 各来源以 skill_ids 引用本库，skills 保留对应的技能名称数组供既有派生逻辑使用。
 */
@Data
@TableName("t_unit_skill")
public class UnitSkill {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 稳定代码 */
    private String code;

    /** 技能名称 */
    private String name;

    /** 说明（解释名称的含义与内容） */
    private String description;

    /** 技能色值 */
    private String color;

    /** 展示顺序 */
    private Integer sortOrder;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
