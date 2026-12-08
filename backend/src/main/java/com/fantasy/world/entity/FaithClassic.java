package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 信仰经典库中的著作：经文、注疏、史传、仪轨等，为全局设定，
 * 可被多个信仰通过 {@link FaithClassicLink} 共同引用。
 */
@Data
@TableName("t_faith_classic")
public class FaithClassic {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 著作名称 */
    private String title;

    /** 类别：SCRIPTURE / COMMENTARY / CHRONICLE / RITUAL / CODE / OTHER */
    private String category;

    /** 作者或编纂者 */
    private String author;

    /** 成书年代 */
    private String era;

    /** 语言 */
    private String language;

    /** 内容概要 */
    private String summary;

    /** 摘录或核心段落 */
    private String excerpt;

    /** 经典库中的展示顺序 */
    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** 详情回填：该经典包含的理念 ID 列表（来自全局理念库） */
    @TableField(exist = false)
    private List<Long> idealIds;

    /** 详情回填：该经典包含的理念完整信息（按引用顺序） */
    @TableField(exist = false)
    private List<FaithIdeal> ideals;

    /** 详情回填：经典所含理念叠加出的五项社会理念变化（毁灭/融合/秩序/理性/自然） */
    @TableField(exist = false)
    private Map<String, Integer> idealEffects;
}
