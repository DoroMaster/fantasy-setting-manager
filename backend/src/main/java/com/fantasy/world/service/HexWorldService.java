package com.fantasy.world.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fantasy.world.dto.HexGenerateRequest;
import com.fantasy.world.dto.HexTileBatchRequest;
import com.fantasy.world.entity.HexTile;
import com.fantasy.world.entity.HexWorld;

import java.util.List;
import java.util.Map;

/**
 * 六边形世界业务接口：世界、地块与目录。
 */
public interface HexWorldService {

    /** 地形/地貌/资源目录与兼容矩阵 */
    JsonNode getCatalog();

    /** 目录变更后刷新校验缓存 */
    void reloadCatalog();

    /** 全部世界 */
    List<HexWorld> listWorlds();

    /** 世界详情 */
    HexWorld getWorld(Long id);

    /** 新建世界（立即落库并生成初始网格） */
    HexWorld createWorld(HexWorld world);

    /** 更新世界信息 */
    HexWorld updateWorld(Long id, HexWorld input);

    /** 删除世界及全部地块；删除地表世界时连带删除其地下世界 */
    void deleteWorld(Long id);

    /** 为地表世界确保存在对应的地下世界（已存在则直接返回） */
    HexWorld ensureUnderground(Long surfaceWorldId);

    /** 地块列表；rowFrom/rowTo 为空时返回全部 */
    List<HexTile> getTiles(Long worldId, Integer rowFrom, Integer rowTo);

    /** 批量更新地块（兼容校验 + 事务 upsert） */
    int updateTiles(Long worldId, HexTileBatchRequest request);

    /** 按种子程序化生成整张世界 */
    int generate(Long worldId, HexGenerateRequest request);

    /** 地形/地貌/资源统计 */
    Map<String, Object> stats(Long worldId);
}
