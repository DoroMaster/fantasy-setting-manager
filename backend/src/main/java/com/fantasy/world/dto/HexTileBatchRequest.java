package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 地块批量更新请求。单次最多 300 个地块。
 */
@Data
public class HexTileBatchRequest {

    private List<HexTileUpdate> tiles = new ArrayList<>();
}
