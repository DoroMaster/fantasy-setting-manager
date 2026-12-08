package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 制造图纸（全局库）。type=EQUIPMENT 时消耗资源产出装备并记入阵营装备库；
 * type=UNIT 时描述单位框架（能源/材料/可配备装备/技能），配合资源与解锁需求产出制造单位。
 * 解锁需求为单个科技或政体节点（unlockType + unlockNodeId）；
 * resources / equipSlots / skills / equipCategoryMap 均为 JSON 字符串。
 */
@Data
@TableName("t_blueprint")
public class Blueprint {

    /** 装备图纸 */
    public static final String TYPE_EQUIPMENT = "EQUIPMENT";
    /** 单位图纸 */
    public static final String TYPE_UNIT = "UNIT";

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;

    /** 图纸名称 */
    private String name;

    /** 类型：EQUIPMENT装备 / UNIT单位 */
    private String type;

    /** 图纸说明 */
    private String description;

    /** 时代限制 */
    private String era;

    /** 历史字段：旧版解锁科技ID列表，保留兼容，不再参与解锁判定 */
    private String reqTechIds;

    /** 解锁需求类型：TECH / ORGANIZATION_FORM / POWER_SYSTEM / COUNCIL_SYSTEM，空表示不限 */
    private String unlockType;

    /** 解锁需求节点ID：对应科技节点或政体节点 */
    private Long unlockNodeId;

    /** 产出名称：装备图纸=装备名；单位图纸=单位类型名 */
    private String outputName;

    /** 产出类别：装备类别或单位类别 */
    private String outputCategory;

    /** 能源类型（单位图纸） */
    private String energy;

    /** 主要材料说明（单位图纸） */
    private String material;

    /** 可配置装备类型（JSON字符串数组，取自装备类型树的类型名，单位图纸） */
    private String equipSlots;

    /** 按可配置装备类型分组的使用类别（JSON对象：类型名 -> 类别名数组，单位图纸） */
    private String equipCategoryMap;

    /** 固有技能（JSON字符串数组，历史名称列，保存时由 skillIds 同步） */
    private String skills;

    /** 固有技能ID列表（JSON数组，引用全局单位技能库） */
    private String skillIds;

    /** 消耗资源（JSON数组：[{code,name,amount}]） */
    private String resources;

    /** 单位标签ID列表（JSON数组，单位图纸派生的单位会继承） */
    private String tagIds;

    private Integer sortOrder;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
