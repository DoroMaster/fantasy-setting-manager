package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 定居点地图：每个定居点一张独立的六边形网格，用于在该定居点内放置建筑。
 * 世界地图上该定居点每占用一个 hex，本地展开为一个六环同心六边形（半径 6，127 格）。
 */
@Data
@TableName("t_settlement_map")
public class SettlementMap {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属定居点 */
    @TableField("settlement_id")
    private Long settlementId;

    /** 所属世界 */
    @TableField("world_id")
    private Long worldId;

    /** 列数 */
    private Integer cols;

    /** 行数；字段名避开 SQL 关键字 ROWS，对外仍序列化为 rows */
    @JsonProperty("rows")
    @TableField("row_count")
    private Integer rowCount;

    /** 布局种子 */
    private String seed;

    /** 布局来源：WORLD=按世界地图占格预设，GRID=按规模默认网格 */
    @TableField("layout_source")
    private String layoutSource;

    /** 世界原点列：本地 0 列对应的世界地图列号 */
    @TableField("origin_col")
    private Integer originCol;

    /** 世界原点行：本地 0 行对应的世界地图行号（保持奇偶） */
    @TableField("origin_row")
    private Integer originRow;

    /** 每个世界地块展开的同心六边形半径：1=旧版单格，6=六环 127 格 */
    private Integer subdivision;

    /** 子格形态：SQUARE=旧版 6×6 方格，HEX_RING=六环同心六边形（默认） */
    @TableField("cell_mode")
    private String cellMode;

    /** 接口下发：定居点名称 */
    @TableField(exist = false)
    private String settlementName;

    /** 接口下发：定居点规模 */
    @TableField(exist = false)
    private String settlementType;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
