package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 定居点地图区划：若干子格的逻辑编组，参照世界地图行省。
 * 区划只改变格子归属与展示着色，不改变地形、地貌、河流或建筑。
 */
@Data
@TableName("t_settlement_district")
public class SettlementDistrict {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("map_id")
    private Long mapId;

    /** 区划名称，同一地图内唯一 */
    private String name;

    /** 可选代号 */
    private String code;

    /** DISTRICT / CAPITAL / AUTONOMY / COLONY / FRONTIER */
    private String type;

    /** 画布着色与图例颜色，#RRGGBB */
    private String color;

    /** 说明 */
    private String description;

    @TableField("sort_order")
    private Integer sortOrder;

    /** 接口列表中的成员格数，非数据库列 */
    @TableField(exist = false)
    private Long cellCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
