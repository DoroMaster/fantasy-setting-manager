package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fantasy.world.dto.HexCatalogItemRequest;
import com.fantasy.world.entity.HexCatalogItem;
import com.fantasy.world.entity.HexCatalogSlot;
import com.fantasy.world.entity.HexTile;
import com.fantasy.world.entity.HexWorld;
import com.fantasy.world.mapper.HexCatalogMapper;
import com.fantasy.world.mapper.HexCatalogSlotMapper;
import com.fantasy.world.mapper.HexTileMapper;
import com.fantasy.world.mapper.HexWorldMapper;
import com.fantasy.world.service.HexCatalogService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 世界地图目录实现。
 *
 * <p>首次启动用 classpath 下的 hex-catalog.json 灌库，之后以 t_hex_catalog 为唯一数据源。
 * 所有目录变更都会重建对外的 JsonNode，世界服务随后同步校验缓存。</p>
 */
@Service
@RequiredArgsConstructor
public class HexCatalogServiceImpl implements HexCatalogService {

    private static final String TERRAIN = "TERRAIN";
    private static final String LANDFORM = "LANDFORM";
    private static final String RESOURCE = "RESOURCE";
    private static final String LANDMARK = "LANDMARK";
    private static final List<String> ALL_KINDS = List.of(TERRAIN, LANDFORM, RESOURCE, LANDMARK);
    private static final String SURFACE = "SURFACE";
    private static final String UNDERGROUND = "UNDERGROUND";
    private static final String BOTH = "BOTH";
    /** 前端用 Uint32 位掩码保存每格资源，留出符号位后最多 31 种 */
    private static final int MAX_RESOURCES = 31;
    private static final int BATCH_LIMIT = 300;
    private static final Pattern CODE = Pattern.compile("^[A-Z][A-Z0-9_]{1,63}$");
    private static final Pattern COLOR = Pattern.compile("^#[0-9a-fA-F]{6}$");
    private static final Map<String, String> SEED_KEYS = Map.of(
            "terrains", TERRAIN, "landforms", LANDFORM, "resources", RESOURCE, "landmarks", LANDMARK);

    private final HexCatalogMapper catalogMapper;
    private final HexCatalogSlotMapper slotMapper;
    private final HexTileMapper tileMapper;
    private final HexWorldMapper worldMapper;
    private final ObjectMapper objectMapper;

    private volatile JsonNode catalog;

    @PostConstruct
    public synchronized void init() {
        try {
            JsonNode seed;
            try (InputStream in = new ClassPathResource("hex-catalog.json").getInputStream()) {
                seed = objectMapper.readTree(in);
            }
            if (catalogMapper.selectCount(null) == 0L) {
                seedCatalog(seed);
            }
            ensureSlots();
            ensureSlotWatermark();
            catalog = buildCatalog();
        } catch (Exception e) {
            throw new IllegalStateException("初始化世界地图目录失败", e);
        }
    }

    private void seedCatalog(JsonNode seed) {
        int sort = 1;
        for (Map.Entry<String, String> entry : SEED_KEYS.entrySet()) {
            JsonNode array = seed.path(entry.getKey());
            int slot = 0;
            for (JsonNode node : array) {
                HexCatalogItem item = new HexCatalogItem();
                item.setKind(entry.getValue());
                item.setCode(node.path("code").asText());
                item.setLabel(node.path("label").asText());
                item.setColor(node.path("color").textValue());
                JsonNode allowed = node.path("allowedTerrains");
                item.setAllowedTerrains(allowed.isArray() ? allowed.toString() : null);
                item.setDescription(node.path("description").textValue());
                int slotValue = node.hasNonNull("slot") ? node.path("slot").asInt() : slot;
                item.setSlot(slotValue);
                slot = Math.max(slot, slotValue + 1);
                item.setSymbol(node.path("symbol").textValue());
                item.setShowOnMap(!node.hasNonNull("showOnMap") || node.path("showOnMap").asBoolean());
                item.setLayer(normalizeLayer(entry.getValue(), node.path("layer").textValue()));
                item.setPortal(LANDMARK.equals(entry.getValue()) && node.path("portal").asBoolean(false));
                item.setSortOrder(sort++);
                catalogMapper.insert(item);
            }
        }
    }

