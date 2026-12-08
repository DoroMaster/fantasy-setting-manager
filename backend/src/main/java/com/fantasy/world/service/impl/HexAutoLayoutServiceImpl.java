package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.dto.HexTileUpdate;
import com.fantasy.world.entity.HexProvince;
import com.fantasy.world.entity.HexSettlement;
import com.fantasy.world.entity.HexTile;
import com.fantasy.world.mapper.HexProvinceMapper;
import com.fantasy.world.mapper.HexSettlementMapper;
import com.fantasy.world.mapper.HexTileMapper;
import com.fantasy.world.service.HexAutoLayoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

/**
 * 自动编组实现：陆地按地形显著性选种子、多源 Dijkstra 划省；近岸归陆省形成陆海混合，
 * 远洋归海省；定居点按适宜度选中心并向邻格扩张，四级规模互不重叠。
 *
 * <p>所有算法只依赖种子，同一世界尺寸与种子必定得到相同编组。</p>
 */
@Service
@RequiredArgsConstructor
public class HexAutoLayoutServiceImpl implements HexAutoLayoutService {

    private static final int BATCH_LIMIT = 300;
    private static final Set<String> OCEAN_TYPES = Set.of("COAST", "DEEP_SEA", "TRENCH", "MID_OCEAN_RIDGE");
    private static final Set<String> WATER_TYPES = Set.of("COAST", "DEEP_SEA", "TRENCH", "MID_OCEAN_RIDGE", "RIVER", "LAKE");

