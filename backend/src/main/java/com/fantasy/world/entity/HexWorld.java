package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 六边形世界元数据。一个世界由固定行列的六边形地块组成，
 * 地块通过 world_id + 行列坐标唯一定位。
 */
@Data
@TableName("t_hex_world")
public class HexWorld {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 世界名称 */
    private String name;

    /** 列数 */
    @TableField("col_count")
    private Integer cols;

    /** 行数；字段名避开 SQL 关键字 ROWS，对外仍序列化为 rows */
    @JsonProperty("rows")
    @TableField("row_count")
    private Integer rowCount;

    /** 生成种子 */
    private String seed;

    /** 简介 */
    private String description;

    /** 所属地表世界；为空表示这是地表世界，非空表示这是对应地表世界的地下世界 */
    @TableField("surface_world_id")
    private Long surfaceWorldId;

    /** 世界层级：SURFACE / UNDERGROUND */
    private String layer;

    /** 排序 */
    @TableField("sort_order")
    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