    /** 迁移前的历史行没有 slot，按原目录顺序补齐；新行不会再复用这些槽位 */
    private void ensureSlots() {
        for (String kind : ALL_KINDS) {
            List<HexCatalogItem> items = catalogMapper.selectList(Wrappers.lambdaQuery(HexCatalogItem.class)
                    .eq(HexCatalogItem::getKind, kind)
                    .orderByAsc(HexCatalogItem::getSortOrder)
                    .orderByAsc(HexCatalogItem::getId));
            int slot = 0;
            for (HexCatalogItem item : items) {
                if (item.getSlot() == null) {
                    item.setSlot(slot);
                    catalogMapper.updateById(item);
                }
                slot = Math.max(slot, item.getSlot() + 1);
            }
        }
    }

    /** 水位表缺失时按当前最大槽位初始化；已有水位只增不减 */
    private void ensureSlotWatermark() {
        for (String kind : ALL_KINDS) {
            HexCatalogSlot row = slotMapper.selectById(kind);
            int max = -1;
            for (HexCatalogItem item : catalogMapper.selectList(Wrappers.lambdaQuery(HexCatalogItem.class)
                    .eq(HexCatalogItem::getKind, kind))) {
                if (item.getSlot() != null) max = Math.max(max, item.getSlot());
            }
            if (row == null) {
                row = new HexCatalogSlot();
                row.setKind(kind);
                row.setNextSlot(max + 1);
                slotMapper.insert(row);
            } else if (row.getNextSlot() == null || row.getNextSlot() <= max) {
                row.setNextSlot(max + 1);
                slotMapper.updateById(row);
            }
        }
    }

    private JsonNode buildCatalog() {
        List<HexCatalogItem> items = catalogMapper.selectList(Wrappers.lambdaQuery(HexCatalogItem.class)
                .orderByAsc(HexCatalogItem::getSortOrder)
                .orderByAsc(HexCatalogItem::getId));
        ObjectNode root = objectMapper.createObjectNode();
        ArrayNode terrains = root.putArray("terrains");
        ArrayNode landforms = root.putArray("landforms");
        ArrayNode resources = root.putArray("resources");
        ArrayNode landmarks = root.putArray("landmarks");
        for (HexCatalogItem item : items) {
            ObjectNode node;
            if (TERRAIN.equals(item.getKind())) {
                node = terrains.addObject();
            } else if (LANDFORM.equals(item.getKind())) {
                node = landforms.addObject();
            } else if (RESOURCE.equals(item.getKind())) {
                node = resources.addObject();
            } else if (LANDMARK.equals(item.getKind())) {
                node = landmarks.addObject();
            } else {
                continue;
            }
            node.put("code", item.getCode());
            node.put("label", item.getLabel());
            if (StringUtils.hasText(item.getColor())) node.put("color", item.getColor());
            if (StringUtils.hasText(item.getAllowedTerrains())) {
                node.set("allowedTerrains", readTreeSilently(item.getAllowedTerrains()));
            }
            if (StringUtils.hasText(item.getDescription())) node.put("description", item.getDescription());
            node.put("slot", item.getSlot() == null ? 0 : item.getSlot());
            if (StringUtils.hasText(item.getSymbol())) node.put("symbol", item.getSymbol());
            node.put("showOnMap", !Boolean.FALSE.equals(item.getShowOnMap()));
            node.put("layer", normalizeLayer(item.getKind(), item.getLayer()));
            if (LANDMARK.equals(item.getKind())) node.put("portal", Boolean.TRUE.equals(item.getPortal()));
        }
        return root;
    }

