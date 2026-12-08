# -*- coding: utf-8 -*-
"""按自然地形特征为盖亚世界生成定居点，并通过 REST API 导入。

默认只做 dry-run：打印选址统计与定居点清单，不修改数据库。
确认后加 --apply 才会新建定居点并批量划入地块。

选址逻辑：
1. 读取行省方案，按行省分配聚落名额，保证地理分布均匀；
2. 行省内按地形 / 水源 / 资源 / 地貌计算适宜度选中心；
3. 城市群 → 城市 → 乡镇 → 村庄依次安排，中心间距随规模递减；
4. 从中心按适宜度优先扩张成员地块，一个地块至多归属一个定居点；
5. 结合行省类别与局部特征命名，四级规模使用不同颜色与符号。
"""

import argparse
import collections
import heapq
import json
import os
import random
import urllib.request

BASE = 'http://localhost:8080/api/world-map'
WORLD_ID = 1
COLS, ROWS = 180, 94
SEED = 20261125
HERE = os.path.dirname(os.path.abspath(__file__))
DEFAULT_PROVINCE_PLAN = os.path.join(HERE, 'gaia_province_plan.json')

# (类型, 数量, 成员地块数区间, 中心最小六边距离, 每个行省最多名额, 行省最小面积)
LEVELS = [
    ('CITY_CLUSTER', 3,  (13, 18), 14, 1, 250),
    ('CITY',         12, (7, 11),   9, 1, 150),
    ('TOWN',         30, (4, 6),    5, 1, 80),
    ('VILLAGE',      75, (2, 3),    3, 3, 30),
]
TYPE_LABEL = {
    'VILLAGE': '村庄', 'TOWN': '乡镇',
    'CITY': '城市', 'CITY_CLUSTER': '城市群',
}
TYPE_COLOR = {
    'VILLAGE': '#a8875c', 'TOWN': '#c99a4e',
    'CITY': '#cf6d4a', 'CITY_CLUSTER': '#a163b5',
}
TYPE_SUFFIX = {
    'VILLAGE': '村', 'TOWN': '镇',
    'CITY': '城', 'CITY_CLUSTER': '城市群',
}

TERRAIN_BASE = {
    'PLAIN': 1.00, 'HILL': 0.74, 'RIVER': 0.62, 'LAKE': 0.52,
    'DESERT': 0.18, 'SWAMP': 0.12, 'ICE': 0.06,
    'MOUNTAIN': 0.26, 'VOLCANO': 0.14,
}
OCEAN_TYPES = {'COAST', 'DEEP_SEA', 'TRENCH', 'MID_OCEAN_RIDGE'}
WATER = OCEAN_TYPES | {'RIVER', 'LAKE'}
LANDFORM_MOD = {
    'FOREST': 0.06, 'WOODLAND': 0.06, 'GRASSLAND': 0.08,
    'WETLAND': 0.02, 'RAINFOREST': -0.08, 'REED': 0.0,
    'STONE_FOREST': -0.06, 'SNOWCAP': -0.16, 'GLACIER': -0.18,
    'CRATER': -0.16, 'LAVA_FIELD': -0.20, 'ASH_FIELD': -0.14,
    'RAPIDS': -0.04, 'REEF': -0.10, 'ATOLL': -0.06,
}
PREMIUM_RES = {'IRON_ORE', 'COAL', 'GOLD', 'MITHRIL', 'SULFUR',
               'CRYSTAL', 'OBSIDIAN', 'SALT'}
