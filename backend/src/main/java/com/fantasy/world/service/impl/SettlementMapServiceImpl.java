package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.dto.SettlementBuildingRequest;
import com.fantasy.world.dto.SettlementCellsRequest;
import com.fantasy.world.entity.Building;
import com.fantasy.world.entity.HexCatalogItem;
import com.fantasy.world.entity.HexSettlement;
import com.fantasy.world.entity.HexTile;
import com.fantasy.world.entity.HexWorld;
import com.fantasy.world.entity.SettlementBuilding;
import com.fantasy.world.entity.SettlementBuilding.CellRef;
import com.fantasy.world.entity.SettlementDistrict;
import com.fantasy.world.entity.SettlementMap;
import com.fantasy.world.entity.SettlementMapCell;
import com.fantasy.world.mapper.BuildingMapper;
import com.fantasy.world.mapper.HexCatalogMapper;
import com.fantasy.world.mapper.HexSettlementMapper;
import com.fantasy.world.mapper.HexTileMapper;
import com.fantasy.world.mapper.HexWorldMapper;
import com.fantasy.world.mapper.SettlementBuildingMapper;
import com.fantasy.world.mapper.SettlementDistrictMapper;
import com.fantasy.world.mapper.SettlementMapCellMapper;
import com.fantasy.world.mapper.SettlementMapMapper;
import com.fantasy.world.service.SettlementMapService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** 定居点地图业务实现。 */
@Service
@RequiredArgsConstructor
public class SettlementMapServiceImpl implements SettlementMapService {

    private static final int CELL_LIMIT = 3000;
    /** 六环半径：每个世界地块展开为中心 + 6 圈 = 127 个子格 */
    private static final int RING_RADIUS = 6;
    /** 子格形态 */
    private static final String MODE_SQUARE = "SQUARE";
    private static final String MODE_HEX_RING = "HEX_RING";
    private static final String CATALOG_TERRAIN = "TERRAIN";
    private static final String CATALOG_LANDFORM = "LANDFORM";
    private static final Pattern COLOR = Pattern.compile("^#[0-9a-fA-F]{6}$");
    private static final Set<String> DISTRICT_TYPES = Set.of(
            "DISTRICT", "CAPITAL", "AUTONOMY", "COLONY", "FRONTIER");
    private static final String[] DISTRICT_PALETTE = {
            "#8f6fb0", "#4f9d9c", "#c97b5a", "#6d8fc4", "#b8a24e",
            "#7a9e5c", "#bd6d8c", "#5f8f6d", "#a97f4f", "#6f7fae"
    };

    /**
     * 世界 axial -> 本地块中心 axial 的变换矩阵：[[7,-6],[6,13]]，det = +127。
     * 该矩阵为保向（旋转 + 缩放）变换：六个世界方向一致旋转约 27.5°、长度 13，
     * 恰好等于半径 6 六边形的直径 +1，故相邻块无缝且不重叠，且本地形状不镜像、
     * 相邻关系与世界地图保持一致。旧矩阵 [[-6,-13],[-7,6]] det=-127 属镜像变换，
     * 会使定居点形状相对世界地图左右翻转，已弃用。
     */
    private static final int MC_A = 7, MC_B = -6, MC_C = 6, MC_D = 13;

    /** 半径 6 同心六边形的全部 axial 偏移（127 个） */
    private static final int[][] RING_OFFSETS = buildRingOffsets();

    /** 定居点规模 -> 默认网格（世界格数，列, 行）；六环下每格 127 子格 */
    private static final Map<String, int[]> GRID_BY_TYPE = Map.of(
            "VILLAGE", new int[]{3, 3},
            "TOWN", new int[]{4, 4},
            "CITY", new int[]{5, 5},
            "CITY_CLUSTER", new int[]{6, 6}
    );

    private final SettlementMapMapper mapMapper;
    private final SettlementMapCellMapper cellMapper;
    private final SettlementBuildingMapper buildingMapper;
    private final SettlementDistrictMapper districtMapper;
    private final HexWorldMapper worldMapper;
    private final HexSettlementMapper settlementMapper;
    private final HexTileMapper hexTileMapper;
    private final BuildingMapper buildingLibraryMapper;
    private final HexCatalogMapper catalogMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<SettlementMap> listMaps(Long worldId) {
        List<SettlementMap> maps = mapMapper.selectList(Wrappers.lambdaQuery(SettlementMap.class)
                .eq(SettlementMap::getWorldId, worldId)
                .orderByAsc(SettlementMap::getId));
        fillSettlementInfo(maps);
        return maps;
    }

    @Override
    @Transactional
    public SettlementMap ensureMap(Long worldId, Long settlementId) {
        HexSettlement settlement = requireSettlement(worldId, settlementId);
        SettlementMap existing = mapMapper.selectOne(Wrappers.lambdaQuery(SettlementMap.class)
                .eq(SettlementMap::getSettlementId, settlementId));
        if (existing != null) {
            // 旧版（6×6 方格）首次进入自动升级为六环六边形
            if (!MODE_HEX_RING.equals(cellModeOf(existing))) {
                return upgradeToHexRing(existing, settlement);
            }
            fillSettlementInfo(List.of(existing));
            return existing;
        }

        SettlementMap map = new SettlementMap();
        map.setSettlementId(settlementId);
        map.setWorldId(worldId);
        map.setSeed("SM-" + settlementId);
        map.setSubdivision(RING_RADIUS);
        map.setCellMode(MODE_HEX_RING);
        map.setCols(1);
        map.setRowCount(1);

        List<HexTile> tiles = worldTiles(worldId, settlementId);
        if (!tiles.isEmpty()) {
            applyWorldOrigin(map, tiles);
            mapMapper.insert(map);
            writeWorldCells(map, tiles, new HashMap<>(), new HashMap<>(), new HashMap<>());
        } else {
            // 世界地图尚未绘制占格：按规模生成默认网格（每格同样展开为六环）
            int[] grid = gridOf(settlement);
            map.setLayoutSource("GRID");
            map.setOriginCol(0);
            map.setOriginRow(0);
            mapMapper.insert(map);
            writeGridCells(map, grid[0], grid[1], new HashMap<>());
        }
        mapMapper.updateById(map);
        fillSettlementInfo(List.of(map));
        return map;
    }