    private JsonNode readTreeSilently(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            return objectMapper.createArrayNode();
        }
    }

    @Override
    public JsonNode getCatalog() {
        return catalog;
    }

    @Override
    public synchronized HexCatalogItem create(String kind, HexCatalogItemRequest request) {
        String k = normalizeKind(kind);
        if (request == null) throw new IllegalArgumentException("目录内容不能为空");
        String code = normalizeCode(request.getCode());
        long sameCode = catalogMapper.selectCount(Wrappers.lambdaQuery(HexCatalogItem.class)
                .eq(HexCatalogItem::getKind, k).eq(HexCatalogItem::getCode, code));
        if (sameCode > 0) throw new IllegalArgumentException("代码已存在：" + code);
        if (RESOURCE.equals(k) && countKind(k) >= MAX_RESOURCES) {
            throw new IllegalArgumentException("资源最多支持 " + MAX_RESOURCES + " 种");
        }

        String layer = normalizeLayer(k, request.getLayer());
        HexCatalogItem item = new HexCatalogItem();
        item.setKind(k);
        item.setCode(code);
        item.setLabel(requireLabel(request.getLabel()));
        item.setColor(requireColor(k, request.getColor()));
        item.setAllowedTerrains(validateAllowed(k, layer, request.getAllowedTerrains()));
        item.setDescription(cleanDescription(request.getDescription()));
        int slot = peekSlot(k);
        if (RESOURCE.equals(k) && slot >= MAX_RESOURCES) {
            throw new IllegalArgumentException("资源槽位已用尽（最多 " + MAX_RESOURCES + " 种，删除后槽位不会复用）");
        }
        consumeSlot(k, slot);
        item.setSlot(slot);
        item.setSymbol(cleanSymbol(request.getSymbol()));
        item.setShowOnMap(!Boolean.FALSE.equals(request.getShowOnMap()));
        item.setLayer(layer);
        item.setPortal(LANDMARK.equals(k) && Boolean.TRUE.equals(request.getPortal()));
        item.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : nextSort(k));
        catalogMapper.insert(item);
        catalog = buildCatalog();
        return item;
    }

    @Override
    public synchronized HexCatalogItem update(String kind, String code, HexCatalogItemRequest request) {
        String k = normalizeKind(kind);
        String targetCode = normalizeCode(code);
        HexCatalogItem item = catalogMapper.selectOne(Wrappers.lambdaQuery(HexCatalogItem.class)
                .eq(HexCatalogItem::getKind, k).eq(HexCatalogItem::getCode, targetCode));
        if (item == null) throw new IllegalArgumentException("目录项不存在：" + targetCode);
        if (request == null) throw new IllegalArgumentException("目录内容不能为空");

        String layer = normalizeLayer(k, request.getLayer() != null ? request.getLayer() : item.getLayer());
        checkTerrainLayerUsage(item, layer);
        Set<String> oldAllowed = parseAllowed(item.getAllowedTerrains());
        String allowedJson = validateAllowed(k, layer, request.getAllowedTerrains());
        Set<String> newAllowed = parseAllowed(allowedJson);
        Set<String> removed = new LinkedHashSet<>(oldAllowed);
        removed.removeAll(newAllowed);

        item.setLabel(requireLabel(request.getLabel()));
        item.setColor(requireColor(k, request.getColor()));
        item.setAllowedTerrains(allowedJson);
        item.setDescription(cleanDescription(request.getDescription()));
        item.setSymbol(cleanSymbol(request.getSymbol()));
        item.setShowOnMap(!Boolean.FALSE.equals(request.getShowOnMap()));
        item.setLayer(layer);
        item.setPortal(LANDMARK.equals(k) && Boolean.TRUE.equals(request.getPortal()));
        if (request.getSortOrder() != null) item.setSortOrder(request.getSortOrder());

        // 层级收窄时，新层级不允许使用的历史地块标记也要清掉
        if (SURFACE.equals(layer) || UNDERGROUND.equals(layer)) {
            Set<String> incompatible = new HashSet<>();
            String other = SURFACE.equals(layer) ? UNDERGROUND : SURFACE;
            for (JsonNode node : catalog.path("terrains")) {
                if (other.equals(node.path("layer").asText())) incompatible.add(node.path("code").asText());
            }
            removed.addAll(incompatible);
        }
        if (!removed.isEmpty() && !TERRAIN.equals(k)) {
            cleanTiles(k, targetCode, removed);
        }
        catalogMapper.updateById(item);
        catalog = buildCatalog();
        return item;
    }

    /** 地形换层时，若另一层仍有地块使用它则拒绝，避免出现无法校验的历史地块 */
    private void checkTerrainLayerUsage(HexCatalogItem item, String newLayer) {
        if (!TERRAIN.equals(item.getKind())) return;
        String oldLayer = normalizeLayer(TERRAIN, item.getLayer());
        if (oldLayer.equals(newLayer)) return;
        List<Long> otherWorlds = worldMapper.selectList(Wrappers.lambdaQuery(HexWorld.class)
                .eq(HexWorld::getLayer, newLayer.equals(SURFACE) ? UNDERGROUND : SURFACE))
                .stream().map(HexWorld::getId).toList();
        if (otherWorlds.isEmpty()) return;
        long used = tileMapper.selectCount(Wrappers.lambdaQuery(HexTile.class)
                .in(HexTile::getWorldId, otherWorlds)
                .eq(HexTile::getTerrain, item.getCode()));
        if (used > 0) {
            throw new IllegalArgumentException("地形 " + item.getCode() + " 在另一层级仍有 " + used
                    + " 个地块使用，不能修改层级");
        }
    }

    /** 兼容地形收窄时，把已经失效的地貌 / 资源标记从历史地块上清掉 */
    private void cleanTiles(String kind, String code, Set<String> removedTerrains) {
        List<HexTile> tiles = tileMapper.selectList(null);
        List<HexTile> changed = new ArrayList<>();
        for (HexTile tile : tiles) {
            if (tile.getTerrain() == null || !removedTerrains.contains(tile.getTerrain())) continue;
            boolean dirty = false;
            if (LANDFORM.equals(kind) && code.equals(tile.getLandform())) {
                tile.setLandform(null);
                dirty = true;
            } else if (LANDMARK.equals(kind) && code.equals(tile.getLandmark())) {
                tile.setLandmark(null);
                dirty = true;
            } else if (RESOURCE.equals(kind) && StringUtils.hasText(tile.getResources())) {
                try {
                    List<String> resources = objectMapper.readValue(tile.getResources(), new TypeReference<>() {});
                    if (resources.remove(code)) {
                        tile.setResources(objectMapper.writeValueAsString(resources));
                        dirty = true;
                    }
                } catch (Exception ignored) {
                    // 脏数据保持原样，避免目录编辑误伤其他字段
                }
            }
            if (dirty) changed.add(tile);
        }
        for (int from = 0; from < changed.size(); from += BATCH_LIMIT) {
            tileMapper.upsertBatch(changed.subList(from, Math.min(from + BATCH_LIMIT, changed.size())));
        }
    }

    @Override
    public synchronized Map<String, Object> delete(String kind, String code, String replacement) {
        String k = normalizeKind(kind);
        String target = normalizeCode(code);
        HexCatalogItem item = catalogMapper.selectOne(Wrappers.lambdaQuery(HexCatalogItem.class)
                .eq(HexCatalogItem::getKind, k).eq(HexCatalogItem::getCode, target));
        if (item == null) throw new IllegalArgumentException("目录项不存在：" + target);

        String replacementCode = null;
        if (TERRAIN.equals(k)) {
            long used = tileMapper.selectCount(Wrappers.lambdaQuery(HexTile.class)
                    .eq(HexTile::getTerrain, target));
            if (used > 0) {
                if (!StringUtils.hasText(replacement)) {
                    throw new IllegalArgumentException("地形 " + target + " 正被 " + used
                            + " 个地块使用，请选择替换地形后再删除");
                }
                replacementCode = normalizeCode(replacement);
                if (replacementCode.equals(target)) throw new IllegalArgumentException("替换地形不能等于被删地形");
                long exists = catalogMapper.selectCount(Wrappers.lambdaQuery(HexCatalogItem.class)
                        .eq(HexCatalogItem::getKind, TERRAIN).eq(HexCatalogItem::getCode, replacementCode));
                if (exists == 0) throw new IllegalArgumentException("替换地形不存在：" + replacementCode);
            }
        }

        int cleaned = 0;
        int references = 0;
        if (TERRAIN.equals(k)) {
            if (replacementCode != null) cleaned += reassignTerrain(target, replacementCode);
            references += removeTerrainReferences(target, replacementCode);
        } else if (LANDFORM.equals(k)) {
            cleaned += clearLandform(target);
        } else if (LANDMARK.equals(k)) {
            cleaned += clearLandmark(target);
        } else {
            cleaned += clearResource(target);
        }
        catalogMapper.deleteById(item.getId());
        catalog = buildCatalog();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deleted", target);
        result.put("cleanedTiles", cleaned);
        result.put("referencesUpdated", references);
        return result;
    }

    /** 地形删除前把历史地块迁移到替换地形，并顺带清掉新地形上不合法的地貌与资源 */
    private int reassignTerrain(String from, String to) {
        List<HexTile> tiles = tileMapper.selectList(Wrappers.lambdaQuery(HexTile.class)
                .eq(HexTile::getTerrain, from));
        Map<String, Set<String>> landformAllowed = allowedByKind(LANDFORM, to);
        Map<String, Set<String>> resourceAllowed = allowedByKind(RESOURCE, to);
        List<HexTile> changed = new ArrayList<>();
        for (HexTile tile : tiles) {
            tile.setTerrain(to);
            if (StringUtils.hasText(tile.getLandform())
                    && !landformAllowed.getOrDefault(tile.getLandform(), Set.of()).contains(to)) {
                tile.setLandform(null);
            }
            if (StringUtils.hasText(tile.getResources())) {
                try {
                    List<String> resources = objectMapper.readValue(tile.getResources(), new TypeReference<>() {});
                    boolean dirty = resources.removeIf(code -> !resourceAllowed.getOrDefault(code, Set.of()).contains(to));
                    if (dirty) tile.setResources(objectMapper.writeValueAsString(resources));
                } catch (Exception ignored) {
                    // 脏数据保持原样
                }
            }
            changed.add(tile);
        }
        for (int i = 0; i < changed.size(); i += BATCH_LIMIT) {
            tileMapper.upsertBatch(changed.subList(i, Math.min(i + BATCH_LIMIT, changed.size())));
        }
        return changed.size();
    }

    private Map<String, Set<String>> allowedByKind(String kind, String fallbackTerrain) {
        Map<String, Set<String>> result = new LinkedHashMap<>();
        for (HexCatalogItem item : catalogMapper.selectList(Wrappers.lambdaQuery(HexCatalogItem.class)
                .eq(HexCatalogItem::getKind, kind))) {
            Set<String> allowed = parseAllowed(item.getAllowedTerrains());
            if (allowed.isEmpty()) allowed.add(fallbackTerrain);
            result.put(item.getCode(), allowed);
        }
        return result;
    }

    private int clearLandform(String code) {
        List<HexTile> tiles = tileMapper.selectList(Wrappers.lambdaQuery(HexTile.class)
                .eq(HexTile::getLandform, code));
        tiles.forEach(tile -> tile.setLandform(null));
        for (int i = 0; i < tiles.size(); i += BATCH_LIMIT) {
            tileMapper.upsertBatch(tiles.subList(i, Math.min(i + BATCH_LIMIT, tiles.size())));
        }
        return tiles.size();
    }

    private int clearLandmark(String code) {
        List<HexTile> tiles = tileMapper.selectList(Wrappers.lambdaQuery(HexTile.class)
                .eq(HexTile::getLandmark, code));
        tiles.forEach(tile -> tile.setLandmark(null));
        for (int i = 0; i < tiles.size(); i += BATCH_LIMIT) {
            tileMapper.upsertBatch(tiles.subList(i, Math.min(i + BATCH_LIMIT, tiles.size())));
        }
        return tiles.size();
    }

    private int clearResource(String code) {
        List<HexTile> changed = new ArrayList<>();
        for (HexTile tile : tileMapper.selectList(null)) {
            if (!StringUtils.hasText(tile.getResources())) continue;
            try {
                List<String> resources = objectMapper.readValue(tile.getResources(), new TypeReference<>() {});
                if (resources.remove(code)) {
                    tile.setResources(objectMapper.writeValueAsString(resources));
                    changed.add(tile);
                }
            } catch (Exception ignored) {
                // 脏数据保持原样
            }
        }
        for (int i = 0; i < changed.size(); i += BATCH_LIMIT) {
            tileMapper.upsertBatch(changed.subList(i, Math.min(i + BATCH_LIMIT, changed.size())));
        }
        return changed.size();
    }

    /** 删除地形时同步修正地貌/资源的适用地形列表，避免兼容矩阵指向不存在的代码 */
    private int removeTerrainReferences(String removed, String replacement) {
        String fallback = replacement;
        if (!StringUtils.hasText(fallback)) {
            for (HexCatalogItem item : catalogMapper.selectList(Wrappers.lambdaQuery(HexCatalogItem.class)
                    .eq(HexCatalogItem::getKind, TERRAIN)
                    .orderByAsc(HexCatalogItem::getSortOrder).orderByAsc(HexCatalogItem::getId))) {
                if (!removed.equals(item.getCode())) {
                    fallback = item.getCode();
                    break;
                }
            }
        }
        int updated = 0;
        List<HexCatalogItem> related = catalogMapper.selectList(Wrappers.lambdaQuery(HexCatalogItem.class)
                .in(HexCatalogItem::getKind, List.of(LANDFORM, RESOURCE, LANDMARK)));
        for (HexCatalogItem item : related) {
            Set<String> allowed = parseAllowed(item.getAllowedTerrains());
            if (!allowed.remove(removed)) continue;
            if (allowed.isEmpty() && StringUtils.hasText(fallback)) {
                // 新地形必须与该目录项的层级一致，避免地下地貌指向地表地形
                String layer = normalizeLayer(item.getKind(), item.getLayer());
                String layerFallback = fallback;
                if (!BOTH.equals(layer) && !layer.equals(layerOfTerrain(fallback))) {
                    layerFallback = firstTerrainOfLayer(layer, removed);
                }
                if (StringUtils.hasText(layerFallback)) allowed.add(layerFallback);
            }
            try {
                item.setAllowedTerrains(objectMapper.writeValueAsString(new LinkedHashSet<>(allowed)));
                catalogMapper.updateById(item);
                updated++;
            } catch (Exception e) {
                throw new IllegalStateException("修正兼容地形失败", e);
            }
        }
        return updated;
    }

    private String layerOfTerrain(String terrainCode) {
        for (JsonNode node : catalog.path("terrains")) {
            if (terrainCode.equals(node.path("code").asText())) return node.path("layer").asText();
        }
        return SURFACE;
    }

    private String firstTerrainOfLayer(String layer, String excluded) {
        for (JsonNode node : catalog.path("terrains")) {
            String code = node.path("code").asText();
            if (!code.equals(excluded) && layer.equals(node.path("layer").asText())) return code;
        }
        return null;
    }

    private long countKind(String kind) {
        return catalogMapper.selectCount(Wrappers.lambdaQuery(HexCatalogItem.class)
                .eq(HexCatalogItem::getKind, kind));
    }

    private int nextSort(String kind) {
        int max = 0;
        for (HexCatalogItem item : catalogMapper.selectList(Wrappers.lambdaQuery(HexCatalogItem.class)
                .eq(HexCatalogItem::getKind, kind))) {
            if (item.getSortOrder() != null) max = Math.max(max, item.getSortOrder());
        }
        return max + 1;
    }

    private int peekSlot(String kind) {
        HexCatalogSlot row = slotMapper.selectById(kind);
        return row == null || row.getNextSlot() == null ? 0 : row.getNextSlot();
    }

    private void consumeSlot(String kind, int used) {
        HexCatalogSlot row = slotMapper.selectById(kind);
        if (row == null) {
            row = new HexCatalogSlot();
            row.setKind(kind);
        }
        row.setNextSlot(used + 1);
        if (slotMapper.selectById(kind) == null) {
            slotMapper.insert(row);
        } else {
            slotMapper.updateById(row);
        }
    }

    private String cleanSymbol(String symbol) {
        if (!StringUtils.hasText(symbol)) return null;
        String value = symbol.trim();
        if (value.length() > 4) throw new IllegalArgumentException("地图符号最多 4 个字符");
        return value;
    }

    private String normalizeKind(String kind) {
        if (!StringUtils.hasText(kind)) throw new IllegalArgumentException("目录类型不能为空");
        String k = kind.trim().toUpperCase(Locale.ROOT);
        if (!ALL_KINDS.contains(k)) {
            throw new IllegalArgumentException("不支持的目录类型：" + kind);
        }
        return k;
    }

    /** 层级规范化：地形只能归属单一层级，其他目录可双层级通用 */
    private String normalizeLayer(String kind, String value) {
        String layer = StringUtils.hasText(value) ? value.trim().toUpperCase(Locale.ROOT) : SURFACE;
        if (!SURFACE.equals(layer) && !UNDERGROUND.equals(layer) && !BOTH.equals(layer)) {
            throw new IllegalArgumentException("不支持的世界层级：" + value);
        }
        if (TERRAIN.equals(kind) && BOTH.equals(layer)) {
            throw new IllegalArgumentException("地形只能属于地表或地下其中一层");
        }
        return layer;
    }

    private String normalizeCode(String code) {
        if (!StringUtils.hasText(code)) throw new IllegalArgumentException("代码不能为空");
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (!CODE.matcher(normalized).matches()) {
            throw new IllegalArgumentException("代码需为 2-64 位大写字母、数字或下划线，且以字母开头");
        }
        return normalized;
    }

    private String requireLabel(String label) {
        if (!StringUtils.hasText(label)) throw new IllegalArgumentException("显示名称不能为空");
        String value = label.trim();
        if (value.length() > 50) throw new IllegalArgumentException("显示名称不能超过 50 个字符");
        return value;
    }

    private String requireColor(String kind, String color) {
        if (!StringUtils.hasText(color)) {
            if (TERRAIN.equals(kind) || RESOURCE.equals(kind) || LANDMARK.equals(kind)) {
                throw new IllegalArgumentException("地形、资源与地标必须填写颜色");
            }
            return null;
        }
        String value = color.trim();
        if (!COLOR.matcher(value).matches()) throw new IllegalArgumentException("颜色格式应为 #RRGGBB");
        return value;
    }

    private String validateAllowed(String kind, String layer, List<String> allowedTerrains) {
        if (TERRAIN.equals(kind)) return null;
        if (allowedTerrains == null || allowedTerrains.isEmpty()) {
            throw new IllegalArgumentException("请至少选择一种允许的地形");
        }
        Set<String> valid = new HashSet<>();
        for (JsonNode node : catalog.path("terrains")) {
            String code = node.path("code").asText();
            String terrainLayer = normalizeLayer(TERRAIN, node.path("layer").textValue());
            if (BOTH.equals(layer) || layer.equals(terrainLayer)) valid.add(code);
        }
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String code : allowedTerrains) {
            if (!StringUtils.hasText(code)) continue;
            String normalized = code.trim().toUpperCase(Locale.ROOT);
            if (!valid.contains(normalized)) throw new IllegalArgumentException("未知的地形代码：" + code);
            result.add(normalized);
        }
        if (result.isEmpty()) throw new IllegalArgumentException("请至少选择一种允许的地形");
        try {
            return objectMapper.writeValueAsString(result);
        } catch (Exception e) {
            throw new IllegalStateException("序列化允许地形失败", e);
        }
    }

    private Set<String> parseAllowed(String json) {
        Set<String> result = new HashSet<>();
        if (!StringUtils.hasText(json)) return result;
        try {
            for (String code : objectMapper.readValue(json, new TypeReference<List<String>>() {})) {
                if (StringUtils.hasText(code)) result.add(code.trim().toUpperCase(Locale.ROOT));
            }
        } catch (Exception ignored) {
            // 兼容历史脏数据
        }
        return result;
    }

    private String cleanDescription(String description) {
        if (!StringUtils.hasText(description)) return null;
        String value = description.trim();
        if (value.length() > 500) throw new IllegalArgumentException("说明不能超过 500 个字符");
        return value;
    }
}
