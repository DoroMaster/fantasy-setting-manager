package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 科技树标签卡：每张标签卡承载一张独立的 DAG 画布（例如「战争」「探索」）。
 */
@Data
@TableName("t_tech_tree")
public class TechTree {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 标签卡名称 */
    private String name;

    /** 标签卡说明 */
    private String description;

    /** 标签卡主题色 */
    private String color;

    /** 展示顺序 */
    private Integer sortOrder;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