    /** 旧版 6×6 方格地图升级为六环：形状（世界格块集合）不变，旧建筑占格整块映射到新块 */
    private SettlementMap upgradeToHexRing(SettlementMap map, HexSettlement settlement) {
        int oldSub = Math.max(1, subdivisionOf(map));
        List<HexTile> tiles = worldTiles(map.getWorldId(), map.getSettlementId());
        boolean worldLayout = !tiles.isEmpty() && "WORLD".equals(map.getLayoutSource());
        int originCol = map.getOriginCol() == null ? 0 : map.getOriginCol();
        int originRow = map.getOriginRow() == null ? 0 : map.getOriginRow();

        Map<String, Long> blockAssignments = new HashMap<>();
        for (SettlementMapCell cell : cellMapper.selectList(Wrappers.lambdaQuery(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, map.getId()))) {
            if (cell.getInstanceId() == null) continue;
            int logicalCol = worldLayout ? originCol + cell.getCol() / oldSub : cell.getCol() / oldSub;
            int logicalRow = worldLayout ? originRow + cell.getRowNo() / oldSub : cell.getRowNo() / oldSub;
            blockAssignments.put(logicalCol + ":" + logicalRow, cell.getInstanceId());
        }
        Set<Long> occupiedInstances = new HashSet<>(blockAssignments.values());

        cellMapper.delete(Wrappers.lambdaQuery(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, map.getId()));
        map.setSubdivision(RING_RADIUS);
        map.setCellMode(MODE_HEX_RING);

        Set<Long> kept;
        if (worldLayout) {
            applyWorldOrigin(map, tiles);
            kept = writeWorldCells(map, tiles, new HashMap<>(), blockAssignments, new HashMap<>());
        } else {
            int oldGridCols = Math.max(1, (map.getCols() == null ? 0 : map.getCols()) / oldSub);
            int oldGridRows = Math.max(1, (map.getRowCount() == null ? 0 : map.getRowCount()) / oldSub);
            map.setLayoutSource("GRID");
            map.setOriginCol(0);
            map.setOriginRow(0);
            kept = writeGridCells(map, oldGridCols, oldGridRows, blockAssignments);
        }
        mapMapper.updateById(map);

        for (SettlementBuilding building : buildingMapper.selectList(
                Wrappers.lambdaQuery(SettlementBuilding.class).eq(SettlementBuilding::getMapId, map.getId()))) {
            if (occupiedInstances.contains(building.getId()) && !kept.contains(building.getId())) {
                buildingMapper.deleteById(building.getId());
            }
        }
        fillSettlementInfo(List.of(map));
        return map;
    }

    @Override
    @Transactional
    public SettlementMap resyncMap(Long mapId) {
        SettlementMap map = requireMap(mapId);
        List<HexTile> tiles = worldTiles(map.getWorldId(), map.getSettlementId());
        if (tiles.isEmpty()) {
            throw new IllegalArgumentException("世界地图上该定居点尚未绘制占格，请先在世界地图用定居点笔刷绘制");
        }
        // 精确子格归属（worldCol/worldRow/subQ/subR），形状变化后仍精确还原
        Map<String, Long> assignments = assignmentsByWorld(mapId);
        Map<String, Long> districtAssignments = districtAssignmentsByWorld(mapId);

        cellMapper.delete(Wrappers.lambdaQuery(SettlementMapCell.class).eq(SettlementMapCell::getMapId, mapId));
        map.setSubdivision(RING_RADIUS);
        map.setCellMode(MODE_HEX_RING);
        applyWorldOrigin(map, tiles);
        Set<Long> keptInstances = writeWorldCells(map, tiles, assignments, new HashMap<>(), districtAssignments);
        mapMapper.updateById(map);

        for (SettlementBuilding building : buildingMapper.selectList(
                Wrappers.lambdaQuery(SettlementBuilding.class).eq(SettlementBuilding::getMapId, mapId))) {
            if (!keptInstances.contains(building.getId())) buildingMapper.deleteById(building.getId());
        }
        fillSettlementInfo(List.of(map));
        return map;
    }

    @Override
    public SettlementMap getMap(Long mapId) {
        SettlementMap map = requireMap(mapId);
        fillSettlementInfo(List.of(map));
        return map;
    }

    @Override
    public List<SettlementMapCell> listCells(Long mapId) {
        requireMap(mapId);
        return cellMapper.selectList(Wrappers.lambdaQuery(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, mapId)
                .orderByAsc(SettlementMapCell::getRowNo)
                .orderByAsc(SettlementMapCell::getCol));
    }