    private static final int[][] EVEN_NEIGHBORS = {
            {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {0, 1}, {1, 1}
    };
    private static final int[][] ODD_NEIGHBORS = {
            {-1, -1}, {0, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}
    };

    private static final Map<String, Double> LAND_ENTER = Map.of(
            "PLAIN", 1.0, "HILL", 1.45, "MOUNTAIN", 2.6, "VOLCANO", 2.8,
            "DESERT", 1.7, "SWAMP", 2.2, "ICE", 1.6, "RIVER", 2.0, "LAKE", 2.6
    );
    private static final Map<String, Double> LAND_WEIGHT = Map.of(
            "PLAIN", 0.25, "HILL", 0.55, "MOUNTAIN", 1.0, "VOLCANO", 1.0,
            "DESERT", 0.92, "SWAMP", 0.9, "ICE", 0.72, "RIVER", 0.62, "LAKE", 0.65
    );
    private static final Map<String, Double> LANDFORM_BOOST = Map.of(
            "FOREST", 0.28, "RAINFOREST", 0.34, "WOODLAND", 0.22,
            "SNOWCAP", 0.22, "GLACIER", 0.2, "STONE_FOREST", 0.18,
            "CRATER", 0.25, "LAVA_FIELD", 0.25, "WETLAND", 0.2, "REED", 0.16
    );
    private static final Map<String, Double> OCEAN_ENTER = Map.of(
            "COAST", 1.0, "DEEP_SEA", 2.4, "TRENCH", 3.4, "MID_OCEAN_RIDGE", 2.8
    );
    private static final Map<String, Double> OCEAN_WEIGHT = Map.of(
            "COAST", 0.3, "DEEP_SEA", 0.7, "TRENCH", 1.0, "MID_OCEAN_RIDGE", 0.9
    );
    private static final Map<String, Double> OCEAN_LANDFORM_BOOST = Map.of("REEF", 0.24, "ATOLL", 0.2);
    /** 陆省争夺海岸的预算：约两圈海岸，深海底留给海省 */
    private static final double LAND_REACH = 2.2;

    private static final String[] LAND_NAMES = {
            "苍野", "暮森", "翠林", "铁峰", "赤沙", "霜原", "长河", "银湾", "龙脊", "焰峰",
            "金穗", "幽篁", "云巅", "铜丘", "镜湖", "青莽", "孤屿", "沃原", "寒疆", "石门",
            "碧林", "玄峰", "川流", "海疆", "松涛", "旱海", "永冻", "云原", "深樾", "苍岭",
            "风丘", "平畴", "沧浪", "林海", "焦土", "流沙", "雪岭", "苇泽", "青岚", "茂林"
    };
    private static final String[] SEA_NAMES = {
            "裂谷", "幽渊", "溟渊", "沉星", "玄溟", "瀚海", "无垠", "深蓝",
            "归墟", "沧澜", "鲸歌", "星潮", "碧涛", "静海", "海岭", "晶脊",
            "赤岭", "涌泉", "星脊", "幽壑", "断渊", "云涛", "龙宫", "月汐"
    };
    private static final String[] ORIENTATIONS = {"东", "西", "南", "北", "中", "上", "下"};
    private static final String[] LAND_COLORS = {
            "#8f6fb0", "#4f9d9c", "#c97b5a", "#6d8fc4", "#b8a24e",
            "#7a9e5c", "#bd6d8c", "#5f8f6d", "#a97f4f", "#6f7fae"
    };
    private static final String[] SEA_COLORS = {
            "#4f8fa0", "#3f6f9c", "#35507c", "#4f9d8c", "#5b9aa8", "#4a78a6"
    };

    private static final Map<String, Double> SETTLEMENT_TERRAIN = Map.of(
            "PLAIN", 1.0, "HILL", 0.74, "RIVER", 0.62, "LAKE", 0.52,
            "DESERT", 0.18, "SWAMP", 0.12, "ICE", 0.06,
            "MOUNTAIN", 0.26, "VOLCANO", 0.14
    );
    private static final Map<String, Double> SETTLEMENT_LANDFORM = new HashMap<>();
    static {
        SETTLEMENT_LANDFORM.put("FOREST", 0.06);
        SETTLEMENT_LANDFORM.put("WOODLAND", 0.06);
        SETTLEMENT_LANDFORM.put("GRASSLAND", 0.08);
        SETTLEMENT_LANDFORM.put("WETLAND", 0.02);
        SETTLEMENT_LANDFORM.put("RAINFOREST", -0.08);
        SETTLEMENT_LANDFORM.put("STONE_FOREST", -0.06);
        SETTLEMENT_LANDFORM.put("SNOWCAP", -0.16);
        SETTLEMENT_LANDFORM.put("GLACIER", -0.18);
        SETTLEMENT_LANDFORM.put("CRATER", -0.16);
        SETTLEMENT_LANDFORM.put("LAVA_FIELD", -0.2);
        SETTLEMENT_LANDFORM.put("ASH_FIELD", -0.14);
        SETTLEMENT_LANDFORM.put("RAPIDS", -0.04);
        SETTLEMENT_LANDFORM.put("REEF", -0.1);
        SETTLEMENT_LANDFORM.put("ATOLL", -0.06);
    }
    private static final Set<String> PREMIUM_RESOURCES = Set.of(
            "IRON_ORE", "COAL", "GOLD", "MITHRIL", "SULFUR", "CRYSTAL", "OBSIDIAN", "SALT"
    );
    private static final String[] NAME_POOL = {
            "青篱", "金穗", "石门", "松涛", "幽篁", "赤炎", "沙海", "霜原", "铁冶", "逐风",
            "镜湖", "沧浪", "云巅", "黑曜", "砾城", "寒疆", "金窝", "牧云", "长野", "清川",
            "绿筠", "龙脊", "焦土", "瀚海", "雪境", "盐场", "骏原", "沃田", "碧波", "断岳"
    };
    private static final String[] SUFFIX = {"", "村", "镇", "城", "城市群"};
    private static final Map<String, String> TYPE_COLORS = Map.of(
            "VILLAGE", "#a8875c", "TOWN", "#c99a4e",
            "CITY", "#cf6d4a", "CITY_CLUSTER", "#a163b5"
    );
    private static final String[] RANK_NAMES = {"", "村庄", "乡镇", "城市", "城市群"};

    private final HexProvinceMapper provinceMapper;
    private final HexSettlementMapper settlementMapper;
    private final HexTileMapper tileMapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public Map<String, Object> generateProvinces(Long worldId, int cols, int rows, long seed) {
        provinceMapper.delete(Wrappers.lambdaQuery(HexProvince.class)
                .eq(HexProvince::getWorldId, worldId));
        int total = cols * rows;
        String[] terrain = new String[total];
        String[] landform = new String[total];
        for (HexTile tile : readTiles(worldId)) {
            int i = tile.getRowNo() * cols + tile.getCol();
            if (i >= 0 && i < total) {
                terrain[i] = tile.getTerrain();
                landform[i] = tile.getLandform();
            }
        }
        List<Integer> land = new ArrayList<>();
        List<Integer> ocean = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            if (terrain[i] == null) continue;
            (isOcean(terrain[i]) ? ocean : land).add(i);
        }
        if (land.isEmpty() && ocean.isEmpty()) {
            return Map.of("provinces", 0, "tiles", 0);
        }

        Random rng = new Random(seed ^ 0x5DEECE66DL);
        int landSeedCount = clamp((int) Math.round(land.size() / 180.0), 1, 48);
        int seaSeedCount = clamp((int) Math.round(ocean.size() / 450.0), 0, 20);
        List<Integer> landSeeds = pickSeeds(land, terrain, landform, cols, landSeedCount, rng, null);
        Map<Integer, Integer> landDistance = ocean.isEmpty() ? Map.of() : distanceToLand(ocean, cols, rows);
        List<Integer> seaSeeds = seaSeedCount == 0 ? List.of()
                : pickSeeds(ocean, terrain, landform, cols, seaSeedCount, rng, landDistance);

        int[] owner = new int[total];
        assignLand(owner, land, terrain, cols, rows, landSeeds);
        fillLandGaps(owner, terrain, cols, rows);
        assignOcean(owner, terrain, cols, rows, landSeeds, seaSeeds);
        fillAllGaps(owner, terrain, cols, rows);

        Map<Integer, List<Integer>> landGroups = new TreeMap<>();
        Map<Integer, List<Integer>> seaGroups = new TreeMap<>();
        for (int i = 0; i < total; i++) {
            if (owner[i] > 0) landGroups.computeIfAbsent(owner[i], ignored -> new ArrayList<>()).add(i);
            else if (owner[i] < 0) seaGroups.computeIfAbsent(-owner[i], ignored -> new ArrayList<>()).add(i);
        }
        List<int[]> sortedLand = sortedGroups(landGroups);
        Set<String> usedNames = new HashSet<>();
        int sortOrder = 0;
        int memberCount = 0;
        int largest = sortedLand.isEmpty() ? -1 : sortedLand.get(0)[0];

        for (int[] entry : sortedLand) {
            List<Integer> members = landGroups.get(entry[0]);
            if (members.isEmpty()) continue;
            String name = uniqueName(LAND_NAMES, "行省", sortOrder, usedNames);
            String category = dominantCategory(members, terrain, landform, false);
            HexProvince province = new HexProvince();
            province.setWorldId(worldId);
            province.setName(name);
            province.setType(entry[0] == largest ? "CAPITAL" : (members.size() < 40 ? "FRONTIER" : "PROVINCE"));
            province.setColor(LAND_COLORS[sortOrder % LAND_COLORS.length]);
            province.setDescription(String.format(Locale.ROOT,
                    "以%s为主的自然行省，%d 地块；按种子自动生成。", category, members.size()));
            province.setSortOrder(++sortOrder);
            provinceMapper.insert(province);
            assignMembers(worldId, province.getId(), members, cols, true);
            memberCount += members.size();
        }
        for (Map.Entry<Integer, List<Integer>> entry : seaGroups.entrySet()) {
            List<Integer> members = entry.getValue();
            if (members.isEmpty()) continue;
            String name = uniqueName(SEA_NAMES, "海省", sortOrder, usedNames);
            String category = dominantCategory(members, terrain, landform, true);
            HexProvince province = new HexProvince();
            province.setWorldId(worldId);
            province.setName(name);
            province.setType(members.size() < 40 ? "FRONTIER" : "PROVINCE");
            province.setColor(SEA_COLORS[sortOrder % SEA_COLORS.length]);
            province.setDescription(String.format(Locale.ROOT,
                    "以%s为主的海域行省，%d 地块；按种子自动生成。", category, members.size()));
            province.setSortOrder(++sortOrder);
            provinceMapper.insert(province);
            assignMembers(worldId, province.getId(), members, cols, true);
            memberCount += members.size();
        }
        return Map.of("provinces", sortOrder, "tiles", memberCount);
    }

