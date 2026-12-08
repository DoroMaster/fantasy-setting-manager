package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 装备强化（全局库）：每件装备最多选择 1 项主要强化和多项次要强化。
 * allowed_categories 以 JSON 数组保存可适用的装备类别；解锁需求仅支持科技 / 文化。
 */
@Data
@TableName("t_equipment_enhancement")
public class EquipmentEnhancement {

    public static final String TYPE_PRIMARY = "PRIMARY";
    public static final String TYPE_SECONDARY = "SECONDARY";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 稳定代码 */
    private String code;

    /** 强化名称 */
    private String name;

    /** 说明（解释名称的含义与内容） */
    private String description;

    /** 强化类型：PRIMARY 主要强化 / SECONDARY 次要强化 */
    private String enhancementType;

    /** 展示色值 */
    private String color;

    /** 适用装备类别（JSON 字符串数组） */
    private String allowedCategories;

    /** 解锁需求类型：TECH / CULTURE，空表示不限 */
    private String unlockType;

    /** 解锁节点ID */
    private Long unlockNodeId;

    /** 展示顺序 */
    private Integer sortOrder;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
