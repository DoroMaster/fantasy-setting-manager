package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.dto.HexSettlementTilesRequest;
import com.fantasy.world.dto.HexTileUpdate;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.HexSettlement;
import com.fantasy.world.entity.HexTile;
import com.fantasy.world.entity.HexWorld;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.mapper.HexSettlementMapper;
import com.fantasy.world.mapper.HexTileMapper;
import com.fantasy.world.mapper.HexWorldMapper;
import com.fantasy.world.service.HexSettlementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 定居点业务实现。
 *
 * <p>定居点按规模分为 VILLAGE / TOWN / CITY / CITY_CLUSTER，可覆盖多个地块；
 * 归属更新使用专用 UPDATE，绝不覆盖地块自身的地形 / 地貌 / 资源。</p>
 */
@Service
@RequiredArgsConstructor
public class HexSettlementServiceImpl implements HexSettlementService {

    private static final int BATCH_LIMIT = 300;
    private static final Set<String> TYPES = Set.of("VILLAGE", "TOWN", "CITY", "CITY_CLUSTER");
    private static final Pattern COLOR = Pattern.compile("^#[0-9a-fA-F]{6}$");
    private static final Map<String, String> TYPE_COLORS = Map.of(
            "VILLAGE", "#a8875c",
            "TOWN", "#c99a4e",
            "CITY", "#cf6d4a",
            "CITY_CLUSTER", "#a163b5"
    );

    private final HexWorldMapper worldMapper;
    private final HexSettlementMapper settlementMapper;
    private final HexTileMapper tileMapper;
    private final FactionMapper factionMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<HexSettlement> listSettlements(Long worldId) {
        requireWorld(worldId);
        List<HexSettlement> list = settlementMapper.selectList(Wrappers.lambdaQuery(HexSettlement.class)
                .eq(HexSettlement::getWorldId, worldId)
                .orderByAsc(HexSettlement::getSortOrder)
                .orderByAsc(HexSettlement::getId));
        Map<Long, Long> counts = countMembers(worldId);
        list.forEach(s -> s.setTileCount(counts.getOrDefault(s.getId(), 0L)));
        return list;
    }

    @Override
    public HexSettlement getSettlement(Long worldId, Long settlementId) {
        HexSettlement settlement = requireSettlement(worldId, settlementId);
        settlement.setTileCount(countMembers(worldId).getOrDefault(settlement.getId(), 0L));
        return settlement;
    }

    @Override
    @Transactional
    public HexSettlement createSettlement(Long worldId, HexSettlement input) {
        requireWorld(worldId);
        List<HexSettlement> existing = listSettlements(worldId);
        String name = StringUtils.hasText(input.getName()) ? input.getName().trim() : "新定居点 " + (existing.size() + 1);
        checkName(worldId, name, null);
        if (name.length() > 100) throw new IllegalArgumentException("定居点名称不能超过 100 个字符");

        HexSettlement settlement = new HexSettlement();
        settlement.setWorldId(worldId);
        settlement.setName(name);
        String type = StringUtils.hasText(input.getType()) ? input.getType().trim().toUpperCase(Locale.ROOT) : "VILLAGE";
        checkType(type);
        settlement.setType(type);
        String color = StringUtils.hasText(input.getColor()) ? input.getColor().trim() : TYPE_COLORS.get(type);
        checkColor(color);
        settlement.setColor(color);
        settlement.setCode(clean(input.getCode()));
        settlement.setDescription(input.getDescription());
        settlement.setFactionId(input.getFactionId() != null && input.getFactionId() > 0 ? input.getFactionId() : null);
        int maxSort = 0;
        for (HexSettlement s : existing) if (s.getSortOrder() != null) maxSort = Math.max(maxSort, s.getSortOrder());
        settlement.setSortOrder(input.getSortOrder() != null ? input.getSortOrder() : maxSort + 1);
        if (settlement.getFactionId() != null) requireFaction(settlement.getFactionId());
        settlementMapper.insert(settlement);
        return getSettlement(worldId, settlement.getId());
    }

