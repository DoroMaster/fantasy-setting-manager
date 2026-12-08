package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.dto.HexGenerateRequest;
import com.fantasy.world.dto.HexTileBatchRequest;
import com.fantasy.world.dto.HexTileUpdate;
import com.fantasy.world.entity.HexTile;
import com.fantasy.world.entity.HexWorld;
import com.fantasy.world.mapper.HexProvinceMapper;
import com.fantasy.world.mapper.HexSettlementMapper;
import com.fantasy.world.mapper.HexTileMapper;
import com.fantasy.world.mapper.HexWorldMapper;
import com.fantasy.world.service.HexAutoLayoutService;
import com.fantasy.world.service.HexCatalogService;
import com.fantasy.world.service.HexWorldService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * 世界地图业务实现（底层为六边形网格）。
 *
 * <p>目录来自 HexCatalogService（t_hex_catalog，hex-catalog.json 仅作首次种子），
 * 是地形/地貌/资源兼容关系的唯一运行时数据源；所有写入都经过兼容校验，
 * 生成接口按种子确定性生成整张网格。</p>
 */
@Service
@RequiredArgsConstructor
public class HexWorldServiceImpl implements HexWorldService {

    private static final int MAX_COLS = 400;
    private static final int MAX_ROWS = 400;
    private static final int MAX_TILES = 200000;
    private static final int BATCH_LIMIT = 300;
    /** 海洋家族：原 OCEAN 拆分为海岸/深海/海沟/洋中脊，海域判定统一走这里 */
    private static final Set<String> OCEAN_TYPES = Set.of("COAST", "DEEP_SEA", "TRENCH", "MID_OCEAN_RIDGE");
    private static final String SURFACE = "SURFACE";
    private static final String UNDERGROUND = "UNDERGROUND";
    private static final String BOTH = "BOTH";
    private static final int[][] ODD_R_NEIGHBORS = {
            {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {0, 1}, {1, 1},
            {-1, -1}, {0, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}
    };

    private final HexWorldMapper worldMapper;
    private final HexTileMapper tileMapper;
    private final HexProvinceMapper provinceMapper;
    private final HexSettlementMapper settlementMapper;
    private final HexAutoLayoutService autoLayoutService;
    private final HexCatalogService catalogService;
    private final ObjectMapper objectMapper;

    private JsonNode catalog;
    private final Map<String, Set<String>> terrainCodesByLayer = new HashMap<>();
    private final Map<String, Set<String>> landformAllowed = new HashMap<>();
    private final Map<String, Set<String>> resourceAllowed = new HashMap<>();
    private final Map<String, Set<String>> landmarkAllowed = new HashMap<>();
    private final Map<String, String> landmarkLayers = new HashMap<>();
    private final Map<String, List<String>> landformsByTerrain = new HashMap<>();
    private final Map<String, List<String>> resourcesByTerrain = new HashMap<>();
    private final Map<String, Double> resourceWeights = new HashMap<>();

    @PostConstruct
    public void init() {
        resourceWeights.put("IRON_ORE", 0.10);
        resourceWeights.put("COAL", 0.07);
        resourceWeights.put("MITHRIL", 0.025);
        resourceWeights.put("CRYSTAL", 0.03);
        resourceWeights.put("GOLD", 0.035);
        resourceWeights.put("OBSIDIAN", 0.06);
        resourceWeights.put("SULFUR", 0.05);
        resourceWeights.put("TIMBER", 0.14);
        resourceWeights.put("MANDRAKE", 0.03);
        resourceWeights.put("HERBS", 0.05);
        resourceWeights.put("HORSE", 0.07);
        resourceWeights.put("FISH", 0.12);
        resourceWeights.put("SALT", 0.05);
        resourceWeights.put("CORAL", 0.07);
        reloadCatalog();
    }

    /** 目录新增或编辑后刷新校验缓存，使笔刷与批量写入立即生效 */
    @Override
    public void reloadCatalog() {
        catalog = catalogService.getCatalog();
        terrainCodesByLayer.clear();
        landformAllowed.clear();
        resourceAllowed.clear();
        landmarkAllowed.clear();
        landmarkLayers.clear();
        landformsByTerrain.clear();
        resourcesByTerrain.clear();
        for (JsonNode node : catalog.path("terrains")) {
            String layer = node.path("layer").asText(SURFACE);
            terrainCodesByLayer.computeIfAbsent(layer, k -> new HashSet<>()).add(node.path("code").asText());
        }
        for (JsonNode node : catalog.path("landforms")) {
            String code = node.path("code").asText();
            Set<String> allowed = readAllowed(node);
            landformAllowed.put(code, allowed);
            allowed.forEach(t -> landformsByTerrain.computeIfAbsent(t, k -> new ArrayList<>()).add(code));
        }
        for (JsonNode node : catalog.path("resources")) {
            String code = node.path("code").asText();
            Set<String> allowed = readAllowed(node);
            resourceAllowed.put(code, allowed);
            allowed.forEach(t -> resourcesByTerrain.computeIfAbsent(t, k -> new ArrayList<>()).add(code));
        }
        for (JsonNode node : catalog.path("landmarks")) {
            String code = node.path("code").asText();
            landmarkAllowed.put(code, readAllowed(node));
            landmarkLayers.put(code, node.path("layer").asText(SURFACE));
        }
    }

    private Set<String> readAllowed(JsonNode node) {
        Set<String> result = new HashSet<>();
        JsonNode array = node.path("allowedTerrains");
        if (array.isArray()) {
            for (JsonNode item : array) result.add(item.asText());
        }
        return result;
    }

    @Override
    public JsonNode getCatalog() {
        return catalogService.getCatalog();
    }

    @Override
    public List<HexWorld> listWorlds() {
        return worldMapper.selectList(Wrappers.lambdaQuery(HexWorld.class)
                .orderByAsc(HexWorld::getSortOrder)
                .orderByAsc(HexWorld::getId));
    }

    @Override
    public HexWorld getWorld(Long id) {
        return requireWorld(id);
    }

    @Override
    @Transactional
    public HexWorld createWorld(HexWorld input) {
        HexWorld world = new HexWorld();
        world.setName(StringUtils.hasText(input.getName()) ? input.getName().trim() : "未命名世界");
        world.setCols(checkDimension(input.getCols(), 60, "列数"));
        world.setRowCount(checkDimension(input.getRowCount(), 30, "行数"));
        checkArea(world.getCols(), world.getRowCount());
        world.setSeed(StringUtils.hasText(input.getSeed()) ? input.getSeed().trim() : UUID.randomUUID().toString());
        world.setDescription(input.getDescription());
        world.setLayer(SURFACE);
        world.setSurfaceWorldId(null);
        world.setSortOrder(input.getSortOrder() != null ? input.getSortOrder() : 0);
        worldMapper.insert(world);
        HexGenerateRequest request = new HexGenerateRequest();
        request.setCols(world.getCols());
        request.setRows(world.getRowCount());
        request.setSeed(world.getSeed());
        generate(world.getId(), request);
        return requireWorld(world.getId());
    }

    @Override
    @Transactional
    public HexWorld updateWorld(Long id, HexWorld input) {
        HexWorld existing = requireWorld(id);
        HexWorld patch = new HexWorld();
        patch.setId(id);
        if (input.getName() != null) {
            if (!StringUtils.hasText(input.getName())) throw new IllegalArgumentException("世界名称不能为空");
            patch.setName(input.getName().trim());
        }
        if (input.getDescription() != null) patch.setDescription(input.getDescription());
        if (input.getSeed() != null) patch.setSeed(input.getSeed());
        if (input.getSortOrder() != null) patch.setSortOrder(input.getSortOrder());
        if (input.getCols() != null || input.getRowCount() != null) {
            int cols = checkDimension(input.getCols() != null ? input.getCols() : existing.getCols(), null, "列数");
            int rows = checkDimension(input.getRowCount() != null ? input.getRowCount() : existing.getRowCount(), null, "行数");
            checkArea(cols, rows);
            patch.setCols(cols);
            patch.setRowCount(rows);
        }
        worldMapper.updateById(patch);
        return requireWorld(id);
    }

    @Override
    @Transactional
    public void deleteWorld(Long id) {
        HexWorld world = requireWorld(id);
        // 删除地表世界时连带删除其地下世界；单独删除地下世界不影响地表世界
        if (isSurface(world)) {
            for (HexWorld under : findUndergroundWorlds(id)) deleteWorldData(under.getId());
        }
        deleteWorldData(id);
    }

    private void deleteWorldData(Long id) {
        provinceMapper.delete(Wrappers.lambdaQuery(com.fantasy.world.entity.HexProvince.class)
                .eq(com.fantasy.world.entity.HexProvince::getWorldId, id));
        settlementMapper.delete(Wrappers.lambdaQuery(com.fantasy.world.entity.HexSettlement.class)
                .eq(com.fantasy.world.entity.HexSettlement::getWorldId, id));
        tileMapper.delete(Wrappers.lambdaQuery(HexTile.class).eq(HexTile::getWorldId, id));
        worldMapper.deleteById(id);
    }

    @Override
    @Transactional
    public HexWorld ensureUnderground(Long surfaceWorldId) {
        HexWorld surface = requireWorld(surfaceWorldId);
        if (!isSurface(surface)) throw new IllegalArgumentException("只有地表世界可以创建地下世界");
        List<HexWorld> existing = findUndergroundWorlds(surfaceWorldId);
        if (!existing.isEmpty()) return existing.get(0);
        return createUndergroundWorld(surface, surface.getCols(), surface.getRowCount(),
                undergroundSeed(surface.getSeed()));
    }

    private List<HexWorld> findUndergroundWorlds(Long surfaceWorldId) {
        return worldMapper.selectList(Wrappers.lambdaQuery(HexWorld.class)
                .eq(HexWorld::getSurfaceWorldId, surfaceWorldId));
    }

    private boolean isSurface(HexWorld world) {
        return world.getSurfaceWorldId() == null && !UNDERGROUND.equals(world.getLayer());
    }

    private String worldLayer(HexWorld world) {
        return isSurface(world) ? SURFACE : UNDERGROUND;
    }

    private String undergroundSeed(String seed) {
        return (StringUtils.hasText(seed) ? seed.trim() : "world") + "::underground";
    }

    private HexWorld createUndergroundWorld(HexWorld surface, int cols, int rows, String seed) {
        HexWorld under = new HexWorld();
        under.setName(surface.getName() + "·地下世界");
        under.setCols(cols);
        under.setRowCount(rows);
        under.setSeed(seed);
        under.setDescription("由「" + surface.getName() + "」自动生成的地下世界");
        under.setLayer(UNDERGROUND);
        under.setSurfaceWorldId(surface.getId());
        under.setSortOrder(surface.getSortOrder() != null ? surface.getSortOrder() : 0);
        worldMapper.insert(under);
        regenerateTiles(under.getId(), cols, rows, seed, UNDERGROUND);
        return requireWorld(under.getId());
    }

    @Override
    public List<HexTile> getTiles(Long worldId, Integer rowFrom, Integer rowTo) {
        HexWorld world = requireWorld(worldId);
        return tileMapper.selectList(Wrappers.lambdaQuery(HexTile.class)
                .eq(HexTile::getWorldId, worldId)
                .ge(rowFrom != null, HexTile::getRowNo, rowFrom)
                .le(rowTo != null, HexTile::getRowNo, rowTo)
                .orderByAsc(HexTile::getRowNo)
                .orderByAsc(HexTile::getCol)
                .last("LIMIT " + (world.getCols() * world.getRowCount() + 10)));
    }

    @Override
    @Transactional
    public int updateTiles(Long worldId, HexTileBatchRequest request) {
        HexWorld world = requireWorld(worldId);
        if (request == null || request.getTiles() == null || request.getTiles().isEmpty()) {
            throw new IllegalArgumentException("批量更新不能为空");
        }
        if (request.getTiles().size() > BATCH_LIMIT) {
            throw new IllegalArgumentException("单次最多提交 " + BATCH_LIMIT + " 个地块");
        }
        List<HexTile> normalized = new ArrayList<>();
        for (HexTileUpdate tile : request.getTiles()) {
            normalized.add(normalizeTile(world, tile));
        }
        return tileMapper.upsertBatch(normalized);
    }

    @Override
    @Transactional
    public int generate(Long worldId, HexGenerateRequest request) {
        HexWorld world = requireWorld(worldId);
        int cols = checkDimension(request.getCols() != null ? request.getCols() : world.getCols(), null, "列数");
        int rows = checkDimension(request.getRows() != null ? request.getRows() : world.getRowCount(), null, "行数");
        checkArea(cols, rows);
        String seed = StringUtils.hasText(request.getSeed()) ? request.getSeed() : world.getSeed();
        long seedNum = seed == null ? 0 : seed.hashCode();
        String layer = worldLayer(world);

        int count = regenerateTiles(worldId, cols, rows, seed, layer);
        if (SURFACE.equals(layer)) {
            // 地表重新生成时，地下世界按派生种子同步重建，保证两界网格始终一一对应
            String underSeed = undergroundSeed(seed);
            List<HexWorld> underWorlds = findUndergroundWorlds(worldId);
            if (underWorlds.isEmpty()) {
                createUndergroundWorld(world, cols, rows, underSeed);
            } else {
                for (HexWorld under : underWorlds) {
                    regenerateTiles(under.getId(), cols, rows, underSeed, UNDERGROUND);
                }
            }
            if (Boolean.TRUE.equals(request.getAutoProvinces())) {
                autoLayoutService.generateProvinces(worldId, cols, rows, seedNum);
            }
            if (Boolean.TRUE.equals(request.getAutoSettlements())) {
                autoLayoutService.generateSettlements(worldId, cols, rows, seedNum);
            }
        }
        return count;
    }

    /** 清空并重建指定世界的网格；地表与地下共用入口，仅生成算法按 layer 分流 */
    private int regenerateTiles(Long worldId, int cols, int rows, String seed, String layer) {
        tileMapper.delete(Wrappers.lambdaQuery(HexTile.class).eq(HexTile::getWorldId, worldId));
        HexWorld patch = new HexWorld();
        patch.setId(worldId);
        patch.setCols(cols);
        patch.setRowCount(rows);
        patch.setSeed(seed);
        worldMapper.updateById(patch);
        List<HexTile> tiles = generateTiles(worldId, cols, rows, seed.hashCode(), layer);
        for (int from = 0; from < tiles.size(); from += BATCH_LIMIT) {
            tileMapper.upsertBatch(tiles.subList(from, Math.min(from + BATCH_LIMIT, tiles.size())));
        }
        return tiles.size();
    }

    @Override
    public Map<String, Object> stats(Long worldId) {
        requireWorld(worldId);
        Map<String, Long> terrain = new HashMap<>();
        Map<String, Long> landform = new HashMap<>();
        Map<String, Long> resource = new HashMap<>();
        Map<String, Long> landmark = new HashMap<>();
        long tileCount = 0;
        for (HexTile tile : getTiles(worldId, null, null)) {
            tileCount++;
            terrain.merge(tile.getTerrain(), 1L, Long::sum);
            if (StringUtils.hasText(tile.getLandform())) {
                landform.merge(tile.getLandform(), 1L, Long::sum);
            }
            if (StringUtils.hasText(tile.getLandmark())) {
                landmark.merge(tile.getLandmark(), 1L, Long::sum);
            }
            for (String code : parseResources(tile.getResources())) {
                resource.merge(code, 1L, Long::sum);
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("tileCount", tileCount);
        result.put("terrain", terrain);
        result.put("landform", landform);
        result.put("resource", resource);
        result.put("landmark", landmark);
        return result;
    }

    private HexWorld requireWorld(Long id) {
        HexWorld world = id == null ? null : worldMapper.selectById(id);
        if (world == null) throw new IllegalArgumentException("世界不存在：" + id);
        return world;
    }

    private int checkDimension(Integer value, Integer fallback, String label) {
        int v = value != null ? value : (fallback != null ? fallback : 1);
        if (v < 1 || v > MAX_COLS) throw new IllegalArgumentException(label + "必须在 1 ~ " + MAX_COLS + " 之间");
        return v;
    }

    private void checkArea(int cols, int rows) {
        if ((long) cols * rows > MAX_TILES) {
            throw new IllegalArgumentException("地块总数不能超过 " + MAX_TILES);
        }
    }

    private HexTile normalizeTile(HexWorld world, HexTileUpdate input) {
        if (input == null || input.getCol() == null || input.getRow() == null) {
            throw new IllegalArgumentException("地块缺少行列坐标");
        }
        if (input.getCol() < 0 || input.getCol() >= world.getCols()
                || input.getRow() < 0 || input.getRow() >= world.getRowCount()) {
            throw new IllegalArgumentException("地块坐标越界：(" + input.getCol() + "," + input.getRow() + ")");
        }
        String layer = worldLayer(world);
        String terrain = upper(input.getTerrain(), "地形");
        if (!terrainCodesByLayer.getOrDefault(layer, Collections.emptySet()).contains(terrain)) {
            throw new IllegalArgumentException("地形 " + terrain + " 不属于" + (UNDERGROUND.equals(layer) ? "地下" : "地表") + "世界");
        }

        String landmark = input.getLandmark() == null || input.getLandmark().isBlank()
                ? null : upper(input.getLandmark(), "地标");
        if (landmark != null) {
            String landmarkLayer = landmarkLayers.get(landmark);
            if (landmarkLayer == null) throw new IllegalArgumentException("不支持的地标：" + input.getLandmark());
            if (!BOTH.equals(landmarkLayer) && !layer.equals(landmarkLayer)) {
                throw new IllegalArgumentException("地标 " + landmark + " 不属于当前世界层级");
            }
            if (!landmarkAllowed.getOrDefault(landmark, Collections.emptySet()).contains(terrain)) {
                throw new IllegalArgumentException("地标 " + landmark + " 不能放置在地形 " + terrain + " 上");
            }
        }

        String landform = input.getLandform() == null || input.getLandform().isBlank()
                ? null : upper(input.getLandform(), "地貌");
        if (landform != null && !landformAllowed.getOrDefault(landform, Collections.emptySet()).contains(terrain)) {
            throw new IllegalArgumentException("地貌 " + landform + " 与地形 " + terrain + " 不匹配");
        }

        Set<String> codes = new LinkedHashSet<>();
        for (String code : input.getResources() == null ? Collections.<String>emptyList() : input.getResources()) {
            String normalized = upper(code, "资源");
            if (!resourceAllowed.getOrDefault(normalized, Collections.emptySet()).contains(terrain)) {
                throw new IllegalArgumentException("资源 " + normalized + " 与地形 " + terrain + " 不匹配");
            }
            codes.add(normalized);
        }

        int riverEdges = input.getRiverEdges() == null ? 0 : input.getRiverEdges();
        if (riverEdges < 0 || riverEdges > 63) {
            throw new IllegalArgumentException("河流边掩码超出范围：0..63");
        }
        HexTile tile = new HexTile();
        tile.setWorldId(world.getId());
        tile.setCol(input.getCol());
        tile.setRowNo(input.getRow());
        tile.setTerrain(terrain);
        tile.setLandform(landform);
        tile.setResources(codes.isEmpty() ? "[]" : "[\"" + String.join("\",\"", codes) + "\"]");
        tile.setLandmark(landmark);
        tile.setRiverEdges(riverEdges);
        tile.setNote(input.getNote());
        return tile;
    }

    private String upper(String value, String label) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(label + "不能为空");
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private List<String> parseResources(String json) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            JsonNode node = objectMapper.readTree(json);
            List<String> result = new ArrayList<>();
            if (node.isArray()) {
                for (JsonNode item : node) {
                    if (item.isTextual() && StringUtils.hasText(item.asText())) result.add(item.asText());
                }
            }
            return result;
        } catch (Exception e) {
            throw new IllegalArgumentException("资源 JSON 格式错误：" + json);
        }
    }

    /** 程序化生成入口：地表走海陆算法，地下走洞窟算法 */
    private List<HexTile> generateTiles(Long worldId, int cols, int rows, long seedNum, String layer) {
        return UNDERGROUND.equals(layer)
                ? generateUndergroundTiles(worldId, cols, rows, seedNum)
                : generateSurfaceTiles(worldId, cols, rows, seedNum);
    }

    /** 地下世界：以噪声划分洞窟、地道、裂谷、岩浆、地下湖、菌林与晶洞，地貌/资源仍按目录兼容矩阵分配。 */
    private List<HexTile> generateUndergroundTiles(Long worldId, int cols, int rows, long seedNum) {
        int n = cols * rows;
        Set<String> available = terrainCodesByLayer.getOrDefault(UNDERGROUND, Collections.emptySet());
        if (available.isEmpty()) throw new IllegalStateException("地下地形目录为空，无法生成地下世界");
        String cavern = terrain(available, "CAVERN");
        String tunnel = terrain(available, "TUNNEL");
        String chasm = terrain(available, "CHASM");
        String magma = terrain(available, "MAGMA");
        String lake = terrain(available, "SUBTERRANEAN_LAKE");
        String fungal = terrain(available, "FUNGAL_GROVE");
        String crystal = terrain(available, "CRYSTAL_CAVE");
        String mine = terrain(available, "MINE");
        String frozen = terrain(available, "FROZEN_CAVE");

        double[] cave = new double[n];
        double[] heat = new double[n];
        double[] damp = new double[n];
        double offset = (seedNum % 613) / 113.0;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int i = row * cols + col;
                double cx = col + 0.5 * (row & 1);
                cave[i] = 0.62 * fbm(cx * 0.038 + offset, row * 0.038, seedNum + 101, 4)
                        + 0.38 * fbm(cx * 0.095, row * 0.095 + offset, seedNum + 137, 3);
                heat[i] = fbm(cx * 0.026 + 60, row * 0.026 + 20, seedNum + 181, 3);
                damp[i] = fbm(cx * 0.031 + 90, row * 0.031 + 80, seedNum + 211, 3);
            }
        }
        Random random = new Random(seedNum ^ 0x9e3779b9L);
        String[] terrainCodes = new String[n];
        for (int i = 0; i < n; i++) {
            int row = i / cols, col = i % cols;
            double lat = Math.abs(row / (double) Math.max(1, rows - 1) - 0.5) * 2;
            if (cave[i] < 0.31) terrainCodes[i] = chasm;
            else if (heat[i] > 0.71 && cave[i] < 0.55) terrainCodes[i] = magma;
            else if (damp[i] > 0.73 && cave[i] > 0.48) terrainCodes[i] = lake;
            else if (cave[i] > 0.74 && damp[i] > 0.55) terrainCodes[i] = fungal;
            else if (cave[i] > 0.68 && heat[i] < 0.38) terrainCodes[i] = crystal;
            else if (lat > 0.82 && cave[i] < 0.62) terrainCodes[i] = frozen;
            else if (cave[i] < 0.45) terrainCodes[i] = tunnel;
            else terrainCodes[i] = cavern;
        }
        // 少量人工矿坑聚集点
        for (int k = 0; k < Math.max(2, cols * rows / 4000); k++) {
            int center = random.nextInt(n);
            int cr = center / cols, cc = center % cols;
            for (int row = Math.max(0, cr - 2); row <= Math.min(rows - 1, cr + 2); row++) {
                for (int col = Math.max(0, cc - 2); col <= Math.min(cols - 1, cc + 2); col++) {
                    if (!chasm.equals(terrainCodes[row * cols + col])
                            && !magma.equals(terrainCodes[row * cols + col])) {
                        terrainCodes[row * cols + col] = mine;
                    }
                }
            }
        }