    @Override
    @Transactional
    public Map<String, Object> generateSettlements(Long worldId, int cols, int rows, long seed) {
        settlementMapper.delete(Wrappers.lambdaQuery(HexSettlement.class)
                .eq(HexSettlement::getWorldId, worldId));
        int total = cols * rows;
        String[] terrain = new String[total];
        String[] landform = new String[total];
        List<Set<String>> resources = new ArrayList<>(total);
        for (int i = 0; i < total; i++) resources.add(new HashSet<>());
        for (HexTile tile : readTiles(worldId)) {
            int i = tile.getRowNo() * cols + tile.getCol();
            if (i < 0 || i >= total) continue;
            terrain[i] = tile.getTerrain();
            landform[i] = tile.getLandform();
            resources.set(i, parseResources(tile.getResources()));
        }
        List<Integer> land = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            if (terrain[i] != null && !isOcean(terrain[i])) land.add(i);
        }
        if (land.isEmpty()) return Map.of("settlements", 0, "tiles", 0);

        int count = clamp((int) Math.round(land.size() / 70.0), 4, 120);
        int clusters = Math.max(1, count / 40);
        int cities = Math.max(2, count / 10);
        int towns = Math.max(4, count / 4);
        if (clusters + cities + towns > count - 1) {
            towns = Math.max(1, count - clusters - cities - 1);
        }
        int villages = Math.max(1, count - clusters - cities - towns);
        List<Integer> ranks = new ArrayList<>();
        addRanks(ranks, 4, clusters);
        addRanks(ranks, 3, cities);
        addRanks(ranks, 2, towns);
        addRanks(ranks, 1, villages);

