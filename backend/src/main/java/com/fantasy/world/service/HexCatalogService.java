package com.fantasy.world.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fantasy.world.dto.HexCatalogItemRequest;
import com.fantasy.world.entity.HexCatalogItem;

import java.util.Map;

/**
 * 世界地图目录服务：地形 / 地貌 / 资源的可维护定义。
 */
public interface HexCatalogService {

    /** 当前生效目录，结构与 hex-catalog.json 一致 */
    JsonNode getCatalog();

    /** 新增目录项，code 创建后不可变 */
    HexCatalogItem create(String kind, HexCatalogItemRequest request);

    /** 编辑目录项内容；兼容地形收窄时会同步清理历史地块上的失效标记 */
    HexCatalogItem update(String kind, String code, HexCatalogItemRequest request);

    /**
     * 删除目录项。地貌 / 资源会清除历史地块上的对应标记；
     * 地形被地块使用时必须给出 replacement 地形代码，并同步修正其他目录项的兼容地形。
     *
     * @return deleted / cleanedTiles / referencesUpdated 统计
     */
    Map<String, Object> delete(String kind, String code, String replacement);
}
