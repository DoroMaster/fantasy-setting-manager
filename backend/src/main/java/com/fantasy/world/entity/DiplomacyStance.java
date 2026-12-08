package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 外交姿态：阵营全局配置，同时是外交影响表的分页维度。
 * 每种姿态下有一套独立的影响权重表，factor 决定该姿态对所有影响的总体敏感度。
 */
@Data
@TableName("t_diplomacy_stance")
public class DiplomacyStance {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String description;
    private String color;

    /** 评价倍率百分比，100 表示按影响原值结算 */
    private Integer factor;

    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