    @Override
    @Transactional
    public int updateCells(Long mapId, SettlementCellsRequest request) {
        SettlementMap map = requireMap(mapId);
        if (request == null || request.getCells() == null || request.getCells().isEmpty()) {
            throw new IllegalArgumentException("格子不能为空");
        }
        if (request.getCells().size() > CELL_LIMIT) {
            throw new IllegalArgumentException("单次最多提交 " + CELL_LIMIT + " 个格子");
        }
        String mode = StringUtils.hasText(request.getMode())
                ? request.getMode().trim().toUpperCase(Locale.ROOT) : "ADD";
        Map<String, CellRef> unique = new LinkedHashMap<>();
        for (CellRef c : request.getCells()) {
            if (c == null || c.getCol() == null || c.getRow() == null) {
                throw new IllegalArgumentException("格子缺少行列坐标");
            }
            checkCell(map, c.getCol(), c.getRow());
            unique.put(c.getCol() + ":" + c.getRow(), c);
        }
        List<CellRef> cells = new ArrayList<>(unique.values());
        if ("TERRAIN".equals(mode)) {
            return updateCellTerrain(mapId, cells, request.getTerrain());
        }
        if ("LANDFORM".equals(mode)) {
            return updateCellLandform(mapId, cells, request.getLandform());
        }
        if ("DISTRICT_ADD".equals(mode) || "DISTRICT_REMOVE".equals(mode)) {
            return updateCellDistrict(mapId, cells, request.getDistrictId(), "DISTRICT_ADD".equals(mode));
        }
        if ("ADD".equals(mode)) {
            if (cells.size() != 1) throw new IllegalArgumentException("一座建筑只能占一格，请只提交一个格子");
            Long instanceId = request.getInstanceId();
            if (instanceId == null) throw new IllegalArgumentException("ADD 模式必须指定建筑实例");
            requireInstance(mapId, instanceId);
            CellRef c = cells.get(0);
            SettlementMapCell cell = findCell(mapId, c);
            if (cell == null) return 0;
            replaceOccupant(mapId, cell, instanceId);
            cellMapper.update(null, Wrappers.lambdaUpdate(SettlementMapCell.class)
                    .eq(SettlementMapCell::getId, cell.getId())
                    .set(SettlementMapCell::getInstanceId, instanceId));
            return 1;
        }
        if ("REMOVE".equals(mode)) {
            Long instanceId = request.getInstanceId();
            if (instanceId == null) throw new IllegalArgumentException("REMOVE 模式必须指定建筑实例");
            int affected = 0;
            for (CellRef c : cells) {
                SettlementMapCell cell = findCell(mapId, c);
                if (cell != null && instanceId.equals(cell.getInstanceId())) {
                    cell.setInstanceId(null);
                    cellMapper.updateById(cell);
                    affected++;
                }
            }
            return affected;
        }
        if ("CLEAR".equals(mode)) {
            int affected = 0;
            for (CellRef c : cells) {
                SettlementMapCell cell = findCell(mapId, c);
                if (cell != null && cell.getInstanceId() != null) {
                    cell.setInstanceId(null);
                    cellMapper.updateById(cell);
                    affected++;
                }
            }
            return affected;
        }
        throw new IllegalArgumentException("mode 只能是 ADD / REMOVE / CLEAR / TERRAIN / LANDFORM / DISTRICT_ADD / DISTRICT_REMOVE");
    }

    /** 批量改地形；新地形不兼容的原地貌自动清除。 */
    private int updateCellTerrain(Long mapId, List<CellRef> cells, String rawCode) {
        String code = normalizeCatalogCode(rawCode, "地形");
        requireCatalog(CATALOG_TERRAIN, code);
        Map<String, Set<String>> allowed = landformAllowedMap();
        int affected = 0;
        for (CellRef c : cells) {
            SettlementMapCell cell = findCell(mapId, c);
            if (cell == null) continue;
            boolean clearLandform = false;
            if (StringUtils.hasText(cell.getLandform())) {
                Set<String> allowedTerrains = allowed.get(cell.getLandform());
                clearLandform = allowedTerrains != null && !allowedTerrains.isEmpty()
                        && !allowedTerrains.contains(code);
            }
            // MyBatis-Plus updateById 默认忽略 null，必须用 lambdaUpdate().set(..., null) 才能清空地貌
            com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<SettlementMapCell> update =
                    Wrappers.lambdaUpdate(SettlementMapCell.class)
                            .eq(SettlementMapCell::getId, cell.getId())
                            .set(SettlementMapCell::getTerrain, code);
            if (clearLandform) update.set(SettlementMapCell::getLandform, null);
            cellMapper.update(null, update);
            affected++;
        }
        return affected;
    }

    /** 批量改地貌；landform 为空白时清除。 */
    private int updateCellLandform(Long mapId, List<CellRef> cells, String rawCode) {
        String code = clean(rawCode);
        if (code == null) {
            int affected = 0;
            for (CellRef c : cells) {
                SettlementMapCell cell = findCell(mapId, c);
                if (cell == null || cell.getLandform() == null) continue;
                cellMapper.update(null, Wrappers.lambdaUpdate(SettlementMapCell.class)
                        .eq(SettlementMapCell::getId, cell.getId())
                        .set(SettlementMapCell::getLandform, null));
                affected++;
            }
            return affected;
        }
        code = code.toUpperCase(Locale.ROOT);
        requireCatalog(CATALOG_LANDFORM, code);
        Set<String> allowed = landformAllowedMap().getOrDefault(code, Set.of());
        int affected = 0;
        for (CellRef c : cells) {
            SettlementMapCell cell = findCell(mapId, c);
            if (cell == null) continue;
            if (!allowed.isEmpty() && !allowed.contains(cell.getTerrain())) {
                throw new IllegalArgumentException("地貌 " + code + " 不适用于地形 " + cell.getTerrain()
                        + "，格子 (" + c.getCol() + "," + c.getRow() + ")");
            }
            if (code.equals(cell.getLandform())) continue;
            cell.setLandform(code);
            cellMapper.updateById(cell);
            affected++;
        }
        return affected;
    }

    /** 批量划入/移出区划；移出时 districtId 可省略，只清当前格归属。 */
    private int updateCellDistrict(Long mapId, List<CellRef> cells, Long districtId, boolean add) {
        if (add) {
            if (districtId == null) throw new IllegalArgumentException("划入区划必须指定 districtId");
            requireDistrict(mapId, districtId);
        }
        int affected = 0;
        for (CellRef c : cells) {
            SettlementMapCell cell = findCell(mapId, c);
            if (cell == null) continue;
            if (!add && districtId != null && !districtId.equals(cell.getDistrictId())) continue;
            if (!add && cell.getDistrictId() == null) continue;
            cellMapper.update(null, Wrappers.lambdaUpdate(SettlementMapCell.class)
                    .eq(SettlementMapCell::getId, cell.getId())
                    .set(SettlementMapCell::getDistrictId, add ? districtId : null));
            affected++;
        }
        return affected;
    }

