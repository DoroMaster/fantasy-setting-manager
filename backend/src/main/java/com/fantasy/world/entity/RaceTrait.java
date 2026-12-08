package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * 种族特性。五项社会理念增减平铺为字段，取值 -10 ~ 10，不强制合计为 0。
 * 互斥关系由 t_race_trait_exclusive 双向表达，查询时回填到 exclusiveIds。
 */
@Data
@TableName("t_race_trait")
public class RaceTrait {

    /** 特性类型合法值：种族特性仅描述生理事实，社群意识形态归入文化模块 */
    public static final List<String> TYPE_CODES = Arrays.asList(
            "ENVIRONMENT", "TOLERANCE", "MOTION", "COGNITION", "PHYSIOLOGY", "ARCANE");

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 特性名称 */
    private String name;

    /** 特性类型：ENVIRONMENT环境适应/TOLERANCE身体耐受/MOTION行动机能/COGNITION认知机能/PHYSIOLOGY生理异能/ARCANE魔力亲和 */
    private String type;

    /** 特性描述 */
    private String description;

    /** 产生理念·毁灭 */
    private Integer destruction;

    /** 产生理念·融合 */
    private Integer fusion;

    /** 产生理念·秩序（SQL 保留字，需转义） */
    @TableField("`order`")
    private Integer order;

    /** 产生理念·理性 */
    private Integer reason;

    /** 产生理念·自然 */
    private Integer nature;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 互斥特性ID列表（查询时回填，不落库） */
    @TableField(exist = false)
    private List<Long> exclusiveIds;

    /** 按索引取理念值：0 毁灭 / 1 融合 / 2 秩序 / 3 理性 / 4 自然 */
    public int effect(int index) {
        switch (index) {
            case 0: return nvl(destruction);
            case 1: return nvl(fusion);
            case 2: return nvl(order);
            case 3: return nvl(reason);
            case 4: return nvl(nature);
            default: return 0;
        }
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