        Random rng = new Random(seed ^ 0xC2B2AE35L);
        boolean[] used = new boolean[total];
        List<Integer> centers = new ArrayList<>();
        Set<String> usedNames = new HashSet<>();
        int sortOrder = 0;
        int memberCount = 0;

        for (int rank : ranks) {
            int minDistance = rank == 4 ? 14 : rank == 3 ? 9 : rank == 2 ? 5 : 3;
            Integer center = pickCenter(land, centers, terrain, landform, resources,
                    cols, rows, used, minDistance, rng);
            if (center == null) continue;
            int target = rank == 4 ? 13 + rng.nextInt(6)
                    : rank == 3 ? 7 + rng.nextInt(5)
                    : rank == 2 ? 4 + rng.nextInt(3) : 2 + rng.nextInt(2);
            List<Integer> members = growMembers(center, target, land, terrain, landform,
                    resources, cols, rows, used);
            if (members.isEmpty()) continue;
            members.forEach(i -> used[i] = true);
            centers.add(center);

            String type = rank == 4 ? "CITY_CLUSTER" : rank == 3 ? "CITY" : rank == 2 ? "TOWN" : "VILLAGE";
            String name = uniqueName(NAME_POOL, SUFFIX[rank], sortOrder, usedNames);
            HexSettlement settlement = new HexSettlement();
            settlement.setWorldId(worldId);
            settlement.setName(name);
            settlement.setType(type);
            settlement.setColor(TYPE_COLORS.get(type));
            settlement.setDescription(String.format(Locale.ROOT,
                    "按种子自动生成的%s，中心位于 (%d,%d)，共 %d 地块。",
                    RANK_NAMES[rank], center % cols, center / cols, members.size()));
            settlement.setSortOrder(++sortOrder);
            settlementMapper.insert(settlement);
            assignMembers(worldId, settlement.getId(), members, cols, false);
            memberCount += members.size();
        }
        return Map.of("settlements", sortOrder, "tiles", memberCount);
    }

    // ------------------------------------------------------------------ 行省算法

    private List<Integer> pickSeeds(List<Integer> cells, String[] terrain, String[] landform,
                                    int cols, int k, Random rng, Map<Integer, Integer> landDistance) {
        List<Integer> result = new ArrayList<>();
        if (cells.isEmpty() || k <= 0) return result;
        Map<Integer, Double> weights = new HashMap<>();
        for (int i : cells) weights.put(i, significance(terrain[i], landform[i]));
        int first = cells.get(0);
        double bestFirst = -1;
        for (int i : cells) {
            double remote = landDistance == null ? 0 : Math.min(landDistance.getOrDefault(i, 0), 12) / 12.0 * 0.7;
            double score = remote + weights.get(i) * 0.3 + rng.nextDouble() * 1e-6;
            if (score > bestFirst) {
                bestFirst = score;
                first = i;
            }
        }
        result.add(first);
        while (result.size() < Math.min(k, cells.size())) {
            int best = -1;
            double bestScore = -1;
            for (int i : cells) {
                int minDistance = Integer.MAX_VALUE;
                for (int s : result) minDistance = Math.min(minDistance, hexDistance(i, s, cols));
                double score = minDistance * (0.78 + 0.22 * weights.get(i));
                if (score > bestScore) {
                    bestScore = score;
                    best = i;
                }
            }
            if (best < 0) break;
            result.add(best);
        }
        return result;
    }

    private double significance(String terrain, String landform) {
        double weight = isOcean(terrain)
                ? lookup(OCEAN_WEIGHT, terrain, 0.5)
                : lookup(LAND_WEIGHT, terrain, 0.2);
        weight += isOcean(terrain)
                ? lookup(OCEAN_LANDFORM_BOOST, landform, 0.0)
                : lookup(LANDFORM_BOOST, landform, 0.0);
        return Math.min(1.0, weight);
    }

    private void assignLand(int[] owner, List<Integer> land, String[] terrain,
                            int cols, int rows, List<Integer> seeds) {
        double[] best = new double[owner.length];
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        PriorityQueue<Node> queue = new PriorityQueue<>(Comparator.comparingDouble(n -> n.distance));
        for (int k = 0; k < seeds.size(); k++) {
            best[seeds.get(k)] = 0;
            queue.add(new Node(0, seeds.get(k), k + 1));
        }
        while (!queue.isEmpty()) {
            Node node = queue.poll();
            if (node.distance != best[node.index]) continue;
            for (int k = 0; k < 6; k++) {
                int j = neighbor(node.index, k, cols, rows);
                if (j < 0 || isOcean(terrain[j])) continue;
                double next = node.distance + lookup(LAND_ENTER, terrain[j], 1.0);
                if (next < best[j]) {
                    best[j] = next;
                    owner[j] = node.group;
                    queue.add(new Node(next, j, node.group));
                }
            }
        }
    }

    /** 全网格兜底：先给孤立陆块找最近陆省，再给剩余海域找最近归属，遍历时允许穿过未归属格 */
    private void fillAllGaps(int[] owner, String[] terrain, int cols, int rows) {
        double[] best = new double[owner.length];
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        PriorityQueue<Node> queue = new PriorityQueue<>(Comparator.comparingDouble(n -> n.distance));
        for (int i = 0; i < owner.length; i++) {
            if (owner[i] > 0) {
                best[i] = 0;
                queue.add(new Node(0, i, owner[i]));
            }
        }
        floodFill(queue, best, owner, terrain, cols, rows, false);

        Arrays.fill(best, Double.POSITIVE_INFINITY);
        queue.clear();
        for (int i = 0; i < owner.length; i++) {
            if (owner[i] != 0) {
                best[i] = 0;
                queue.add(new Node(0, i, owner[i]));
            }
        }
        floodFill(queue, best, owner, terrain, cols, rows, true);
    }

    private void floodFill(PriorityQueue<Node> queue, double[] best, int[] owner, String[] terrain,
                           int cols, int rows, boolean oceanPass) {
        while (!queue.isEmpty()) {
            Node node = queue.poll();
            if (node.distance != best[node.index]) continue;
            for (int k = 0; k < 6; k++) {
                int j = neighbor(node.index, k, cols, rows);
                if (j < 0 || terrain[j] == null) continue;
                double next = node.distance + 1;
                if (next >= best[j]) continue;
                best[j] = next;
                boolean target = oceanPass ? isOcean(terrain[j]) : !isOcean(terrain[j]);
                if (target && owner[j] == 0) owner[j] = node.group;
                queue.add(new Node(next, j, node.group));
            }
        }
    }

    /** 种子可能集中在最大陆块，先把其余孤立陆块回填到最近陆省 */
    private void fillLandGaps(int[] owner, String[] terrain, int cols, int rows) {
        double[] best = new double[owner.length];
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        PriorityQueue<Node> queue = new PriorityQueue<>(Comparator.comparingDouble(n -> n.distance));
        for (int i = 0; i < owner.length; i++) {
            if (owner[i] > 0 && terrain[i] != null && !isOcean(terrain[i])) {
                best[i] = 0;
                queue.add(new Node(0, i, owner[i]));
            }
        }
        while (!queue.isEmpty()) {
            Node node = queue.poll();
            if (node.distance != best[node.index]) continue;
            for (int k = 0; k < 6; k++) {
                int j = neighbor(node.index, k, cols, rows);
                if (j < 0 || owner[j] > 0 || terrain[j] == null || isOcean(terrain[j])) continue;
                best[j] = node.distance + 1;
                owner[j] = node.group;
                queue.add(new Node(best[j], j, node.group));
            }
        }
    }

    private void assignOcean(int[] owner, String[] terrain, int cols, int rows,
                             List<Integer> landSeeds, List<Integer> seaSeeds) {
        // 阶段一：陆省从陆地出发争夺近岸带，只在预算内拿海岸
        double[] landBest = new double[owner.length];
        Arrays.fill(landBest, Double.POSITIVE_INFINITY);
        PriorityQueue<Node> queue = new PriorityQueue<>(Comparator.comparingDouble(n -> n.distance));
        for (int i = 0; i < owner.length; i++) {
            if (owner[i] > 0 && terrain[i] != null && !isOcean(terrain[i])) {
                landBest[i] = 0;
                queue.add(new Node(0, i, owner[i]));
            }
        }
        while (!queue.isEmpty()) {
            Node node = queue.poll();
            if (node.distance != landBest[node.index]) continue;
            for (int k = 0; k < 6; k++) {
                int j = neighbor(node.index, k, cols, rows);
                if (j < 0 || !isOcean(terrain[j])) continue;
                double next = node.distance + lookup(OCEAN_ENTER, terrain[j], 1.0);
                if (next > LAND_REACH || next >= landBest[j]) continue;
                landBest[j] = next;
                owner[j] = node.group;
                queue.add(new Node(next, j, node.group));
            }
        }

        // 阶段二：海省核心扩张，陆省已拿到的海岸格保持不变
        double[] best = new double[owner.length];
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        queue.clear();
        for (int k = 0; k < seaSeeds.size(); k++) {
            int seed = seaSeeds.get(k);
            best[seed] = 0;
            owner[seed] = -(k + 1);
            queue.add(new Node(0, seed, -(k + 1)));
        }
        while (!queue.isEmpty()) {
            Node node = queue.poll();
            if (node.distance != best[node.index]) continue;
            for (int k = 0; k < 6; k++) {
                int j = neighbor(node.index, k, cols, rows);
                if (j < 0 || !isOcean(terrain[j]) || owner[j] > 0) continue;
                double next = node.distance + lookup(OCEAN_ENTER, terrain[j], 1.0);
                if (next < best[j]) {
                    best[j] = next;
                    owner[j] = node.group;
                    queue.add(new Node(next, j, node.group));
                }
            }
        }

        // 兜底：未连通到海省核心的零碎海域，按最近归属补齐
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        queue.clear();
        for (int i = 0; i < owner.length; i++) {
            if (owner[i] != 0) {
                best[i] = 0;
                queue.add(new Node(0, i, owner[i]));
            }
        }
        while (!queue.isEmpty()) {
            Node node = queue.poll();
            if (node.distance != best[node.index]) continue;
            for (int k = 0; k < 6; k++) {
                int j = neighbor(node.index, k, cols, rows);
                if (j < 0 || !isOcean(terrain[j]) || owner[j] != 0) continue;
                best[j] = node.distance + 1;
                owner[j] = node.group;
                queue.add(new Node(best[j], j, node.group));
            }
        }
    }

    private List<int[]> sortedGroups(Map<Integer, List<Integer>> groups) {
        List<int[]> result = new ArrayList<>();
        groups.forEach((key, members) -> result.add(new int[]{key, members.size()}));
        result.sort((a, b) -> b[1] != a[1] ? b[1] - a[1] : Integer.compare(a[0], b[0]));
        return result;
    }

    private String dominantCategory(List<Integer> members, String[] terrain, String[] landform, boolean sea) {
        Map<String, Integer> counts = new HashMap<>();
        for (int i : members) counts.merge(terrain[i], 1, Integer::sum);
        if (sea) {
            int trench = counts.getOrDefault("TRENCH", 0);
            int ridge = counts.getOrDefault("MID_OCEAN_RIDGE", 0);
            if (trench > members.size() * 0.1) return "海沟";
            if (ridge > members.size() * 0.1) return "洋脊";
            if (counts.getOrDefault("COAST", 0) > members.size() * 0.24) return "海域";
            return "深海";
        }
        int forest = 0;
        for (int i : members) {
            if (landform[i] != null && Set.of("FOREST", "RAINFOREST", "WOODLAND").contains(landform[i])) forest++;
        }
        if (forest > members.size() * 0.28) return "森林";
        String best = "平原";
        int max = -1;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > max) {
                max = entry.getValue();
                best = entry.getKey();
            }
        }
        return switch (best) {
            case "MOUNTAIN", "VOLCANO" -> "山地";
            case "DESERT" -> "沙漠";
            case "ICE" -> "冰原";
            case "SWAMP" -> "沼泽";
            case "RIVER", "LAKE" -> "水域";
            case "HILL" -> "丘陵";
            default -> "平原";
        };
    }

    private Map<Integer, Integer> distanceToLand(List<Integer> ocean, int cols, int rows) {
        Map<Integer, Integer> distance = new HashMap<>();
        int total = cols * rows;
        boolean[] isOcean = new boolean[total];
        ocean.forEach(i -> isOcean[i] = true);
        List<Integer> queue = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            if (isOcean[i]) continue;
            for (int k = 0; k < 6; k++) {
                int j = neighbor(i, k, cols, rows);
                if (j >= 0 && isOcean[j] && !distance.containsKey(j)) {
                    distance.put(j, 1);
                    queue.add(j);
                }
            }
        }
        for (int head = 0; head < queue.size(); head++) {
            int i = queue.get(head);
            for (int k = 0; k < 6; k++) {
                int j = neighbor(i, k, cols, rows);
                if (j >= 0 && isOcean[j] && !distance.containsKey(j)) {
                    distance.put(j, distance.get(i) + 1);
                    queue.add(j);
                }
            }
        }
        return distance;
    }

    // ------------------------------------------------------------------ 定居点算法

    private Integer pickCenter(List<Integer> land, List<Integer> centers, String[] terrain,
                               String[] landform, List<Set<String>> resources,
                               int cols, int rows, boolean[] used, int minDistance, Random rng) {
        for (int relaxed = 0; relaxed < 5; relaxed++) {
            int required = Math.max(1, minDistance - relaxed * 2);
            Integer best = null;
            double bestScore = -1;
            for (int i : land) {
                if (used[i]) continue;
                boolean far = true;
                for (int c : centers) {
                    if (hexDistance(i, c, cols) < required) {
                        far = false;
                        break;
                    }
                }
                if (!far) continue;
                double score = suitability(i, terrain, landform, resources, cols, rows)
                        + rng.nextDouble() * 0.04;
                if (score > bestScore) {
                    bestScore = score;
                    best = i;
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    private double suitability(int i, String[] terrain, String[] landform,
                               List<Set<String>> resources, int cols, int rows) {
        double score = lookup(SETTLEMENT_TERRAIN, terrain[i], 0.2)
                + lookup(SETTLEMENT_LANDFORM, landform[i], 0.0);
        int water = 0;
        for (int k = 0; k < 6; k++) {
            int j = neighbor(i, k, cols, rows);
            if (j >= 0 && terrain[j] != null && WATER_TYPES.contains(terrain[j])) water++;
        }
        score += Math.min(water, 3) * 0.10;
        for (String code : resources.get(i)) {
            score += PREMIUM_RESOURCES.contains(code) ? 0.04 : 0.01;
        }
        return score;
    }

    private List<Integer> growMembers(int center, int target, List<Integer> land, String[] terrain,
                                      String[] landform, List<Set<String>> resources,
                                      int cols, int rows, boolean[] used) {
        List<Integer> members = new ArrayList<>();
        members.add(center);
        used[center] = true;
        while (members.size() < target) {
            Integer best = null;
            double bestScore = -1;
            for (int member : members) {
                for (int k = 0; k < 6; k++) {
                    int j = neighbor(member, k, cols, rows);
                    if (j < 0 || used[j] || isOcean(terrain[j])) continue;
                    double score = suitability(j, terrain, landform, resources, cols, rows);
                    if (score > bestScore) {
                        bestScore = score;
                        best = j;
                    }
                }
            }
            if (best == null) break;
            members.add(best);
            used[best] = true;
        }
        return members;
    }

    // ------------------------------------------------------------------ 通用工具

    private List<HexTile> readTiles(Long worldId) {
        return tileMapper.selectList(Wrappers.lambdaQuery(HexTile.class)
                .eq(HexTile::getWorldId, worldId)
                .select(HexTile::getCol, HexTile::getRowNo, HexTile::getTerrain,
                        HexTile::getLandform, HexTile::getResources));
    }

    private void assignMembers(Long worldId, Long groupId, List<Integer> members, int cols, boolean province) {
        for (int from = 0; from < members.size(); from += BATCH_LIMIT) {
            List<HexTileUpdate> batch = new ArrayList<>();
            for (int index : members.subList(from, Math.min(from + BATCH_LIMIT, members.size()))) {
                HexTileUpdate tile = new HexTileUpdate();
                tile.setCol(index % cols);
                tile.setRow(index / cols);
                batch.add(tile);
            }
            if (province) tileMapper.assignProvinceBatch(worldId, groupId, batch);
            else tileMapper.assignSettlementBatch(worldId, groupId, batch);
        }
    }

    private Set<String> parseResources(String raw) {
        Set<String> result = new HashSet<>();
        if (raw == null || raw.isBlank()) return result;
        try {
            JsonNode node = objectMapper.readTree(raw);
            if (node.isArray()) node.forEach(item -> result.add(item.asText()));
        } catch (Exception ignored) {
            // 历史脏数据按无资源处理
        }
        return result;
    }

    private String uniqueName(String[] pool, String suffix, int ordinal, Set<String> used) {
        String base = pool[ordinal % pool.length];
        if (ordinal >= pool.length) base = ORIENTATIONS[(ordinal / pool.length) % ORIENTATIONS.length] + base;
        String name = base + suffix;
        int extra = ordinal / (pool.length * ORIENTATIONS.length);
        if (extra > 0) name = base + extra + suffix;
        if (used.add(name)) return name;
        for (int n = 1; ; n++) {
            String candidate = base + n + suffix;
            if (used.add(candidate)) return candidate;
        }
    }

    private void addRanks(List<Integer> ranks, int rank, int count) {
        for (int i = 0; i < count; i++) ranks.add(rank);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static <V> V lookup(Map<String, V> map, String key, V fallback) {
        return key == null ? fallback : map.getOrDefault(key, fallback);
    }

    private static boolean isOcean(String terrain) {
        return terrain != null && OCEAN_TYPES.contains(terrain);
    }

    private int neighbor(int index, int direction, int cols, int rows) {
        int col = index % cols;
        int row = index / cols;
        int[] delta = (row & 1) == 0 ? EVEN_NEIGHBORS[direction] : ODD_NEIGHBORS[direction];
        int nc = col + delta[0];
        int nr = row + delta[1];
        if (nc < 0 || nc >= cols || nr < 0 || nr >= rows) return -1;
        return nr * cols + nc;
    }

    private int hexDistance(int a, int b, int cols) {
        int aq = a % cols - ((a / cols) - ((a / cols) & 1)) / 2;
        int bq = b % cols - ((b / cols) - ((b / cols) & 1)) / 2;
        int dq = aq - bq;
        int dr = (a / cols) - (b / cols);
        return (Math.abs(dq) + Math.abs(dr) + Math.abs(dq + dr)) / 2;
    }

    private static class Node {
        private final double distance;
        private final int index;
        private final int group;

        private Node(double distance, int index, int group) {
            this.distance = distance;
            this.index = index;
            this.group = group;
        }
    }
}
