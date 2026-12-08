package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 装备类型树（全局库）：父节点为装备类型（武器/护甲/道具/能源核心），子节点为装备类别（单手剑/长矛/饰品等）。
 *
 * <p>parent_id 为空表示装备类型，非空表示隶属于某个装备类型的装备类别。</p>
 */
@Data
@TableName("t_equipment_type")
public class EquipmentType {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 父节点ID：为空表示装备类型 */
    private Long parentId;

    /** 节点层级：TYPE 装备类型 / CATEGORY 装备类别 */
    private String nodeType;

    /** 节点名称 */
    private String name;

    /** 说明（解释名称与内容） */
    private String description;

    /** 同级排序 */
    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** 父节点名称（查询时回填） */
    @TableField(exist = false)
    private String parentName;

    /** 直接子节点数量（查询时回填） */
    @TableField(exist = false)
    private Integer childCount;

    /** 子节点（树形查询时回填） */
    @TableField(exist = false)
    private List<EquipmentType> children = new ArrayList<>();
}
