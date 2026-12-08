package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.dto.HexProvinceTilesRequest;
import com.fantasy.world.dto.HexTileUpdate;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.HexProvince;
import com.fantasy.world.entity.HexTile;
import com.fantasy.world.entity.HexWorld;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.mapper.HexProvinceMapper;
import com.fantasy.world.mapper.HexTileMapper;
import com.fantasy.world.mapper.HexWorldMapper;
import com.fantasy.world.service.HexProvinceService;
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
 * 行省业务实现。
 *
 * <p>行省只负责地块归属与展示属性；地形/地貌/资源完全由地块自己维护。
 * 陆地与海洋地块均可划入行省，同一行省可以混合包含两类地块。
 * 归属更新使用专用 UPDATE，绝不覆盖地块内容。</p>
 */
@Service
@RequiredArgsConstructor
public class HexProvinceServiceImpl implements HexProvinceService {

    private static final int BATCH_LIMIT = 300;
    private static final Set<String> TYPES = Set.of("PROVINCE", "CAPITAL", "AUTONOMY", "COLONY", "FRONTIER");
    /** 海域地形：行省允许包含陆地与海洋，统计按此拆分 */
    private static final Set<String> OCEAN_TERRAINS = Set.of("COAST", "DEEP_SEA", "TRENCH", "MID_OCEAN_RIDGE");
    private static final Pattern COLOR = Pattern.compile("^#[0-9a-fA-F]{6}$");
    private static final String[] PALETTE = {
            "#8f6fb0", "#4f9d9c", "#c97b5a", "#6d8fc4", "#b8a24e",
            "#7a9e5c", "#bd6d8c", "#5f8f6d", "#a97f4f", "#6f7fae"
    };

    private final HexWorldMapper worldMapper;
    private final HexProvinceMapper provinceMapper;
    private final HexTileMapper tileMapper;
    private final FactionMapper factionMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<HexProvince> listProvinces(Long worldId) {
        requireWorld(worldId);
        List<HexProvince> list = provinceMapper.selectList(Wrappers.lambdaQuery(HexProvince.class)
                .eq(HexProvince::getWorldId, worldId)
                .orderByAsc(HexProvince::getSortOrder)
                .orderByAsc(HexProvince::getId));
        Map<Long, Long> counts = countMembers(worldId);
        list.forEach(p -> p.setTileCount(counts.getOrDefault(p.getId(), 0L)));
        return list;
    }

    @Override
    public HexProvince getProvince(Long worldId, Long provinceId) {
        HexProvince province = requireProvince(worldId, provinceId);
        province.setTileCount(countMembers(worldId).getOrDefault(province.getId(), 0L));
        return province;
    }

    @Override
    @Transactional
    public HexProvince createProvince(Long worldId, HexProvince input) {
        requireWorld(worldId);
        List<HexProvince> existing = listProvinces(worldId);
        String name = StringUtils.hasText(input.getName()) ? input.getName().trim() : "新行省 " + (existing.size() + 1);
        checkName(worldId, name, null);
        if (name.length() > 100) throw new IllegalArgumentException("行省名称不能超过 100 个字符");

        HexProvince province = new HexProvince();
        province.setWorldId(worldId);
        province.setName(name);
        String type = StringUtils.hasText(input.getType()) ? input.getType().trim().toUpperCase(Locale.ROOT) : "PROVINCE";
        checkType(type);
        province.setType(type);
        String color = StringUtils.hasText(input.getColor()) ? input.getColor().trim() : PALETTE[existing.size() % PALETTE.length];
        checkColor(color);
        province.setColor(color);
        province.setCode(clean(input.getCode()));
        province.setDescription(input.getDescription());
        province.setFactionId(input.getFactionId() != null && input.getFactionId() > 0 ? input.getFactionId() : null);
        int maxSort = 0;
        for (HexProvince p : existing) if (p.getSortOrder() != null) maxSort = Math.max(maxSort, p.getSortOrder());
        province.setSortOrder(input.getSortOrder() != null ? input.getSortOrder() : maxSort + 1);
        if (province.getFactionId() != null) requireFaction(province.getFactionId());
        provinceMapper.insert(province);
        return getProvince(worldId, province.getId());
    }

