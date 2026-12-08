# -*- coding: utf-8 -*-
"""按自然地形特征为盖亚世界生成行省，并通过 REST API 导入。

默认只做 dry-run：打印分区统计与行省清单，不修改数据库。
确认后加 --apply 才会新建行省并批量划入地块。

算法：
1. 本脚本只生成陆省底图（陆地连通块内划分），海洋归属由 generate_gaia_ocean_provinces.py 补充；
2. 以地形显著性 + 空间距离加权选种子，让山脉/火山/沙漠/森林/河湖成为行省核心；
3. 用多源 Dijkstra 分配成员，进入山地/河流/湖泊的成本更高，使边界自然沿山脉与河流；
4. 按主导地形、地貌与海岸特征命名，并设置颜色、类型与说明。
"""

import argparse
import collections
import heapq
import json
import math
import urllib.request

BASE = 'http://localhost:8080/api/world-map'
WORLD_ID = 1
COLS, ROWS = 180, 94
# 海洋家族（OCEAN 已拆分为四地形）
OCEAN_TYPES = {'COAST', 'DEEP_SEA', 'TRENCH', 'MID_OCEAN_RIDGE'}

# 进入某地形的代价：越高越不易穿越，行省边界倾向沿山脉、河流与湖泊
ENTER_COST = {
    'PLAIN': 1.0, 'HILL': 1.45, 'MOUNTAIN': 2.6, 'VOLCANO': 2.8,
    'DESERT': 1.7, 'SWAMP': 2.2, 'ICE': 1.6, 'RIVER': 2.0, 'LAKE': 2.6,
}
# 地形显著性：越高越容易成为行省核心
TERRAIN_WEIGHT = {
    'PLAIN': 0.25, 'HILL': 0.55, 'MOUNTAIN': 1.0, 'VOLCANO': 1.0,
    'DESERT': 0.92, 'SWAMP': 0.9, 'ICE': 0.72, 'RIVER': 0.62, 'LAKE': 0.65,
}
LANDFORM_BOOST = {
    'FOREST': 0.28, 'RAINFOREST': 0.34, 'WOODLAND': 0.22,
    'SNOWCAP': 0.22, 'GLACIER': 0.2, 'STONE_FOREST': 0.18,
    'CRATER': 0.25, 'LAVA_FIELD': 0.25, 'WETLAND': 0.2, 'REED': 0.16,
}

NAME_POOL = {
    '山地': ['铁峰', '龙脊', '雪岭', '天柱', '玄峰', '苍岭', '断岳', '云巅'],
    '火山': ['焰峰', '焦土', '熔岩', '火岭', '赤焰', '黑曜'],
    '沙漠': ['赤沙', '风蚀', '旱海', '流沙', '砾原', '焦砂'],
    '冰原': ['霜原', '冰冠', '寒疆', '雪疆', '玄冰', '永冻'],
    '沼泽': ['幽沼', '泽国', '潦泽', '苇泽'],
    '水域': ['长河', '银湖', '镜湖', '川流', '泓水', '曲泽'],
    '丘陵': ['铜丘', '青岭', '赤岭', '翠峦', '石丘', '风丘', '丘陵'],
    '森林': ['暮森', '翠林', '林海', '幽林', '青莽', '深樾', '翠微', '青岚',
             '茂林', '云杉', '碧林', '幽篁', '松涛', '林麓', '森罗'],
    '平原': ['苍野', '金穗', '广袤', '云原', '青芜', '丰饶', '长野', '暮野', '沃原', '平畴'],
    '海岸': ['银湾', '海疆', '潮岸', '雾湾', '沧浦', '望洋', '碧湾', '沧浪'],
    '孤岛': ['孤屿', '礁屿', '独屿'],
}
COLOR_POOL = {
    '山地': ['#8d6f9e', '#7a6fa0', '#9a7080'],
    '火山': ['#a85d45', '#b06a3e', '#994f3b'],
    '沙漠': ['#c2a36a', '#c9aa72', '#b99a63'],
    '冰原': ['#9fb6c4', '#a9c0cc', '#8fa8b8'],
    '沼泽': ['#6f8a63', '#789071', '#657e5c'],
    '水域': ['#4f8fa0', '#5b9aa8', '#477f91'],
    '丘陵': ['#a98452', '#b08e5d', '#9c7a4b'],
    '森林': ['#4f7f4a', '#5b8b54', '#477442'],
    '平原': ['#a8a05c', '#b0a968', '#9d9555'],
    '海岸': ['#5f93a8', '#6b9db0', '#55869b'],
    '孤岛': ['#7aa3ad', '#88aeba', '#6f98a4'],
}


