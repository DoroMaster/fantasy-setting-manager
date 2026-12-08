package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 建筑解锁条件：ERA 用 eraCode，其余类型用 nodeId。
 */
@Data
@TableName("t_building_condition")
public class BuildingCondition {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long buildingId;

    /** 条件类型：ERA / TECH / ORGANIZATION_FORM / POWER_SYSTEM / COUNCIL_SYSTEM / CULTURE / FAITH */
    private String type;

    /** 时代代号（仅 ERA 使用） */
    private String eraCode;

    /** 节点 ID（ERA 以外的条件使用） */
    private Long nodeId;

    /** 查询时回填的节点 / 时代名称 */
    @TableField(exist = false)
    private String nodeName;

    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