    @Override
    @Transactional
    public HexSettlement updateSettlement(Long worldId, Long settlementId, HexSettlement input) {
        requireWorld(worldId);
        HexSettlement existing = requireSettlement(worldId, settlementId);
        if (input == null) return existing;
        HexSettlement patch = new HexSettlement();
        patch.setId(settlementId);

        if (input.getName() != null) {
            String name = input.getName().trim();
            if (!StringUtils.hasText(name)) throw new IllegalArgumentException("定居点名称不能为空");
            if (name.length() > 100) throw new IllegalArgumentException("定居点名称不能超过 100 个字符");
            checkName(worldId, name, settlementId);
            patch.setName(name);
        }
        if (input.getCode() != null) patch.setCode(clean(input.getCode()));
        if (input.getType() != null) {
            String type = input.getType().trim().toUpperCase(Locale.ROOT);
            checkType(type);
            patch.setType(type);
        }
        if (input.getColor() != null) {
            String color = input.getColor().trim();
            checkColor(color);
            patch.setColor(color);
        }
        if (input.getFactionId() != null) {
            long factionId = input.getFactionId();
            if (factionId == 0) {
                patch.setFactionId(null);
            } else {
                requireFaction(factionId);
                patch.setFactionId(factionId);
            }
        }
        if (input.getDescription() != null) patch.setDescription(input.getDescription());
        if (input.getSortOrder() != null) patch.setSortOrder(input.getSortOrder());
        settlementMapper.updateById(patch);
        return getSettlement(worldId, settlementId);
    }

    @Override
    @Transactional
    public void deleteSettlement(Long worldId, Long settlementId) {
        requireSettlement(worldId, settlementId);
        tileMapper.update(null, Wrappers.lambdaUpdate(HexTile.class)
                .eq(HexTile::getWorldId, worldId)
                .eq(HexTile::getSettlementId, settlementId)
                .set(HexTile::getSettlementId, null));
        settlementMapper.deleteById(settlementId);
    }

    @Override
    @Transactional
    public int updateSettlementTiles(Long worldId, Long settlementId, HexSettlementTilesRequest request) {
        HexWorld world = requireWorld(worldId);
        requireSettlement(worldId, settlementId);
        if (request == null || request.getTiles() == null || request.getTiles().isEmpty()) {
            throw new IllegalArgumentException("成员地块不能为空");
        }
        String mode = request.getMode() == null ? "" : request.getMode().trim().toUpperCase(Locale.ROOT);
        if (!"ADD".equals(mode) && !"REMOVE".equals(mode)) {
            throw new IllegalArgumentException("mode 只能是 ADD 或 REMOVE");
        }
        if (request.getTiles().size() > BATCH_LIMIT) {
            throw new IllegalArgumentException("单次最多提交 " + BATCH_LIMIT + " 个地块");
        }
        Map<String, HexTileUpdate> unique = new LinkedHashMap<>();
        for (HexTileUpdate tile : request.getTiles()) {
            if (tile == null || tile.getCol() == null || tile.getRow() == null) {
                throw new IllegalArgumentException("地块缺少行列坐标");
            }
            checkCell(world, tile.getCol(), tile.getRow());
            unique.put(tile.getCol() + ":" + tile.getRow(), tile);
        }
        List<HexTileUpdate> tiles = new ArrayList<>(unique.values());
        if ("ADD".equals(mode)) {
            int updated = tileMapper.assignSettlementBatch(worldId, settlementId, tiles);
            if (updated != tiles.size()) {
                throw new IllegalArgumentException("部分地块不存在，已回滚本次划入");
            }
        } else {
            tileMapper.unassignSettlementBatch(worldId, settlementId, tiles);
        }
        return tiles.size();
    }

