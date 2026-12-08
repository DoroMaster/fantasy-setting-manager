package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 定居点成员变更请求：{ tiles: [{col,row}], mode: 'ADD' | 'REMOVE' }。
 * 仅用于更新地块归属，不携带地形/地貌/资源字段，避免覆盖地块属性。
 */
@Data
public class HexSettlementTilesRequest {

    /** ADD：划入目标定居点；REMOVE：从目标定居点移出 */
    private String mode;

    private List<HexTileUpdate> tiles = new ArrayList<>();
}