    /** 目标格已有其他建筑时，先删除原实例（一格一建筑）。 */
    private void replaceOccupant(Long mapId, SettlementMapCell cell, Long newInstanceId) {
        Long old = cell.getInstanceId();
        if (old != null && !old.equals(newInstanceId)) deleteBuilding(mapId, old);
    }

    private String normalizeCatalogCode(String value, String label) {
        String code = clean(value);
        if (code == null) throw new IllegalArgumentException("请选择" + label);
        return code.toUpperCase(Locale.ROOT);
    }

    private void requireCatalog(String kind, String code) {
        Long count = catalogMapper.selectCount(Wrappers.lambdaQuery(HexCatalogItem.class)
                .eq(HexCatalogItem::getKind, kind)
                .eq(HexCatalogItem::getCode, code));
        if (count == null || count == 0) throw new IllegalArgumentException(kind + "不存在：" + code);
    }

    /** 地貌 code -> 允许的地形集合；空集合表示不受限制。 */
    private Map<String, Set<String>> landformAllowedMap() {
        Map<String, Set<String>> result = new HashMap<>();
        for (HexCatalogItem item : catalogMapper.selectList(Wrappers.lambdaQuery(HexCatalogItem.class)
                .eq(HexCatalogItem::getKind, CATALOG_LANDFORM))) {
            result.put(item.getCode(), parseAllowed(item.getAllowedTerrains()));
        }
        return result;
    }

    private Set<String> parseAllowed(String json) {
        if (!StringUtils.hasText(json)) return Set.of();
        try {
            Set<String> values = objectMapper.readValue(json, new TypeReference<LinkedHashSet<String>>() {});
            return values == null ? Set.of() : values;
        } catch (Exception e) {
            return Set.of();
        }
    }

    @Override
    public List<SettlementBuilding> listBuildings(Long mapId) {
        requireMap(mapId);
        List<SettlementBuilding> list = buildingMapper.selectList(Wrappers.lambdaQuery(SettlementBuilding.class)
                .eq(SettlementBuilding::getMapId, mapId)
                .orderByAsc(SettlementBuilding::getSortOrder)
                .orderByAsc(SettlementBuilding::getId));
        fillBuildingInfo(mapId, list);
        return list;
    }

    @Override
    @Transactional
    public SettlementBuilding createBuilding(Long mapId, SettlementBuildingRequest request) {
        SettlementMap map = requireMap(mapId);
        Building library = null;
        String label;
        if (request != null && request.getBuildingId() != null) {
            library = buildingLibraryMapper.selectById(request.getBuildingId());
            if (library == null) throw new IllegalArgumentException("建筑不存在：" + request.getBuildingId());
            label = clean(request.getLabel());
        } else {
            // 地图内自定义建筑：不关联全局库，必须提供展示名
            label = request == null ? null : clean(request.getLabel());
            if (label == null) throw new IllegalArgumentException("自定义建筑必须填写名称");
            if (label.length() > 100) throw new IllegalArgumentException("建筑名称不能超过 100 字");
        }

        SettlementBuilding building = new SettlementBuilding();
        building.setMapId(mapId);
        building.setBuildingId(library == null ? null : library.getId());
        building.setLabel(label);
        building.setColor(normalizeColor(request == null ? null : request.getColor(), library));
        String icon = request == null ? null : clean(request.getIcon());
        if (icon == null && library == null && label != null) {
            icon = label.substring(0, Math.min(2, label.length()));
        }
        building.setIcon(icon);
        building.setNote(request == null ? null : request.getNote());
        Integer maxSort = buildingMapper.selectList(Wrappers.lambdaQuery(SettlementBuilding.class)
                        .eq(SettlementBuilding::getMapId, mapId)).stream()
                .map(SettlementBuilding::getSortOrder).filter(java.util.Objects::nonNull)
                .max(Integer::compareTo).orElse(0);
        building.setSortOrder(maxSort + 1);
        buildingMapper.insert(building);

        List<CellRef> cells = normalizeCells(request == null ? null : request.getCells());
        if (cells == null) cells = List.of();
        if (cells.size() > 1) throw new IllegalArgumentException("一座建筑只能占一格");
        if (library != null && cells.isEmpty()) throw new IllegalArgumentException("放置建筑必须指定一个格子");
        if (cells.size() == 1) {
            SettlementMapCell target = findCell(mapId, cells.get(0));
            if (target != null) replaceOccupant(mapId, target, building.getId());
        }
        applyCells(map, building.getId(), cells, false);
        return getBuilding(mapId, building.getId());
    }

