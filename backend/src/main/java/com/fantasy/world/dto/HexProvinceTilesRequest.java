package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 行省成员变更请求：{ tiles: [{col,row}], mode: 'ADD' | 'REMOVE' }。
 * 仅用于更新地块归属，不携带地形/地貌/资源字段，避免覆盖地块属性。
 */
@Data
public class HexProvinceTilesRequest {

    /** ADD：划入目标行省；REMOVE：从目标行省移出 */
    private String mode;

    private List<HexTileUpdate> tiles = new ArrayList<>();
}