    @Override
    public Map<String, Object> stats(Long worldId, Long settlementId) {
        HexWorld world = requireWorld(worldId);
        HexSettlement settlement = requireSettlement(worldId, settlementId);
        List<HexTile> tiles = tileMapper.selectList(Wrappers.lambdaQuery(HexTile.class)
                .eq(HexTile::getWorldId, worldId)
                .eq(HexTile::getSettlementId, settlementId)
                .select(HexTile::getTerrain, HexTile::getResources));
        Map<String, Long> terrain = new HashMap<>();
        Map<String, Long> resource = new HashMap<>();
        for (HexTile tile : tiles) {
            terrain.merge(tile.getTerrain(), 1L, Long::sum);
            for (String code : parseResources(tile.getResources())) resource.merge(code, 1L, Long::sum);
        }
        int worldTiles = world.getCols() * world.getRowCount();
        Map<String, Object> result = new HashMap<>();
        result.put("settlementId", settlementId);
        result.put("name", settlement.getName());
        result.put("tileCount", tiles.size());
        result.put("worldTileCount", worldTiles);
        result.put("share", worldTiles == 0 ? 0d : (double) tiles.size() / worldTiles);
        result.put("terrain", terrain);
        result.put("resources", resource);
        return result;
    }

    private Map<Long, Long> countMembers(Long worldId) {
        Map<Long, Long> counts = new HashMap<>();
        for (Map<String, Object> row : tileMapper.countBySettlement(worldId)) {
            Object id = row.get("settlementId");
            Object count = row.get("tileCount");
            if (id instanceof Number && count instanceof Number) {
                counts.put(((Number) id).longValue(), ((Number) count).longValue());
            }
        }
        return counts;
    }

    private HexWorld requireWorld(Long id) {
        HexWorld world = id == null ? null : worldMapper.selectById(id);
        if (world == null) throw new IllegalArgumentException("世界不存在：" + id);
        return world;
    }

    private HexSettlement requireSettlement(Long worldId, Long settlementId) {
        HexSettlement settlement = settlementId == null ? null : settlementMapper.selectById(settlementId);
        if (settlement == null || !worldId.equals(settlement.getWorldId())) {
            throw new IllegalArgumentException("定居点不存在或不属于该世界：" + settlementId);
        }
        return settlement;
    }

    private void requireFaction(Long factionId) {
        Faction faction = factionMapper.selectById(factionId);
        if (faction == null) throw new IllegalArgumentException("阵营不存在：" + factionId);
    }

    private void checkName(Long worldId, String name, Long excludeId) {
        for (HexSettlement s : settlementMapper.selectList(Wrappers.lambdaQuery(HexSettlement.class)
                .eq(HexSettlement::getWorldId, worldId).eq(HexSettlement::getName, name))) {
            if (excludeId == null || !excludeId.equals(s.getId())) {
                throw new IllegalArgumentException("定居点名称已存在：" + name);
            }
        }
    }

    private void checkType(String type) {
        if (!TYPES.contains(type)) throw new IllegalArgumentException("不支持的定居点规模：" + type);
    }

    private void checkColor(String color) {
        if (!COLOR.matcher(color).matches()) throw new IllegalArgumentException("颜色必须是 #RRGGBB 格式");
    }

    private void checkCell(HexWorld world, int col, int row) {
        if (col < 0 || col >= world.getCols() || row < 0 || row >= world.getRowCount()) {
            throw new IllegalArgumentException("地块坐标越界：(" + col + "," + row + ")");
        }
    }

    private String clean(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Set<String> parseResources(String json) {
        Set<String> result = new HashSet<>();
        if (!StringUtils.hasText(json)) return result;
        try {
            JsonNode node = objectMapper.readTree(json);
            if (node.isArray()) {
                for (JsonNode item : node) {
                    if (item.isTextual() && StringUtils.hasText(item.asText())) result.add(item.asText());
                }
            }
            return result;
        } catch (Exception e) {
            return result;
        }
    }
}
