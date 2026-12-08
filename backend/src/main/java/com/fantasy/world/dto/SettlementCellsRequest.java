package com.fantasy.world.dto;

import com.fantasy.world.entity.SettlementBuilding.CellRef;
import lombok.Data;

import java.util.List;

/** 批量更新格子：建筑归属、地形/地貌、区划归属。 */
@Data
public class SettlementCellsRequest {

    /** 建筑实例ID（ADD 时必填） */
    private Long instanceId;

    /** ADD 建筑 / REMOVE 建筑 / CLEAR 清空建筑 / TERRAIN / LANDFORM / DISTRICT_ADD / DISTRICT_REMOVE */
    private String mode;

    /** DISTRICT_ADD 模式：目标区划ID */
    private Long districtId;

    /** TERRAIN 模式：地形目录 code */
    private String terrain;

    /** LANDFORM 模式：地貌目录 code，空串表示清除地貌 */
    private String landform;

    /** 目标格子 */
    private List<CellRef> cells;
}