def api(path):
    with urllib.request.urlopen(BASE + path) as r:
        return json.load(r)['data']


def neighbors(col, row):
    deltas = ([(0, -1), (1, -1), (-1, 0), (1, 0), (0, 1), (1, 1)]
              if row & 1 else
              [(-1, -1), (0, -1), (-1, 0), (1, 0), (-1, 1), (0, 1)])
    for dc, dr in deltas:
        nc, nr = col + dc, row + dr
        if 0 <= nc < COLS and 0 <= nr < ROWS:
            yield nr * COLS + nc


def hex_distance(a, b):
    def axial(i):
        c, r = i % COLS, i // COLS
        return c - (r - (r & 1)) // 2, r
    aq, ar = axial(a)
    bq, br = axial(b)
    dq, dr = aq - bq, ar - br
    return (abs(dq) + abs(dr) + abs(dq + dr)) // 2


def components(land):
    land_set = set(land)
    seen = set()
    result = []
    for start in land:
        if start in seen:
            continue
        stack = [start]
        seen.add(start)
        comp = []
        while stack:
            i = stack.pop()
            comp.append(i)
            for j in neighbors(i % COLS, i // COLS):
                if j in land_set and j not in seen:
                    seen.add(j)
                    stack.append(j)
        result.append(comp)
    return sorted(result, key=len, reverse=True)


def significance(i, terrain, landform):
    w = TERRAIN_WEIGHT.get(terrain[i], 0.2)
    w += LANDFORM_BOOST.get(landform[i] or '', 0)
    return min(1.0, w)


def pick_seeds(comp, k, terrain, landform, rng):
    weights = {i: significance(i, terrain, landform) for i in comp}
    # 先用最高显著性地块作为第一颗种子，再按「距离 × 显著性」加权最远点采样
    first = max(comp, key=lambda i: (weights[i], rng.random()))
    seeds = [first]
    while len(seeds) < k:
        best, best_score = None, -1
        for i in comp:
            mind = min(hex_distance(i, s) for s in seeds)
            score = mind * (0.72 + 0.28 * weights[i])
            if score > best_score:
                best, best_score = i, score
        seeds.append(best)
    return seeds


def assign_members(comp, seeds, terrain):
    """多源 Dijkstra：进入高山/河湖成本更高，边界自然沿地形屏障。"""
    dist = {}
    owner = {}
    heap = []
    for k, s in enumerate(seeds):
        dist[s] = 0
        owner[s] = k
        heapq.heappush(heap, (0, s, k))
    comp_set = set(comp)
    while heap:
        d, i, k = heapq.heappop(heap)
        if d != dist.get(i):
            continue
        for j in neighbors(i % COLS, i // COLS):
            if j not in comp_set:
                continue
            nd = d + ENTER_COST.get(terrain[j], 1.0)
            if nd < dist.get(j, float('inf')):
                dist[j] = nd
                owner[j] = k
                heapq.heappush(heap, (nd, j, k))
    return owner


def classify(members, terrain, landform, coastal_ratio):
    counts = collections.Counter(terrain[i] for i in members)
    total = len(members)
    mountain = counts['MOUNTAIN'] + counts['VOLCANO']
    forest = sum(1 for i in members if landform[i] in ('FOREST', 'RAINFOREST', 'WOODLAND'))
    if total < 10:
        return '孤岛'
    if mountain / total > 0.14:
        return '火山' if counts['VOLCANO'] > counts['MOUNTAIN'] * 0.35 else '山地'
    if counts['DESERT'] / total > 0.12:
        return '沙漠'
    if counts['ICE'] / total > 0.18:
        return '冰原'
    if counts['SWAMP'] / total > 0.04:
        return '沼泽'
    if (counts['RIVER'] + counts['LAKE']) / total > 0.08:
        return '水域'
    if forest / total > 0.28:
        return '森林'
    if coastal_ratio > 0.32 and counts['PLAIN'] / total > 0.45:
        return '海岸'
    if counts['HILL'] / total > 0.20:
        return '丘陵'
    return '平原'


def make_names(groups, terrain, landform):
    used = set()
    result = []
    pools = {k: list(v) for k, v in NAME_POOL.items()}
    orientations = ['东', '西', '南', '北', '中', '上', '下']
    for group in groups:
        cat = classify(group['members'], terrain, landform, group['coastal_ratio'])
        pool = pools.setdefault(cat, list(NAME_POOL['平原']))
        if not pool:
            pool.extend(NAME_POOL['平原'])
        base = pool.pop(0)
        name = base + '行省'
        if name in used:
            for o in orientations:
                candidate = o + base + '行省'
                if candidate not in used:
                    name = candidate
                    break
        used.add(name)
        group['category'] = cat
        group['name'] = name
        result.append(group)
    return result


def build_plan(tiles):
    terrain = [t['terrain'] for t in tiles]
    landform = [t['landform'] for t in tiles]
    land = [i for i, t in enumerate(terrain) if t not in OCEAN_TYPES]
    comps = components(land)
    rng = __import__('random').Random(20261125)
    groups = []
    for comp in comps:
        size = len(comp)
        k = max(1, min(32, round(size / 180)))
        seeds = pick_seeds(comp, k, terrain, landform, rng)
        owner = assign_members(comp, seeds, terrain)
        buckets = collections.defaultdict(list)
        for i, k2 in owner.items():
            buckets[k2].append(i)
        for k2, members in sorted(buckets.items(), key=lambda x: -len(x[1])):
            coastal = sum(1 for i in members if any(terrain[j] in OCEAN_TYPES for j in neighbors(i % COLS, i // COLS)))
            groups.append({
                'members': members,
                'coastal_ratio': coastal / len(members),
                'seed': seeds[k2],
            })
    groups = make_names(groups, terrain, landform)
    for idx, g in enumerate(groups):
        counts = collections.Counter(terrain[i] for i in g['members'])
        cat = g['category']
        g['color'] = COLOR_POOL[cat][idx % len(COLOR_POOL[cat])]
        g['type'] = 'FRONTIER' if len(g['members']) < 40 else ('CAPITAL' if idx == 0 else 'PROVINCE')
        top = ', '.join('%s %d' % (c, n) for c, n in counts.most_common(3))
        g['description'] = '以%s为主的自然行省，%d 地块；%s。' % (
            cat, len(g['members']), top)
    return groups


def print_plan(groups):
    print('行省总数:', len(groups), '覆盖地块:', sum(len(g['members']) for g in groups))
    print('类型:', dict(collections.Counter(g['type'] for g in groups)))
    print('类别:', dict(collections.Counter(g['category'] for g in groups)))
    for g in groups:
        print('%-10s %-5s %4d格 %s' % (
            g['name'], g['category'], len(g['members']), g['color']))


def apply_plan(groups):
    existing = api('/worlds/%d/provinces' % WORLD_ID)
    if existing:
        raise SystemExit('世界已有 %d 个行省，为避免重复导入请先清理或人工确认。' % len(existing))
    for g in groups:
        payload = {
            'name': g['name'],
            'type': g['type'],
            'color': g['color'],
            'description': g['description'],
        }
        req = urllib.request.Request(
            '%s/worlds/%d/provinces' % (BASE, WORLD_ID),
            data=json.dumps(payload).encode('utf-8'),
            headers={'Content-Type': 'application/json'}, method='POST')
        with urllib.request.urlopen(req) as r:
            created = json.load(r)['data']
        g['id'] = created['id']
        tiles = [{'col': i % COLS, 'row': i // COLS} for i in g['members']]
        for offset in range(0, len(tiles), 300):
            batch = tiles[offset:offset + 300]
            req = urllib.request.Request(
                '%s/worlds/%d/provinces/%d/tiles' % (BASE, WORLD_ID, g['id']),
                data=json.dumps({'tiles': batch, 'mode': 'ADD'}).encode('utf-8'),
                headers={'Content-Type': 'application/json'}, method='PUT')
            with urllib.request.urlopen(req) as r:
                json.load(r)
        print('已导入 %-10s %4d 地块 (ID %d)' % (g['name'], len(tiles), g['id']))
    print('导入完成，共 %d 个行省。' % len(groups))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--apply', action='store_true', help='实际写入数据库')
    parser.add_argument('--save-plan', help='保存方案 JSON 到指定路径')
    args = parser.parse_args()
    tiles = api('/worlds/%d/tiles' % WORLD_ID)
    groups = build_plan(tiles)
    print_plan(groups)
    if args.save_plan:
        with open(args.save_plan, 'w', encoding='utf-8') as f:
            json.dump(groups, f, ensure_ascii=False, indent=1)
        print('方案已保存:', args.save_plan)
    if args.apply:
        apply_plan(groups)


if __name__ == '__main__':
    main()
