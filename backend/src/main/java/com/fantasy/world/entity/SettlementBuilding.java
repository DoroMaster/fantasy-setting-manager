package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定居点地图上放置的一座建筑实例。关联建筑全局库（t_building），
 * 但可覆盖名称 / 颜色 / 符号用于地图展示。占多格通过格子的 instance_id 实现。
 */
@Data
@TableName("t_settlement_building")
public class SettlementBuilding {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("map_id")
    private Long mapId;

    /** 建筑全局库ID */
    @TableField("building_id")
    private Long buildingId;

    /** 地图展示名（为空则回退全局建筑名） */
    private String label;

    /** 标记颜色 #RRGGBB */
    private String color;

    /** 标记符号 */
    private String icon;

    /** 备注 */
    private String note;

    @TableField("sort_order")
    private Integer sortOrder;

    /** 接口下发：全局建筑名 */
    @TableField(exist = false)
    private String buildingName;

    /** 接口下发：全局建筑类别 */
    @TableField(exist = false)
    private String buildingCategory;

    /** 接口下发：占用的格子 [{col,row}] */
    @TableField(exist = false)
    private List<CellRef> cells;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** 格子坐标 DTO */
    @Data
    public static class CellRef {
        private Integer col;
        private Integer row;

        public CellRef() {}

        public CellRef(Integer col, Integer row) {
            this.col = col;
            this.row = row;
        }
    }
}