    @Override
    @Transactional
    public SettlementBuilding updateBuilding(Long mapId, Long instanceId, SettlementBuildingRequest request) {
        requireMap(mapId);
        SettlementBuilding existing = requireInstance(mapId, instanceId);
        if (request == null) return getBuilding(mapId, instanceId);

        SettlementBuilding patch = new SettlementBuilding();
        patch.setId(instanceId);
        boolean hasPatch = false;
        if (request.getBuildingId() != null) {
            if (buildingLibraryMapper.selectById(request.getBuildingId()) == null) {
                throw new IllegalArgumentException("建筑不存在：" + request.getBuildingId());
            }
            patch.setBuildingId(request.getBuildingId());
            hasPatch = true;
        }
        if (request.getLabel() != null) { patch.setLabel(clean(request.getLabel())); hasPatch = true; }
        if (request.getColor() != null) { patch.setColor(normalizeColor(request.getColor(), null)); hasPatch = true; }
        if (request.getIcon() != null) { patch.setIcon(clean(request.getIcon())); hasPatch = true; }
        if (request.getNote() != null) { patch.setNote(request.getNote()); hasPatch = true; }
        if (hasPatch) buildingMapper.updateById(patch);

        SettlementMap map = requireMap(mapId);
        List<CellRef> cells = normalizeCells(request.getCells());
        if (cells != null) {
            if (cells.size() > 1) throw new IllegalArgumentException("一座建筑只能占一格");
            cellMapper.clearInstance(mapId, instanceId);
            if (cells.size() == 1) {
                SettlementMapCell target = findCell(mapId, cells.get(0));
                if (target != null) replaceOccupant(mapId, target, instanceId);
            }
            applyCells(map, instanceId, cells, false);
        }
        return getBuilding(mapId, instanceId);
    }

    @Override
    @Transactional
    public void deleteBuilding(Long mapId, Long instanceId) {
        requireMap(mapId);
        requireInstance(mapId, instanceId);
        cellMapper.clearInstance(mapId, instanceId);
        buildingMapper.deleteById(instanceId);
    }

    @Override
    public List<SettlementDistrict> listDistricts(Long mapId) {
        requireMap(mapId);
        List<SettlementDistrict> list = districtMapper.selectList(Wrappers.lambdaQuery(SettlementDistrict.class)
                .eq(SettlementDistrict::getMapId, mapId)
                .orderByAsc(SettlementDistrict::getSortOrder)
                .orderByAsc(SettlementDistrict::getId));
        fillDistrictCounts(mapId, list);
        return list;
    }

    @Override
    public SettlementDistrict getDistrict(Long mapId, Long districtId) {
        SettlementDistrict district = requireDistrict(mapId, districtId);
        fillDistrictCounts(mapId, List.of(district));
        return district;
    }

    @Override
    @Transactional
    public SettlementDistrict createDistrict(Long mapId, SettlementDistrict input) {
        requireMap(mapId);
        List<SettlementDistrict> existing = listDistricts(mapId);
        String name = input == null || !StringUtils.hasText(input.getName())
                ? "新区划 " + (existing.size() + 1) : input.getName().trim();
        if (name.length() > 100) throw new IllegalArgumentException("区划名称不能超过 100 个字符");
        checkDistrictName(mapId, name, null);

        SettlementDistrict district = new SettlementDistrict();
        district.setMapId(mapId);
        district.setName(name);
        String type = input == null || !StringUtils.hasText(input.getType())
                ? "DISTRICT" : input.getType().trim().toUpperCase(Locale.ROOT);
        if (!DISTRICT_TYPES.contains(type)) throw new IllegalArgumentException("不支持的区划类型：" + type);
        district.setType(type);
        String color = input == null || !StringUtils.hasText(input.getColor())
                ? DISTRICT_PALETTE[existing.size() % DISTRICT_PALETTE.length] : input.getColor().trim();
        if (!COLOR.matcher(color).matches()) throw new IllegalArgumentException("颜色必须是 #RRGGBB 格式");
        district.setColor(color);
        if (input != null) {
            district.setCode(clean(input.getCode()));
            district.setDescription(input.getDescription());
        }
        int maxSort = existing.stream().map(SettlementDistrict::getSortOrder)
                .filter(java.util.Objects::nonNull).max(Integer::compareTo).orElse(0);
        district.setSortOrder(input != null && input.getSortOrder() != null ? input.getSortOrder() : maxSort + 1);
        districtMapper.insert(district);
        return getDistrict(mapId, district.getId());
    }

    @Override
    @Transactional
    public SettlementDistrict updateDistrict(Long mapId, Long districtId, SettlementDistrict input) {
        SettlementDistrict existing = requireDistrict(mapId, districtId);
        if (input == null) return existing;
        SettlementDistrict patch = new SettlementDistrict();
        patch.setId(districtId);
        boolean hasPatch = false;
        if (input.getName() != null) {
            String name = input.getName().trim();
            if (!StringUtils.hasText(name)) throw new IllegalArgumentException("区划名称不能为空");
            if (name.length() > 100) throw new IllegalArgumentException("区划名称不能超过 100 个字符");
            checkDistrictName(mapId, name, districtId);
            patch.setName(name);
            hasPatch = true;
        }
        if (input.getCode() != null) { patch.setCode(clean(input.getCode())); hasPatch = true; }
        if (input.getType() != null) {
            String type = input.getType().trim().toUpperCase(Locale.ROOT);
            if (!DISTRICT_TYPES.contains(type)) throw new IllegalArgumentException("不支持的区划类型：" + type);
            patch.setType(type);
            hasPatch = true;
        }
        if (input.getColor() != null) {
            String color = input.getColor().trim();
            if (!COLOR.matcher(color).matches()) throw new IllegalArgumentException("颜色必须是 #RRGGBB 格式");
            patch.setColor(color);
            hasPatch = true;
        }
        if (input.getDescription() != null) { patch.setDescription(input.getDescription()); hasPatch = true; }
        if (input.getSortOrder() != null) { patch.setSortOrder(input.getSortOrder()); hasPatch = true; }
        if (hasPatch) districtMapper.updateById(patch);
        return getDistrict(mapId, districtId);
    }

    @Override
    @Transactional
    public void deleteDistrict(Long mapId, Long districtId) {
        requireDistrict(mapId, districtId);
        cellMapper.update(null, Wrappers.lambdaUpdate(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, mapId)
                .eq(SettlementMapCell::getDistrictId, districtId)
                .set(SettlementMapCell::getDistrictId, null));
        districtMapper.deleteById(districtId);
    }