# 类别别名：行省类别 → 命名素材类别
PROVINCE_CATEGORY_ALIAS = {
    '平原': '平原', '森林': '森林', '丘陵': '山地', '山地': '山地',
    '火山': '火山', '沙漠': '沙漠', '冰原': '冰原', '水域': '河湖',
    '海岸': '海岸', '孤岛': '海岸',
}
NAME_POOL = {
    '海岸': ['沧澜', '望洋', '海隅', '银湾', '潮生', '远浦', '云澳', '听涛', '沧溟', '星澳',
             '潮涌', '海晏', '澜沧', '碧港'],
    '河口': ['临津', '汇川', '三水', '渡云', '江口', '潮渡', '青津', '津梁', '合流', '望川',
             '交津', '分水', '汇泽', '浦口'],
    '河湖': ['镜湖', '清川', '水阳', '泓碧', '曲泽', '湖畔', '沧浪', '川流', '澄江', '溪谷',
             '碧波', '寒潭', '青渊', '涟漪'],
    '森林': ['松涛', '幽篁', '翠林', '木叶', '青莽', '林麓', '森罗', '樵谷', '云杉', '碧樾',
             '苍松', '绿筠', '林泉', '茂樾'],
    '山地': ['石门', '云巅', '龙脊', '断岳', '苍崖', '天柱', '玄岭', '铁峰', '鹰巢', '叠嶂',
             '危岩', '绝壁', '奇峰', '峻岭'],
    '火山': ['赤炎', '黑曜', '焰口', '熔心', '焦土', '硫泉', '火岭', '烬原', '丹炉', '灼岩',
             '炽峰', '焚谷', '朱焰', '碎熔'],
    '沙漠': ['沙海', '流沙', '旱泉', '砾城', '赤沙', '风蚀', '瀚海', '焦砂', '鸣沙', '沙丘',
             '碛石', '戈壁', '黄沙', '沙堰'],
    '冰原': ['霜原', '寒疆', '雪境', '玄冰', '永冻', '冰冠', '凛冬', '霜庭', '凝寒', '素冬',
             '寒渊', '雪岭', '冰魄', '苍雪'],
    '矿产': ['铁冶', '金窝', '盐场', '煤都', '玉川', '炉峰', '铸星', '银穴', '石髓', '淬锋',
             '铜谷', '金脉', '晶洞', '宝藏'],
    '草原': ['逐风', '牧云', '骏原', '青野', '穹庐', '雁行', '浅草', '天牧', '野渡', '驰原',
             '苍茫', '游牧', '牧场', '风草'],
    '平原': ['青篱', '金穗', '丰谷', '长野', '沃田', '云畴', '庆丰', '安平', '秋成', '芳甸',
             '禾川', '嘉禾', '平畴', '锦田'],
}


def api(path):
    with urllib.request.urlopen(BASE + path) as r:
        return json.load(r)['data']


def neighbors(col, row):
    """odd-r 六边形相邻格索引。"""
    deltas = ([(0, -1), (1, -1), (-1, 0), (1, 0), (0, 1), (1, 1)]
              if row & 1 else
              [(-1, -1), (0, -1), (-1, 0), (1, 0), (-1, 1), (0, 1)])
    for dc, dr in deltas:
        nc, nr = col + dc, row + dr
        if 0 <= nc < COLS and 0 <= nr < ROWS:
            yield nr * COLS + nc


def axial(i):
    c, r = i % COLS, i // COLS
    return c - (r - (r & 1)) // 2, r


def hex_distance(a, b):
    aq, ar = axial(a)
    bq, br = axial(b)
    dq, dr = aq - bq, ar - br
    return (abs(dq) + abs(dr) + abs(dq + dr)) // 2


def parse_resources(raw):
    try:
        return set(json.loads(raw or '[]'))
    except Exception:
        return set()


def suitability(i, terrain, landform, resources, nb):
    """地块作为聚落中心/成员的适宜度。"""
    if terrain[i] in OCEAN_TYPES:
        return -1.0
    score = TERRAIN_BASE.get(terrain[i], 0.2)
    score += LANDFORM_MOD.get(landform[i] or '', 0.0)
    water = sum(1 for j in nb if terrain[j] in WATER)
    score += min(water, 3) * 0.10
    if water >= 2:
        score += 0.06
    score += min(len(resources[i] & PREMIUM_RES), 2) * 0.10
    return round(score, 4)


def local_category(members, terrain, landform, resources, nb):
    """按成员地块及其周边的局部自然特征分类。"""
    terrain_count = collections.Counter(terrain[i] for i in members)
    landform_count = collections.Counter(landform[i] or '' for i in members)
    res_count = collections.Counter()
    water_kind = collections.Counter()
    for i in members:
        for r in resources[i]:
            res_count[r] += 1
        for j in nb[i]:
            if terrain[j] in WATER:
                water_kind[terrain[j]] += 1
    n = max(1, len(members))
    ocean = sum(water_kind[c] for c in OCEAN_TYPES)
    river = water_kind['RIVER'] + water_kind['LAKE']
    premium = sum(res_count[r] for r in PREMIUM_RES)
    mountain = terrain_count['MOUNTAIN'] + terrain_count['VOLCANO']
    forest = sum(landform_count[f] for f in ('FOREST', 'WOODLAND', 'RAINFOREST'))
    grass = landform_count['GRASSLAND']
    ice = terrain_count['ICE'] + landform_count['GLACIER'] + landform_count['SNOWCAP']
    if ocean > river * 1.4 and ocean / n > 0.55:
        cat = '海岸'
    elif ocean > 0 and river > 0 and ocean + river > n * 0.8:
        cat = '河口'
    elif river / n > 0.45:
        cat = '河湖'
    elif terrain_count['VOLCANO'] > 0 or landform_count['CRATER'] + landform_count['LAVA_FIELD'] > 0:
        cat = '火山'
    elif ice / n > 0.30:
        cat = '冰原'
    elif terrain_count['DESERT'] / n > 0.25:
        cat = '沙漠'
    elif mountain / n > 0.25:
        cat = '山地'
    elif premium / n > 0.22:
        cat = '矿产'
    elif forest / n > 0.45:
        cat = '森林'
    elif grass / n > 0.35:
        cat = '草原'
    else:
        cat = '平原'
    return cat, terrain_count, res_count


