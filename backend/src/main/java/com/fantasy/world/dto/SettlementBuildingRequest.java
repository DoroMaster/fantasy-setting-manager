package com.fantasy.world.dto;

import com.fantasy.world.entity.SettlementBuilding.CellRef;
import lombok.Data;

import java.util.List;

/**
 * 放置 / 更新建筑实例请求。cells 为该建筑占用的格子；
 * null = 不修改占格（更新时），空数组 = 清空占格。
 */
@Data
public class SettlementBuildingRequest {

    /** 建筑全局库ID */
    private Long buildingId;

    /** 地图展示名 */
    private String label;

    /** 标记颜色 */
    private String color;

    /** 标记符号 */
    private String icon;

    /** 备注 */
    private String note;

    /** 占用的格子 */
    private List<CellRef> cells;
}