    private SettlementDistrict requireDistrict(Long mapId, Long districtId) {
        SettlementDistrict district = districtId == null ? null : districtMapper.selectById(districtId);
        if (district == null || !mapId.equals(district.getMapId())) {
            throw new IllegalArgumentException("区划不存在或不属于该地图：" + districtId);
        }
        return district;
    }

    private void checkDistrictName(Long mapId, String name, Long excludeId) {
        for (SettlementDistrict d : districtMapper.selectList(Wrappers.lambdaQuery(SettlementDistrict.class)
                .eq(SettlementDistrict::getMapId, mapId)
                .eq(SettlementDistrict::getName, name))) {
            if (excludeId == null || !excludeId.equals(d.getId())) {
                throw new IllegalArgumentException("区划名称已存在：" + name);
            }
        }
    }

    private void fillDistrictCounts(Long mapId, List<SettlementDistrict> districts) {
        if (districts == null || districts.isEmpty()) return;
        Map<Long, Long> counts = new HashMap<>();
        for (SettlementMapCell cell : cellMapper.selectList(Wrappers.lambdaQuery(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, mapId)
                .isNotNull(SettlementMapCell::getDistrictId)
                .select(SettlementMapCell::getId, SettlementMapCell::getDistrictId))) {
            counts.merge(cell.getDistrictId(), 1L, Long::sum);
        }
        districts.forEach(d -> d.setCellCount(counts.getOrDefault(d.getId(), 0L)));
    }

    @Override
    public Map<String, Object> stats(Long mapId) {
        SettlementMap map = requireMap(mapId);
        long total = cellMapper.selectCount(Wrappers.lambdaQuery(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, mapId));
        long occupied = cellMapper.selectCount(Wrappers.lambdaQuery(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, mapId)
                .isNotNull(SettlementMapCell::getInstanceId));
        long buildingCount = buildingMapper.selectCount(Wrappers.lambdaQuery(SettlementBuilding.class)
                .eq(SettlementBuilding::getMapId, mapId));
        long districtCount = districtMapper.selectCount(Wrappers.lambdaQuery(SettlementDistrict.class)
                .eq(SettlementDistrict::getMapId, mapId));
        Map<String, Object> result = new HashMap<>();
        result.put("mapId", mapId);
        result.put("totalCells", total);
        result.put("occupiedCells", occupied);
        result.put("emptyCells", total - occupied);
        result.put("buildingCount", buildingCount);
        result.put("districtCount", districtCount);
        result.put("cols", map.getCols());
        result.put("rows", map.getRowCount());
        return result;
    }

    // ---------------- 内部辅助 ----------------

    /** 半径 R 的同心六边形全部 axial 偏移 */
    private static int[][] buildRingOffsets() {
        List<int[]> list = new ArrayList<>();
        for (int dq = -RING_RADIUS; dq <= RING_RADIUS; dq++) {
            for (int dr = -RING_RADIUS; dr <= RING_RADIUS; dr++) {
                if (hexDistance(dq, dr) <= RING_RADIUS) list.add(new int[]{dq, dr});
            }
        }
        return list.toArray(new int[0][]);
    }

    private static int hexDistance(int q, int r) {
        return (Math.abs(q) + Math.abs(r) + Math.abs(q + r)) / 2;
    }

    /** odd-r -> axial */
    private static int[] toAxial(int col, int row) {
        return new int[]{col - (row - Math.floorMod(row, 2)) / 2, row};
    }

    /** axial -> odd-r */
    private static int[] toOddR(int q, int r) {
        return new int[]{q + (r - Math.floorMod(r, 2)) / 2, r};
    }

    /** 世界 odd-r 地块 -> 本地块中心的 axial 坐标 */
    private static int[] blockCenter(int worldCol, int worldRow) {
        int[] a = toAxial(worldCol, worldRow);
        return new int[]{MC_A * a[0] + MC_B * a[1], MC_C * a[0] + MC_D * a[1]};
    }

    /** 六环子格的临时本地坐标 */
    private static class LocalCell {
        final int col;
        final int row;
        final int worldCol;
        final int worldRow;
        final int subQ;
        final int subR;
        final String terrain;
        final String landform;
        final int riverEdges;
        final Long instanceId;
        final Long districtId;

        LocalCell(int col, int row, int worldCol, int worldRow, int subQ, int subR,
                  String terrain, String landform, int riverEdges, Long instanceId, Long districtId) {
            this.col = col;
            this.row = row;
            this.worldCol = worldCol;
            this.worldRow = worldRow;
            this.subQ = subQ;
            this.subR = subR;
            this.terrain = terrain;
            this.landform = landform;
            this.riverEdges = riverEdges;
            this.instanceId = instanceId;
            this.districtId = districtId;
        }
    }

    private List<HexTile> worldTiles(Long worldId, Long settlementId) {
        return hexTileMapper.selectList(Wrappers.lambdaQuery(HexTile.class)
                .eq(HexTile::getWorldId, worldId)
                .eq(HexTile::getSettlementId, settlementId)
                .orderByAsc(HexTile::getRowNo)
                .orderByAsc(HexTile::getCol));
    }

    private int subdivisionOf(SettlementMap map) {
        Integer sub = map == null ? null : map.getSubdivision();
        return sub == null || sub < 1 ? 1 : sub;
    }

    private String cellModeOf(SettlementMap map) {
        String mode = map == null ? null : map.getCellMode();
        return mode == null ? MODE_SQUARE : mode;
    }

    private int[] gridOf(HexSettlement settlement) {
        String type = settlement == null ? null : settlement.getType();
        return GRID_BY_TYPE.getOrDefault(
                StringUtils.hasText(type) ? type.toUpperCase(Locale.ROOT) : "VILLAGE",
                new int[]{3, 3});
    }

