package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 六边形地块：至多一种地形、至多一种地貌、多种资源。
 *
 * <p>resources 以 JSON 数组字符串存储，例如 ["IRON_ORE","GOLD"]；
 * 兼容规则由 t_hex_catalog 定义，服务端在写入前强制校验。</p>
 *
 * <p>riverEdges 为 6 位边掩码，bit 0..5 对应右上、右、右下、左下、左、左上六条边，
 * 与 worldMapGeometry.neighborsOf 的顺序一致；相邻地块共享边时两侧位需互为反向边。</p>
 */
@Data
@TableName("t_hex_tile")
public class HexTile {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long worldId;

    /** 列坐标（odd-r 偏移） */
    @TableField("col_no")
    private Integer col;

    /** 行坐标；字段名避开 SQL 关键字 ROW，对外仍序列化为 row */
    @JsonProperty("row")
    @TableField("row_no")
    private Integer rowNo;

    /** 地形代码 */
    private String terrain;

    /** 地貌代码，可为空 */
    private String landform;

    /** 资源代码 JSON 数组字符串 */
    private String resources;

    /** 地标代码，可为空；一个地块至多一个地标 */
    private String landmark;

    /** 河流边掩码（0..63），每条边对应一个 bit */
    @TableField("river_edges")
    private Integer riverEdges;

    /** 所属行省，可为空表示未划分 */
    @TableField("province_id")
    private Long provinceId;

    /** 所属定居点，可为空表示未设置；与行省归属相互独立 */
    @TableField("settlement_id")
    private Long settlementId;

    /** 备注 */
    private String note;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
