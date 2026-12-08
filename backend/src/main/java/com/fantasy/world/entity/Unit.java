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
 * 全局单位库（单位列表）：集中定义所有单位模板及其加入需求。
 * 阵营单位库按「时代 + 科技 + 种族」需求从此处导入，导入后形成独立的阵营单位记录。
 * reqTechIds / reqRaceIds / skills 为 JSON 字符串。
 */
@Data
@TableName("t_unit")
public class Unit {

    public static final String TYPE_DRILL = "DRILL";
    public static final String TYPE_CRAFTED = "CRAFTED";
    public static final String TYPE_NATIVE = "NATIVE";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 稳定代码 */
    private String code;

    /** 单位名称 */
    private String name;

    /** 单位类型 */
    private String type;

    /** 单位位阶：CORE 核心 / ELITE 精英 / CHAMPION 冠军 / LEGENDARY 传奇 / MYTHIC 神话 */
    @JsonProperty("rank")
    @TableField("unit_rank")
    private String unitRank;

    /** 来源操典ID（操典单位，DRILL） */
    private Long drillId;

    /** 来源图纸ID（制造单位，CRAFTED；仅 UNIT 类图纸） */
    private Long blueprintId;

    /** 单位说明（解释名称内容） */
    private String description;

    /** 时代需求：阵营时代须不低于该值 */
    private String era;

    /** 所需科技ID列表（JSON数组，空表示不限） */
    private String reqTechIds;

    /** 所需种族ID列表（JSON数组，空表示不限；满足其一即可） */
    private String reqRaceIds;

    /** 固有技能（JSON字符串数组，历史名称列，保存时由 skillIds 同步） */
    private String skills;

    /** 固有技能ID列表（JSON数组，引用全局单位技能库） */
    private String skillIds;

    /** 特有能力（JSON字符串数组，历史名称列，保存时由 abilitySkillIds 同步） */
    private String abilities;

    /** 特有能力技能ID列表（JSON数组，引用全局单位技能库） */
    private String abilitySkillIds;

    /** 型号 */
    private String model;

    /** 能源 */
    private String energy;

    /** 主要材料 */
    private String material;

    /** 单位标签ID列表（JSON数组） */
    private String tagIds;

    /** 派生字段：操典/图纸固定继承的单位标签ID（查询时解析，不入库） */
    @TableField(exist = false)
    private List<Long> inheritedTagIds;

    /** 排序 */
    private Integer sortOrder;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
