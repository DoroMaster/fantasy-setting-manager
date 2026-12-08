package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 定居点地图格子。一格最多属于一座建筑实例（instance_id 为空表示空地），
 * 一座建筑实例只占一格；格子可同时归属一个区划（district_id 为空表示未划分）。
 */
@Data
@TableName("t_settlement_map_cell")
public class SettlementMapCell {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("map_id")
    private Long mapId;

    /** 列坐标（odd-r 偏移） */
    @JsonProperty("col")
    @TableField("col_no")
    private Integer col;

    /** 行坐标 */
    @JsonProperty("row")
    @TableField("row_no")
    private Integer rowNo;

    /** 所属世界地块的 odd-r 列（六环形态） */
    @TableField("world_col")
    private Integer worldCol;

    /** 所属世界地块的 odd-r 行（六环形态） */
    @TableField("world_row")
    private Integer worldRow;

    /** 相对世界地块中心的 axial q 偏移（-6..6） */
    @TableField("sub_q")
    private Integer subQ;

    /** 相对世界地块中心的 axial r 偏移（-6..6） */
    @TableField("sub_r")
    private Integer subR;

    /** 继承世界地块的地形代码 */
    private String terrain;

    /** 继承世界地块的地貌代码 */
    private String landform;

    /** 继承世界地块的河流边掩码（bit 0..5：右上/右/右下/左下/左/左上） */
    private Integer riverEdges;

    /** 建筑实例ID，为空表示空地；一座建筑只占一格 */
    @TableField("instance_id")
    private Long instanceId;

    /** 所属区划ID，为空表示未划分 */
    @TableField("district_id")
    private Long districtId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
