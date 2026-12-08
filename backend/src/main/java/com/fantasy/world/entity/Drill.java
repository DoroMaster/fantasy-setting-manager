package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 训练操典（全局库）：记录单位基础框架——按所配置装备类型选择的使用类别、可用技能与可配置装备类型。
 * 阵营以「操典 + 种族 + 装备 + 解锁需求」派生操典单位。
 * 解锁需求为单个科技或政体节点（unlockType + unlockNodeId），技能/装备类型与类别映射存 JSON 字符串。
 */
@Data
@TableName("t_drill")
public class Drill {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 稳定代码 */
    private String code;

    /** 操典名称 */
    private String name;

    /** 操典说明（解释名称内容） */
    private String description;

    /** 时代限制 */
    private String era;

    /** 历史字段：旧版解锁科技ID列表，保留兼容，不再参与解锁判定 */
    private String reqTechIds;

    /** 解锁需求类型：TECH / ORGANIZATION_FORM / POWER_SYSTEM / COUNCIL_SYSTEM，空表示不限 */
    private String unlockType;

    /** 解锁需求节点ID：对应科技节点或政体节点 */
    private Long unlockNodeId;

    /** 历史兼容：使用武器类别（JSON数组），现由 equipCategoryMap 统一维护 */
    private String weaponType;

    /** 历史兼容：使用护甲类别（JSON数组），现由 equipCategoryMap 统一维护 */
    private String armorType;

    /** 按可配置装备类型分组的使用类别（JSON对象：类型名 -> 类别名数组） */
    private String equipCategoryMap;

    /** 可用技能（JSON字符串数组，历史名称列，保存时由 skillIds 同步） */
    private String skills;

    /** 可用技能ID列表（JSON数组，引用全局单位技能库） */
    private String skillIds;

    /** 可配置装备类型（JSON字符串数组，取自装备类型树的类型名） */
    private String equipSlots;

    /** 单位标签ID列表（JSON数组） */
    private String tagIds;

    /** 排序 */
    private Integer sortOrder;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