def grow_members(center, target, score, terrain, assigned, rng, province_set):
    """从中心按适宜度优先扩张；优先留在同一行省，必要时可小幅跨界。"""
    members = [center]
    assigned.add(center)
    heap = [(-score[center], 0, rng.random(), center)]
    seen = {center}
    while heap and len(members) < target:
        _, _, _, i = heapq.heappop(heap)
        for j in neighbors(i % COLS, i // COLS):
            if j in seen or j in assigned or terrain[j] in OCEAN_TYPES:
                continue
            seen.add(j)
            heapq.heappush(heap, (-score[j], 0 if j in province_set else 1, rng.random(), j))
            members.append(j)
            assigned.add(j)
            if len(members) >= target:
                break
    return members


def allocate_slots(province_order, province_members, level, total, count_per_province, min_size, start):
    """按行省大小轮转分配名额，返回 [(行省序号, ...)]。"""
    slots = []
    idx = start
    while len(slots) < total:
        pi = province_order[idx % len(province_order)]
        if len(province_members[pi]) >= min_size:
            slots.append(pi)
        idx += 1
        if idx > len(province_order) * count_per_province:
            break
    return slots[:total]


def build_plan(tiles, province_plan):
    terrain = [t['terrain'] for t in tiles]
    landform = [t['landform'] for t in tiles]
    resources = [parse_resources(t['resources']) for t in tiles]
    nb = {i: list(neighbors(i % COLS, i // COLS)) for i in range(COLS * ROWS)}
    score = [suitability(i, terrain, landform, resources, nb[i]) for i in range(COLS * ROWS)]

    province_members = [set(p['members']) for p in province_plan]
    province_cat = [PROVINCE_CATEGORY_ALIAS.get(p['category'], '平原') for p in province_plan]
    province_order = sorted(range(len(province_plan)),
                            key=lambda k: -len(province_members[k]))

    rng = random.Random(SEED)
    assigned = set()
    groups = []
    start_offsets = {'CITY_CLUSTER': 0, 'CITY': 3, 'TOWN': 0, 'VILLAGE': 0}

    for level, count, size_range, min_dist, per_prov, min_size in LEVELS:
        slots = allocate_slots(province_order, province_members, level, count,
                               per_prov, min_size, start_offsets[level])
        for pi in slots:
            province_set = province_members[pi]
            candidates = [i for i in province_set
                          if terrain[i] not in OCEAN_TYPES and i not in assigned and score[i] > 0]
            candidates.sort(key=lambda i: (-(score[i] + rng.random() * 0.03), i))
            placed = False
            for i in candidates:
                if any(hex_distance(i, g['seed']) < min_dist for g in groups):
                    continue
                target = rng.randint(*size_range)
                members = grow_members(i, target, score, terrain, assigned, rng, province_set)
                cat, tc, rc = local_category(members, terrain, landform, resources, nb)
                # 局部特征过于泛化时，采用行省类别体现地域特色
                if cat in ('平原', '河湖') and province_cat[pi] not in ('平原', '河湖'):
                    cat = province_cat[pi]
                groups.append({
                    'seed': i, 'members': members, 'level': level,
                    'province': pi, 'provinceName': province_plan[pi]['name'],
                    'category': cat, 'terrainCount': dict(tc),
                    'resourceCount': dict(rc), 'score': score[i],
                })
                placed = True
                break
            if not placed:
                print('  提示：行省 %s 无合适位置，跳过一个 %s 名额' % (
                    province_plan[pi]['name'], TYPE_LABEL[level]))

    # 命名（大聚落优先取名字，同名时加方位前缀）
    pools = {k: list(v) for k, v in NAME_POOL.items()}
    used = set()
    orientations = ['东', '西', '南', '北', '中', '上', '下']
    level_order = {lvl[0]: idx for idx, lvl in enumerate(LEVELS)}
    for g in sorted(groups, key=lambda x: (level_order[x['level']], -x['score'])):
        cat = g['category']
        pool = pools.setdefault(cat, list(NAME_POOL['平原']))
        if not pool:
            pool.extend(NAME_POOL['平原'])
        base = pool.pop(0)
        name = base + TYPE_SUFFIX[g['level']]
        if name in used:
            for o in orientations:
                candidate = o + base + TYPE_SUFFIX[g['level']]
                if candidate not in used:
                    name = candidate
                    break
        used.add(name)
        g['name'] = name
        g['color'] = TYPE_COLOR[g['level']]
        top_terrain = ', '.join('%s %d' % (c, n)
                                for c, n in collections.Counter(g['terrainCount']).most_common(3))
        top_res = ', '.join('%s %d' % (c, n)
                            for c, n in collections.Counter(g['resourceCount']).most_common(2))
        desc = '%s·%s，以%s为核心，辖 %d 地块；%s。' % (
            g['provinceName'], TYPE_LABEL[g['level']], cat, len(g['members']), top_terrain)
        if top_res:
            desc += '物产：%s。' % top_res
        g['description'] = desc
    return groups


def print_plan(groups):
    print('定居点总数:', len(groups), '覆盖地块:', sum(len(g['members']) for g in groups))
    print('规模:', dict(collections.Counter(g['level'] for g in groups)))
    print('类别:', dict(collections.Counter(g['category'] for g in groups)))
    print('重名检查:', '通过' if len({g['name'] for g in groups}) == len(groups) else '失败')
    by_level = collections.defaultdict(list)
    for g in groups:
        by_level[g['level']].append(g)
    for level, _, _, _, _, _ in LEVELS:
        print('\n== %s ==' % TYPE_LABEL[level])
        for g in by_level[level]:
            print('%-14s %-4s %2d格  (%3d,%2d) %-10s %s' % (
                g['name'], g['category'], len(g['members']),
                g['seed'] % COLS, g['seed'] // COLS, g['provinceName'], g['color']))


def apply_plan(groups):
    existing = api('/worlds/%d/settlements' % WORLD_ID)
    if existing:
        raise SystemExit('世界已有 %d 个定居点，为避免重复导入请先清理或人工确认。' % len(existing))
    for idx, g in enumerate(groups):
        payload = {
            'name': g['name'],
            'type': g['level'],
            'color': g['color'],
            'description': g['description'],
            'sortOrder': idx + 1,
        }
        req = urllib.request.Request(
            '%s/worlds/%d/settlements' % (BASE, WORLD_ID),
            data=json.dumps(payload).encode('utf-8'),
            headers={'Content-Type': 'application/json'}, method='POST')
        with urllib.request.urlopen(req) as r:
            g['id'] = json.load(r)['data']['id']
        tiles = [{'col': i % COLS, 'row': i // COLS} for i in g['members']]
        req = urllib.request.Request(
            '%s/worlds/%d/settlements/%d/tiles' % (BASE, WORLD_ID, g['id']),
            data=json.dumps({'tiles': tiles, 'mode': 'ADD'}).encode('utf-8'),
            headers={'Content-Type': 'application/json'}, method='PUT')
        with urllib.request.urlopen(req) as r:
            json.load(r)
        print('已导入 %-14s %2d 地块 (ID %d)' % (g['name'], len(tiles), g['id']))
    print('导入完成，共 %d 个定居点。' % len(groups))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--apply', action='store_true', help='实际写入数据库')
    parser.add_argument('--save-plan', help='保存方案 JSON 到指定路径')
    parser.add_argument('--province-plan', default=DEFAULT_PROVINCE_PLAN, help='行省方案 JSON')
    args = parser.parse_args()
    with open(args.province_plan, encoding='utf-8') as f:
        province_plan = json.load(f)
    tiles = api('/worlds/%d/tiles' % WORLD_ID)
    groups = build_plan(tiles, province_plan)
    print_plan(groups)
    if args.save_plan:
        with open(args.save_plan, 'w', encoding='utf-8') as f:
            json.dump(groups, f, ensure_ascii=False, indent=1)
        print('方案已保存:', args.save_plan)
    if args.apply:
        apply_plan(groups)


if __name__ == '__main__':
    main()
