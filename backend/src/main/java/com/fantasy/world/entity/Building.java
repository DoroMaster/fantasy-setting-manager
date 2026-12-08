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
 * 建筑全局库条目。
 *
 * <p>解锁条件不直接写在建筑上，而是存于 t_building_condition，多条条件为「且」关系。</p>
 */
@Data
@TableName("t_building")
public class Building {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 唯一标识 */
    private String code;

    /** 建筑名称 */
    private String name;

    /** 建筑说明：解释名称本身的含义与内容 */
    private String description;

    /** 建筑类别，如行政 / 军事 / 生产 / 宗教 / 奇观 */
    private String category;

    /** 建筑效果说明 */
    private String effect;

    /** 解锁条件（多条同时满足） */
    @TableField(exist = false)
    private List<BuildingCondition> conditions = new ArrayList<>();

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