    /** 世界预设布局：原点对齐偶数行，避免 odd-r 形状镜像 */
    private void applyWorldOrigin(SettlementMap map, List<HexTile> tiles) {
        int minCol = tiles.get(0).getCol();
        int minRow = tiles.get(0).getRowNo();
        for (HexTile t : tiles) {
            minCol = Math.min(minCol, t.getCol());
            minRow = Math.min(minRow, t.getRowNo());
        }
        map.setOriginCol(minCol);
        map.setOriginRow(minRow - Math.floorMod(minRow, 2));
        map.setLayoutSource("WORLD");
    }

    /** 读取当前建筑归属，精确到六环子格（key = wc:wr:subQ:subR） */
    private Map<String, Long> assignmentsByWorld(Long mapId) {
        Map<String, Long> result = new HashMap<>();
        for (SettlementMapCell cell : cellMapper.selectList(Wrappers.lambdaQuery(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, mapId))) {
            if (cell.getInstanceId() != null && cell.getWorldCol() != null && cell.getWorldRow() != null
                    && cell.getSubQ() != null && cell.getSubR() != null) {
                result.put(cell.getWorldCol() + ":" + cell.getWorldRow() + ":"
                        + cell.getSubQ() + ":" + cell.getSubR(), cell.getInstanceId());
            }
        }
        return result;
    }

    /** 读取当前区划归属，精确到六环子格（key = wc:wr:subQ:subR） */
    private Map<String, Long> districtAssignmentsByWorld(Long mapId) {
        Map<String, Long> result = new HashMap<>();
        for (SettlementMapCell cell : cellMapper.selectList(Wrappers.lambdaQuery(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, mapId))) {
            if (cell.getDistrictId() != null && cell.getWorldCol() != null && cell.getWorldRow() != null
                    && cell.getSubQ() != null && cell.getSubR() != null) {
                result.put(cell.getWorldCol() + ":" + cell.getWorldRow() + ":"
                        + cell.getSubQ() + ":" + cell.getSubR(), cell.getDistrictId());
            }
        }
        return result;
    }

    /** 按世界地块写入六环子格，返回实际保留下来的建筑实例 */
    private Set<Long> writeWorldCells(SettlementMap map, List<HexTile> tiles,
                                      Map<String, Long> assignments, Map<String, Long> blockAssignments,
                                      Map<String, Long> districtAssignments) {
        List<LocalCell> raw = new ArrayList<>(tiles.size() * RING_OFFSETS.length);
        for (HexTile tile : tiles) {
            String blockKey = tile.getCol() + ":" + tile.getRowNo();
            Long blockInstance = blockAssignments.get(blockKey);
            int[] center = blockCenter(tile.getCol(), tile.getRowNo());
            int riverEdges = tile.getRiverEdges() == null ? 0 : tile.getRiverEdges();
            for (int[] off : RING_OFFSETS) {
                int[] local = toOddR(center[0] + off[0], center[1] + off[1]);
                String key = blockKey + ":" + off[0] + ":" + off[1];
                Long instanceId = assignments.get(key);
                if (instanceId == null) instanceId = blockInstance;
                Long districtId = districtAssignments.get(key);
                raw.add(new LocalCell(local[0], local[1], tile.getCol(), tile.getRowNo(),
                        off[0], off[1], tile.getTerrain(), tile.getLandform(), riverEdges,
                        instanceId, districtId));
            }
        }
        return flushCells(map, raw);
    }

    /** 无世界占格时按默认网格生成六环（逻辑格以 odd-r 世界坐标处理） */
    private Set<Long> writeGridCells(SettlementMap map, int gridCols, int gridRows,
                                     Map<String, Long> blockAssignments) {
        List<LocalCell> raw = new ArrayList<>(gridCols * gridRows * RING_OFFSETS.length);
        for (int row = 0; row < gridRows; row++) {
            for (int col = 0; col < gridCols; col++) {
                Long blockInstance = blockAssignments.get(col + ":" + row);
                int[] center = blockCenter(col, row);
                for (int[] off : RING_OFFSETS) {
                    int[] local = toOddR(center[0] + off[0], center[1] + off[1]);
                    raw.add(new LocalCell(local[0], local[1], col, row, off[0], off[1],
                            null, null, 0, blockInstance, null));
                }
            }
        }
        return flushCells(map, raw);
    }

    /** 归一化本地坐标（行偏移必须为偶数以保持 odd-r 奇偶），批量写入格子并更新地图范围 */
    private Set<Long> flushCells(SettlementMap map, List<LocalCell> raw) {
        if (raw.isEmpty()) {
            map.setCols(0);
            map.setRowCount(0);
            return new HashSet<>();
        }
        int minCol = Integer.MAX_VALUE, maxCol = Integer.MIN_VALUE;
        int minRow = Integer.MAX_VALUE, maxRow = Integer.MIN_VALUE;
        for (LocalCell c : raw) {
            minCol = Math.min(minCol, c.col);
            maxCol = Math.max(maxCol, c.col);
            minRow = Math.min(minRow, c.row);
            maxRow = Math.max(maxRow, c.row);
        }
        int colShift = minCol;
        int rowShift = minRow - Math.floorMod(minRow, 2);
        map.setCols(maxCol - colShift + 1);
        map.setRowCount(maxRow - rowShift + 1);

        List<SettlementMapCell> cells = new ArrayList<>(raw.size());
        Set<Long> kept = new HashSet<>();
        for (LocalCell c : raw) {
            SettlementMapCell cell = new SettlementMapCell();
            cell.setMapId(map.getId());
            cell.setCol(c.col - colShift);
            cell.setRowNo(c.row - rowShift);
            cell.setWorldCol(c.worldCol);
            cell.setWorldRow(c.worldRow);
            cell.setSubQ(c.subQ);
            cell.setSubR(c.subR);
            cell.setTerrain(c.terrain);
            cell.setLandform(c.landform);
            cell.setRiverEdges(c.riverEdges);
            cell.setInstanceId(c.instanceId);
            cell.setDistrictId(c.districtId);
            if (c.instanceId != null) kept.add(c.instanceId);
            cells.add(cell);
        }
        for (int i = 0; i < cells.size(); i += 500) {
            cellMapper.batchInsert(cells.subList(i, Math.min(cells.size(), i + 500)));
        }
        return kept;
    }