        List<HexTile> tiles = new ArrayList<>(n);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int i = row * cols + col;
                String t = terrainCodes[i];
                String lf = null;
                List<String> allowedLf = landformsByTerrain.getOrDefault(t, Collections.emptyList());
                if (!allowedLf.isEmpty() && random.nextDouble() < 0.72) {
                    String preferred = preferredUndergroundLandform(t, damp[i], random);
                    lf = allowedLf.contains(preferred) ? preferred : allowedLf.get(random.nextInt(allowedLf.size()));
                }
                Set<String> res = new LinkedHashSet<>();
                for (String code : resourcesByTerrain.getOrDefault(t, Collections.emptyList())) {
                    if (random.nextDouble() < resourceWeights.getOrDefault(code, 0.16)) res.add(code);
                    if (res.size() >= 2) break;
                }
                HexTile tile = new HexTile();
                tile.setWorldId(worldId);
                tile.setCol(col);
                tile.setRowNo(row);
                tile.setTerrain(t);
                tile.setLandform(lf);
                tile.setResources(res.isEmpty() ? "[]" : "[\"" + String.join("\",\"", res) + "\"]");
                tile.setRiverEdges(0);
                tiles.add(tile);
            }
        }
        return tiles;
    }

    private String terrain(Set<String> available, String preferred) {
        if (available.contains(preferred)) return preferred;
        return available.iterator().next();
    }

    private String preferredUndergroundLandform(String terrain, double damp, Random random) {
        switch (terrain) {
            case "MAGMA": return "LAVA_POOL";
            case "FUNGAL_GROVE": return "MYCELIUM";
            case "SUBTERRANEAN_LAKE": return "UNDERGROUND_RIVER";
            case "CRYSTAL_CAVE": return "CRYSTAL_CLUSTER";
            case "CHASM": return random.nextDouble() < 0.5 ? "CRYSTAL_CLUSTER" : "COLLAPSE";
            case "TUNNEL": return damp > 0.6 ? "UNDERGROUND_RIVER" : "COLLAPSE";
            case "MINE": return "COLLAPSE";
            case "FROZEN_CAVE": return "STALACTITE";
            default: return random.nextDouble() < 0.5 ? "STALACTITE" : "STALAGMITE";
        }
    }

    /** 程序化生成：高度噪声决定海陆，低洼成湖，山地河流下坡入海，再按目录分配地貌与资源。 */
    private List<HexTile> generateSurfaceTiles(Long worldId, int cols, int rows, long seedNum) {
        int n = cols * rows;
        double[] height = new double[n];
        double[] moist = new double[n];
        double offset = (seedNum % 997) / 97.0;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int i = row * cols + col;
                double cx = col + 0.5 * (row & 1);
                double edge = Math.min(Math.min(col, cols - 1 - col), Math.min(row, rows - 1 - row));
                double falloff = Math.max(0, 1 - edge / 14.0) * 0.10;
                height[i] = 0.58 * fbm(cx * 0.022 + offset, row * 0.022, seedNum + 11, 4)
                        + 0.28 * fbm(cx * 0.060, row * 0.060 + offset, seedNum + 23, 3)
                        + 0.14 * fbm(cx * 0.150, row * 0.150, seedNum + 37, 2) - falloff;
                moist[i] = 0.72 * fbm(cx * 0.030 + 30, row * 0.030 + 70, seedNum + 59, 3)
                        + 0.28 * fbm(cx * 0.090, row * 0.090, seedNum + 71, 2);
            }
        }
        double[] sorted = height.clone();
        Arrays.sort(sorted);
        double seaLevel = sorted[(int) (n * 0.52)];
        double maxLand = Math.max(0.001, sorted[n - 1] - seaLevel);

        String[] terrain = new String[n];
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int i = row * cols + col;
                if (height[i] < seaLevel) {
                    terrain[i] = "OCEAN"; // 生成阶段哨兵，最后拆分为四种海洋地形
                    continue;
                }
                double hn = (height[i] - seaLevel) / maxLand;
                double lat = Math.abs(row / (double) Math.max(1, rows - 1) - 0.5) * 2;
                double temp = 1 - lat * 0.95;
                double m = moist[i];
                if (temp < 0.10 || (hn > 0.80 && temp < 0.28)) terrain[i] = "ICE";
                else if (hn < 0.10) terrain[i] = "PLAIN";
                else if (hn < 0.42) {
                    if (m < 0.30 && temp > 0.55) terrain[i] = "DESERT";
                    else if (m > 0.72) terrain[i] = "SWAMP";
                    else terrain[i] = "PLAIN";
                } else if (hn < 0.66) terrain[i] = "HILL";
                else terrain[i] = "MOUNTAIN";
            }
        }

        Random random = new Random(seedNum ^ 0x5f3759dfL);
        // 火山热点
        List<Integer> peaks = new ArrayList<>();
        for (int i = 0; i < n; i++) if ("MOUNTAIN".equals(terrain[i])) peaks.add(i);
        peaks.sort((a, b) -> Double.compare(height[b], height[a]));
        List<int[]> centers = new ArrayList<>();
        for (int i : peaks) {
            int row = i / cols, col = i % cols;
            boolean far = true;
            for (int[] c : centers) if (hexDistance(col, row, c[0], c[1]) < 20) { far = false; break; }
            if (far) centers.add(new int[]{col, row});
            if (centers.size() >= 4) break;
        }
        for (int[] c : centers) {
            for (int row = Math.max(0, c[1] - 2); row <= Math.min(rows - 1, c[1] + 2); row++) {
                for (int col = Math.max(0, c[0] - 2); col <= Math.min(cols - 1, c[0] + 2); col++) {
                    if ("MOUNTAIN".equals(terrain[row * cols + col])) terrain[row * cols + col] = "VOLCANO";
                }
            }
        }

        // 湖泊
        List<Integer> lakeSeeds = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String t = terrain[i];
            if (("PLAIN".equals(t) || "HILL".equals(t)) && moist[i] > 0.45
                    && height[i] < seaLevel + 0.06 && random.nextDouble() < 0.02) lakeSeeds.add(i);
        }
        Collections.shuffle(lakeSeeds, random);
        for (int seed : lakeSeeds.subList(0, Math.min(20, lakeSeeds.size()))) {
            int cur = seed;
            for (int k = 0; k < 4; k++) {
                terrain[cur] = "LAKE";
                int row = cur / cols, col = cur % cols;
                List<Integer> cand = new ArrayList<>();
                for (int[] d : neighbors(col, row, cols, rows)) {
                    int ni = d[1] * cols + d[0];
                    if (!isOcean(terrain[ni]) && !"LAKE".equals(terrain[ni])) cand.add(ni);
                }
                if (cand.isEmpty()) break;
                cur = cand.get(0);
                for (int ci = 1; ci < cand.size(); ci++) if (height[cand.get(ci)] < height[cur]) cur = cand.get(ci);
            }
        }

        // 大河：从山地沿最低邻格追踪入海
        List<Integer> sources = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if ("MOUNTAIN".equals(terrain[i]) || "HILL".equals(terrain[i])) {
                if (height[i] > seaLevel + 0.05) sources.add(i);
            }
        }
        Collections.shuffle(sources, random);
        List<int[]> used = new ArrayList<>();
        int carved = 0;
        for (int source : sources) {
            if (carved >= 30) break;
            int row = source / cols, col = source % cols;
            boolean far = true;
            for (int[] c : used) if (hexDistance(col, row, c[0], c[1]) < 10) { far = false; break; }
            if (!far) continue;
            used.add(new int[]{col, row});
            int cur = source;
            List<Integer> path = new ArrayList<>();
            Set<Integer> seen = new HashSet<>();
            for (int step = 0; step < 200; step++) {
                if (!seen.add(cur)) break;
                String t = terrain[cur];
                if (isOcean(t) || "LAKE".equals(t)) break;
                int r = cur / cols, c = cur % cols;
                List<Integer> cand = new ArrayList<>();
                for (int[] d : neighbors(c, r, cols, rows)) {
                    int ni = d[1] * cols + d[0];
                    if (!"VOLCANO".equals(terrain[ni]) && !seen.contains(ni)) cand.add(ni);
                }
                if (cand.isEmpty()) break;
                path.add(cur);
                int next = cand.get(0);
                for (int ni : cand) {
                    if (height[ni] + random.nextDouble() * 0.002 < height[next]) next = ni;
                }
                cur = next;
            }
            if (path.size() < 10) continue;
            carved++;
            for (int i : path) if (!isOcean(terrain[i]) && !"LAKE".equals(terrain[i])) terrain[i] = "RIVER";
        }

        // 海洋拆分：离陆距离 + 海深 + 洋脊/海沟噪声 → 海岸 / 深海 / 海沟 / 洋中脊
        splitOcean(terrain, height, cols, rows, seaLevel);

        List<HexTile> tiles = new ArrayList<>(n);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int i = row * cols + col;
                String t = terrain[i];
                double hn = (height[i] - seaLevel) / maxLand;
                double lat = Math.abs(row / (double) Math.max(1, rows - 1) - 0.5) * 2;
                double temp = 1 - lat * 0.95;
                double m = moist[i];

                String lf = null;
                List<String> allowedLf = landformsByTerrain.getOrDefault(t, Collections.emptyList());
                if (!allowedLf.isEmpty() && random.nextDouble() < preferredChance(t)) {
                    String preferred = preferredLandform(t, m, temp, hn, random);
                    if (allowedLf.contains(preferred)) lf = preferred;
                    else lf = allowedLf.get(random.nextInt(allowedLf.size()));
                }

                Set<String> res = new LinkedHashSet<>();
                for (String code : resourcesByTerrain.getOrDefault(t, Collections.emptyList())) {
                    double weight = resourceWeights.getOrDefault(code, 0.03);
                    if ("TIMBER".equals(code)) weight = ("FOREST".equals(lf) || "RAINFOREST".equals(lf) || "WOODLAND".equals(lf)) ? 0.24 : 0.01;
                    if ("CORAL".equals(code)) weight = ("REEF".equals(lf) || "ATOLL".equals(lf)) ? 0.32 : 0.005;
                    if (random.nextDouble() < weight) res.add(code);
                    if (res.size() >= 3) break;
                }

                HexTile tile = new HexTile();
                tile.setWorldId(worldId);
                tile.setCol(col);
                tile.setRowNo(row);
                tile.setTerrain(t);
                tile.setLandform(lf);
                tile.setResources(res.isEmpty() ? "[]" : "[\"" + String.join("\",\"", res) + "\"]");
                tile.setRiverEdges(0);
                tiles.add(tile);
            }
        }
        return tiles;
    }

    private boolean isOcean(String terrain) {
        return OCEAN_TYPES.contains(terrain);
    }

    /** BFS：每格到最近非海洋（含湖泊/河流）地块的六边形步数 */
    private int[] distanceToLand(String[] terrain, int cols, int rows) {
        int n = cols * rows;
        int[] dist = new int[n];
        java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            if (!isOcean(terrain[i])) { dist[i] = 0; queue.add(i); }
            else dist[i] = -1;
        }
        while (!queue.isEmpty()) {
            int i = queue.poll();
            int row = i / cols, col = i % cols;
            for (int[] d : neighbors(col, row, cols, rows)) {
                int ni = d[1] * cols + d[0];
                if (dist[ni] < 0) { dist[ni] = dist[i] + 1; queue.add(ni); }
            }
        }
        return dist;
    }

    /** 把生成阶段的 OCEAN 哨兵拆分为海岸/深海/海沟/洋中脊（确定性，不消耗 rng） */
    private void splitOcean(String[] terrain, double[] height, int cols, int rows, double seaLevel) {
        int n = cols * rows;
        double minH = Double.POSITIVE_INFINITY;
        for (double h : height) minH = Math.min(minH, h);
        double span = Math.max(1e-6, seaLevel - minH);
        int[] distLand = distanceToLand(terrain, cols, rows);
        long base = 20261125L;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int i = row * cols + col;
                if (!"OCEAN".equals(terrain[i])) continue;
                double cx = col + 0.5 * (row & 1);
                double depth = (seaLevel - height[i]) / span;
                double ridge = 1 - Math.abs(2 * fbm(cx * 0.024 + 40, row * 0.024 + 70, base + 241, 3) - 1);
                double trench = 1 - Math.abs(2 * fbm(cx * 0.020 + 90, row * 0.020 + 30, base + 317, 3) - 1);
                int d = distLand[i];
                if (d <= 2 || depth < 0.09) terrain[i] = "COAST";
                else if (depth > 0.42 && trench > 0.93 && d >= 4) terrain[i] = "TRENCH";
                else if (depth > 0.22 && ridge > 0.93 && d >= 4) terrain[i] = "MID_OCEAN_RIDGE";
                else terrain[i] = "DEEP_SEA";
            }
        }
    }

    private double preferredChance(String terrain) {
        if ("COAST".equals(terrain)) return 0.25;
        if ("ICE".equals(terrain)) return 0.45;
        return 0.60;
    }

    private String preferredLandform(String terrain, double moist, double temp, double hn, Random random) {
        switch (terrain) {
            case "COAST": return random.nextDouble() < 0.8 ? "REEF" : "ATOLL";
            case "PLAIN":
                if (moist > 0.70 && temp > 0.55) return "RAINFOREST";
                return moist > 0.50 ? "FOREST" : "GRASSLAND";
            case "HILL": return moist > 0.55 ? "WOODLAND" : "STONE_FOREST";
            case "MOUNTAIN": return (hn > 0.82 || temp < 0.30) ? "SNOWCAP" : "STONE_FOREST";
            case "VOLCANO": return random.nextDouble() < 0.5 ? "CRATER" : "LAVA_FIELD";
            case "DESERT": return "STONE_FOREST";
            case "SWAMP": return random.nextDouble() < 0.5 ? "WETLAND" : "REED";
            case "LAKE": return "REED";
            case "RIVER": return "RAPIDS";
            case "ICE": return "GLACIER";
            default: return null;
        }
    }

    private double hash2(int ix, int iy, long seed) {
        double v = Math.sin(ix * 127.1 + iy * 311.7 + (seed % 997) * 0.74) * 43758.5453123;
        return v - Math.floor(v);
    }

    private double valueNoise(double x, double y, long seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double fx = x - ix, fy = y - iy;
        double a = hash2(ix, iy, seed), b = hash2(ix + 1, iy, seed);
        double c = hash2(ix, iy + 1, seed), d = hash2(ix + 1, iy + 1, seed);
        double ux = fx * fx * (3 - 2 * fx), uy = fy * fy * (3 - 2 * fy);
        return (a * (1 - ux) + b * ux) * (1 - uy) + (c * (1 - ux) + d * ux) * uy;
    }

    private double fbm(double x, double y, long seed, int octaves) {
        double total = 0, amp = 0.5, freq = 1, norm = 0;
        for (int i = 0; i < octaves; i++) {
            total += amp * valueNoise(x * freq, y * freq, seed + i * 13);
            norm += amp;
            amp *= 0.5;
            freq *= 2;
        }
        return total / norm;
    }

    private int[][] neighbors(int col, int row, int cols, int rows) {
        int[][] deltas = (row & 1) == 1
                ? Arrays.copyOfRange(ODD_R_NEIGHBORS, 0, 6)
                : Arrays.copyOfRange(ODD_R_NEIGHBORS, 6, 12);
        List<int[]> result = new ArrayList<>();
        for (int[] d : deltas) {
            int nc = col + d[0], nr = row + d[1];
            if (nc >= 0 && nc < cols && nr >= 0 && nr < rows) result.add(new int[]{nc, nr});
        }
        return result.toArray(new int[0][]);
    }

    private int hexDistance(int c1, int r1, int c2, int r2) {
        int q1 = c1 - (r1 - (r1 & 1)) / 2, q2 = c2 - (r2 - (r2 & 1)) / 2;
        int dq = q1 - q2, dr = r1 - r2;
        return (Math.abs(dq) + Math.abs(dr) + Math.abs(dq + dr)) / 2;
    }
}
