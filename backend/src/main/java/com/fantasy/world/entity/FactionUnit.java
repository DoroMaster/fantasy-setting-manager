package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 阵营单位库。type=DRILL 操典单位（操典+种族+装备派生）、
 * CRAFTED 制造单位（图纸+资源+装备+科技产出）、NATIVE 原生单位（手动录入，突出特有能力）。
 * equipmentIds / skills 为 JSON 字符串。
 */
@Data
@TableName("t_faction_unit")
public class FactionUnit {

    public static final String TYPE_DRILL = "DRILL";
    public static final String TYPE_CRAFTED = "CRAFTED";
    public static final String TYPE_NATIVE = "NATIVE";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long factionId;

    /** 单位名称 */
    private String name;

    /** 单位类型 */
    private String type;

    /** 单位位阶：CORE 核心 / ELITE 精英 / CHAMPION 冠军 / LEGENDARY 传奇 / MYTHIC 神话 */
    @JsonProperty("rank")
    @TableField("unit_rank")
    private String unitRank;

    /** 单位说明 */
    private String description;

    /** 所属种族ID */
    private Long raceId;

    /** 来源操典ID（操典单位） */
    private Long drillId;

    /** 来源图纸ID（制造单位） */
    private Long blueprintId;

    /** 来源全局单位ID（从单位列表导入） */
    private Long sourceUnitId;

    /** 型号（制造单位，按需求调整） */
    private String model;

    /** 能源（制造单位） */
    private String energy;

    /** 主要材料（制造单位） */
    private String material;

    /** 配备装备ID列表（JSON数组） */
    private String equipmentIds;

    /** 技能列表（JSON字符串数组，历史名称列，保存时由 skillIds 同步） */
    private String skills;

    /** 技能ID列表（JSON数组，引用全局单位技能库） */
    private String skillIds;

    /** 特有能力（JSON字符串数组，历史名称列，保存时由 abilitySkillIds 同步） */
    private String abilities;

    /** 特有能力技能ID列表（JSON数组，引用全局单位技能库） */
    private String abilitySkillIds;

    /** 自有单位标签ID列表（JSON数组；操典/图纸的继承标签在查询时动态合并） */
    private String tagIds;

    /** 时代 */
    private String era;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 从来源操典 / 单位图纸继承的固定标签ID（查询时回填，不落库、不可手动移除） */
    @TableField(exist = false)
    private List<Long> inheritedTagIds;
}