    private SettlementBuilding getBuilding(Long mapId, Long instanceId) {
        SettlementBuilding b = requireInstance(mapId, instanceId);
        fillBuildingInfo(mapId, List.of(b));
        return b;
    }

    private void applyCells(SettlementMap map, Long instanceId, List<CellRef> cells, boolean skipOccupied) {
        Set<String> seen = new HashSet<>();
        for (CellRef c : cells) {
            checkCell(map, c.getCol(), c.getRow());
            String key = c.getCol() + ":" + c.getRow();
            if (!seen.add(key)) continue;
            SettlementMapCell cell = findCell(map.getId(), c);
            if (cell == null) continue;
            if (skipOccupied && cell.getInstanceId() != null) continue;
            cell.setInstanceId(instanceId);
            cellMapper.updateById(cell);
        }
    }

    private SettlementMapCell findCell(Long mapId, CellRef c) {
        return cellMapper.selectOne(Wrappers.lambdaQuery(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, mapId)
                .eq(SettlementMapCell::getCol, c.getCol())
                .eq(SettlementMapCell::getRowNo, c.getRow()));
    }

    private List<CellRef> normalizeCells(List<CellRef> cells) {
        if (cells == null) return null;
        if (cells.size() > CELL_LIMIT) throw new IllegalArgumentException("单次最多提交 " + CELL_LIMIT + " 个格子");
        List<CellRef> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (CellRef c : cells) {
            if (c == null || c.getCol() == null || c.getRow() == null) {
                throw new IllegalArgumentException("格子缺少行列坐标");
            }
            String key = c.getCol() + ":" + c.getRow();
            if (seen.add(key)) result.add(c);
        }
        return result;
    }

    private String normalizeColor(String color, Building library) {
        String value = StringUtils.hasText(color) ? color.trim() : "#d8b45a";
        if (!COLOR.matcher(value).matches()) throw new IllegalArgumentException("颜色必须是 #RRGGBB 格式");
        return value;
    }

    private String clean(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void fillSettlementInfo(List<SettlementMap> maps) {
        if (maps == null || maps.isEmpty()) return;
        Map<Long, HexSettlement> cache = new HashMap<>();
        for (SettlementMap map : maps) {
            HexSettlement s = cache.computeIfAbsent(map.getSettlementId(), id -> settlementMapper.selectById(id));
            if (s != null) {
                map.setSettlementName(s.getName());
                map.setSettlementType(s.getType());
            }
        }
    }

    private void fillBuildingInfo(Long mapId, List<SettlementBuilding> list) {
        if (list == null || list.isEmpty()) return;
        Map<Long, String> names = new HashMap<>();
        Map<Long, String> categories = new HashMap<>();
        for (SettlementBuilding b : list) {
            if (b.getBuildingId() != null) {
                Building lib = names.containsKey(b.getBuildingId()) ? null : buildingLibraryMapper.selectById(b.getBuildingId());
                if (lib != null) {
                    names.put(b.getBuildingId(), lib.getName());
                    categories.put(b.getBuildingId(), lib.getCategory());
                }
                b.setBuildingName(names.get(b.getBuildingId()));
                b.setBuildingCategory(categories.get(b.getBuildingId()));
            } else {
                // 自定义建筑的名称/颜色/符号直接存在实例上
                b.setBuildingName(b.getLabel());
                b.setBuildingCategory("自定义");
            }
        }
        List<SettlementMapCell> cells = cellMapper.selectList(Wrappers.lambdaQuery(SettlementMapCell.class)
                .eq(SettlementMapCell::getMapId, mapId)
                .isNotNull(SettlementMapCell::getInstanceId)
                .orderByAsc(SettlementMapCell::getRowNo)
                .orderByAsc(SettlementMapCell::getCol));
        Map<Long, List<CellRef>> byInstance = new HashMap<>();
        for (SettlementMapCell cell : cells) {
            byInstance.computeIfAbsent(cell.getInstanceId(), k -> new ArrayList<>())
                    .add(new CellRef(cell.getCol(), cell.getRowNo()));
        }
        for (SettlementBuilding b : list) {
            b.setCells(byInstance.getOrDefault(b.getId(), new ArrayList<>()));
        }
    }

    private SettlementMap requireMap(Long mapId) {
        SettlementMap map = mapId == null ? null : mapMapper.selectById(mapId);
        if (map == null) throw new IllegalArgumentException("定居点地图不存在：" + mapId);
        return map;
    }

    private SettlementBuilding requireInstance(Long mapId, Long instanceId) {
        SettlementBuilding b = instanceId == null ? null : buildingMapper.selectById(instanceId);
        if (b == null || !mapId.equals(b.getMapId())) {
            throw new IllegalArgumentException("建筑实例不存在或不属于该地图：" + instanceId);
        }
        return b;
    }

    private HexSettlement requireSettlement(Long worldId, Long settlementId) {
        HexSettlement s = settlementId == null ? null : settlementMapper.selectById(settlementId);
        if (s == null || !worldId.equals(s.getWorldId())) {
            throw new IllegalArgumentException("定居点不存在或不属于该世界：" + settlementId);
        }
        return s;
    }

    private void checkCell(SettlementMap map, int col, int row) {
        if (col < 0 || col >= map.getCols() || row < 0 || row >= map.getRowCount()) {
            throw new IllegalArgumentException("格子坐标越界：(" + col + "," + row + ")");
        }
    }
}