    @Override
    @Transactional
    public HexProvince updateProvince(Long worldId, Long provinceId, HexProvince input) {
        requireWorld(worldId);
        HexProvince existing = requireProvince(worldId, provinceId);
        if (input == null) return existing;
        HexProvince patch = new HexProvince();
        patch.setId(provinceId);

        if (input.getName() != null) {
            String name = input.getName().trim();
            if (!StringUtils.hasText(name)) throw new IllegalArgumentException("行省名称不能为空");
            if (name.length() > 100) throw new IllegalArgumentException("行省名称不能超过 100 个字符");
            checkName(worldId, name, provinceId);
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
        provinceMapper.updateById(patch);
        return getProvince(worldId, provinceId);
    }

    @Override
    @Transactional
    public void deleteProvince(Long worldId, Long provinceId) {
        requireProvince(worldId, provinceId);
        tileMapper.update(null, Wrappers.lambdaUpdate(HexTile.class)
                .eq(HexTile::getWorldId, worldId)
                .eq(HexTile::getProvinceId, provinceId)
                .set(HexTile::getProvinceId, null));
        provinceMapper.deleteById(provinceId);
    }

    @Override
    @Transactional
    public int updateProvinceTiles(Long worldId, Long provinceId, HexProvinceTilesRequest request) {
        HexWorld world = requireWorld(worldId);
        requireProvince(worldId, provinceId);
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
            int updated = tileMapper.assignProvinceBatch(worldId, provinceId, tiles);
            if (updated != tiles.size()) {
                throw new IllegalArgumentException("部分地块不存在，已回滚本次划入");
            }
        } else {
            tileMapper.unassignProvinceBatch(worldId, provinceId, tiles);
        }
        return tiles.size();
    }

    @Override
    public Map<String, Object> stats(Long worldId, Long provinceId) {
        HexWorld world = requireWorld(worldId);
        HexProvince province = requireProvince(worldId, provinceId);
        List<HexTile> tiles = tileMapper.selectList(Wrappers.lambdaQuery(HexTile.class)
                .eq(HexTile::getWorldId, worldId)
                .eq(HexTile::getProvinceId, provinceId)
                .select(HexTile::getTerrain, HexTile::getResources));
        Map<String, Long> terrain = new HashMap<>();
        Map<String, Long> oceanTerrain = new HashMap<>();
        Map<String, Long> resource = new HashMap<>();
        int oceanTiles = 0;
        for (HexTile tile : tiles) {
            terrain.merge(tile.getTerrain(), 1L, Long::sum);
            if (OCEAN_TERRAINS.contains(tile.getTerrain())) {
                oceanTiles++;
                oceanTerrain.merge(tile.getTerrain(), 1L, Long::sum);
            }
            for (String code : parseResources(tile.getResources())) resource.merge(code, 1L, Long::sum);
        }
        int worldTiles = world.getCols() * world.getRowCount();
        Map<String, Object> result = new HashMap<>();
        result.put("provinceId", provinceId);
        result.put("name", province.getName());
        result.put("tileCount", tiles.size());
        result.put("worldTileCount", worldTiles);
        result.put("share", worldTiles == 0 ? 0d : (double) tiles.size() / worldTiles);
        result.put("landTiles", tiles.size() - oceanTiles);
        result.put("oceanTiles", oceanTiles);
        result.put("terrain", terrain);
        result.put("oceanTerrain", oceanTerrain);
        result.put("resources", resource);
        return result;
    }

    private Map<Long, Long> countMembers(Long worldId) {
        Map<Long, Long> counts = new HashMap<>();
        for (Map<String, Object> row : tileMapper.countByProvince(worldId)) {
            Object id = row.get("provinceId");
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

    private HexProvince requireProvince(Long worldId, Long provinceId) {
        HexProvince province = provinceId == null ? null : provinceMapper.selectById(provinceId);
        if (province == null || !worldId.equals(province.getWorldId())) {
            throw new IllegalArgumentException("行省不存在或不属于该世界：" + provinceId);
        }
        return province;
    }

    private void requireFaction(Long factionId) {
        Faction faction = factionMapper.selectById(factionId);
        if (faction == null) throw new IllegalArgumentException("阵营不存在：" + factionId);
    }

    private void checkName(Long worldId, String name, Long excludeId) {
        for (HexProvince p : provinceMapper.selectList(Wrappers.lambdaQuery(HexProvince.class)
                .eq(HexProvince::getWorldId, worldId).eq(HexProvince::getName, name))) {
            if (!name.equals(p.getName())) continue;
            if (excludeId == null || !excludeId.equals(p.getId())) {
                throw new IllegalArgumentException("行省名称已存在：" + name);
            }
        }
    }

    private void checkType(String type) {
        if (!TYPES.contains(type)) throw new IllegalArgumentException("不支持的行省类型：" + type);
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
