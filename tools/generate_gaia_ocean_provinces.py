# -*- coding: utf-8 -*-
"""为盖亚世界补充海域行省与陆海混合行省，并通过 REST API 导入。

行省不限制地形：沿海行省可以把相邻海岸划入自身（陆海混合），远洋则划为独立海省。
默认只做 dry-run；确认后加 --apply 写入数据库，--save-plan 导出合并方案供预览使用。

算法：
1. 读取现有 47 个陆省的全部成员作为多源 Dijkstra 的陆地源点；
2. 在远洋挑选固定种子的海域核心，权重取「离陆距离 + 地形显著性」并做最远点采样；
3. 只在海洋格上扩散：海岸代价低，深海/海沟/洋中脊代价高，让沿海省得到一条海岸带，
   其余海域归属海省；四个海洋地形均可成为任意一种行省的成员；
4. 按主导海域地形命名、着色、设置类型与说明，逐批 PUT 划入地块。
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
HERE = os.path.dirname(os.path.abspath(__file__))
LAND_PLAN = os.path.join(HERE, 'gaia_province_plan.json')
OCEAN_TYPES = {'COAST', 'DEEP_SEA', 'TRENCH', 'MID_OCEAN_RIDGE'}
OCEAN_ENTER = {'COAST': 1.0, 'DEEP_SEA': 2.4, 'TRENCH': 3.4, 'MID_OCEAN_RIDGE': 2.8}
OCEAN_WEIGHT = {'COAST': 0.3, 'DEEP_SEA': 0.7, 'TRENCH': 1.0, 'MID_OCEAN_RIDGE': 0.9}
LANDFORM_BOOST = {'REEF': 0.24, 'ATOLL': 0.2}
# 陆省沿海岸带的争夺预算：海岸代价 1.0，约可拿到 2 圈海岸，深海底不让陆省远距离伸入
LAND_REACH = 2.2
SEED_COUNT = 18

NAME_POOL = {
    '海域': ['沧澜', '鲸歌', '星潮', '碧涛', '玄澜', '远洋', '月汐', '苍波',
             '云涛', '龙宫', '镜海', '曜海', '青渊', '澜庭', '蓬莱', '听澜'],
    '深海': ['静海', '幽渊', '溟渊', '沉星', '玄溟', '瀚海', '无垠', '深蓝',
             '归墟', '沉澜', '冥海', '寂波'],
    '海沟': ['裂谷', '幽壑', '断渊', '黑渊', '深壑', '天堑', '玄壑', '沉渊'],
    '洋脊': ['龙脊', '海岭', '晶脊', '赤岭', '涌泉', '星脊', '翠脊', '云脊'],
}
COLOR_POOL = {
    '海域': ['#4f8fa0', '#5b9aa8', '#477f91', '#5793a4'],
    '深海': ['#3f6f9c', '#4a78a6', '#37668f', '#557fb0'],
    '海沟': ['#35507c', '#405987', '#2f4972', '#4a618e'],
    '洋脊': ['#4f9d8c', '#5aa896', '#478b7c', '#63ab98'],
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


def axial(i):
    c, r = i % COLS, i // COLS
    return c - (r - (r & 1)) // 2, r


def hex_distance(a, b):
    aq, ar = axial(a)
    bq, br = axial(b)
    dq, dr = aq - bq, ar - br
    return (abs(dq) + abs(dr) + abs(dq + dr)) // 2


def distance_to_land(ocean, terrain):
    """海洋格到最近陆地的六边距离，用于把海省核心放在远洋。"""
    dist = {}
    queue = collections.deque()
    for i in range(COLS * ROWS):
        if terrain[i] not in OCEAN_TYPES:
            for j in neighbors(i % COLS, i // COLS):
                if j in ocean and j not in dist:
                    dist[j] = 1
                    queue.append(j)
    while queue:
        i = queue.popleft()
        for j in neighbors(i % COLS, i // COLS):
            if j in ocean and j not in dist:
                dist[j] = dist[i] + 1
                queue.append(j)
    return dist


def pick_seeds(ocean, terrain, landform, dist_land, k, rng):
    weight = {}
    for i in ocean:
        w = OCEAN_WEIGHT.get(terrain[i], 0.5) + LANDFORM_BOOST.get(landform[i] or '', 0.0)
        weight[i] = min(1.0, w)
    # 海省核心放在离陆地至少 4 格的远洋，避免一出生就被陆省的海岸带覆盖
    candidates = [i for i in ocean if dist_land.get(i, 0) >= 4] or list(ocean)
    first = max(candidates, key=lambda i: (min(dist_land.get(i, 0), 12) / 12 * 0.7 + weight[i] * 0.3,
                                           rng.random()))
    seeds = [first]
    while len(seeds) < k:
        best, best_score = None, -1
        for i in candidates:
            mind = min(hex_distance(i, s) for s in seeds)
            score = mind * (0.78 + 0.22 * weight[i])
            if score > best_score:
                best, best_score = i, score
        if best is None:
            break
        seeds.append(best)
    return seeds


def assign_ocean(terrain, land_owner, seeds):
    """两阶段归属：陆省只拿近岸带，其余海域归海省；返回 >0 陆省 / <0 海省序号。"""
    owner = {}
    best_land = {}
    heap = []
    # 阶段一：陆地行省从海岸向外争夺，预算 LAND_REACH 内才算混合省成员
    for i in range(COLS * ROWS):
        pid = land_owner[i]
        if pid > 0 and terrain[i] not in OCEAN_TYPES:
            best_land[i] = 0
            heapq.heappush(heap, (0, i, pid))
    while heap:
        d, i, pid = heapq.heappop(heap)
        if d != best_land.get(i):
            continue
        for j in neighbors(i % COLS, i // COLS):
            if terrain[j] not in OCEAN_TYPES:
                continue
            nd = d + OCEAN_ENTER.get(terrain[j], 1.0)
            if nd > LAND_REACH or nd >= best_land.get(j, float('inf')):
                continue
            best_land[j] = nd
            owner[j] = pid
            heapq.heappush(heap, (nd, j, pid))

    # 阶段二：海省核心扩张，陆省已拿到的海岸格不参与改写
    dist = {}
    heap = []
    for k, seed in enumerate(seeds):
        dist[seed] = 0
        owner[seed] = -(k + 1)
        heapq.heappush(heap, (0, seed, -(k + 1)))
    # 注意：陆省海岸格只作为保留区，不能作为源点继续传播陆省归属，否则海省会被挤占
    while heap:
        d, i, own = heapq.heappop(heap)
        if d != dist.get(i):
            continue
        for j in neighbors(i % COLS, i // COLS):
            if terrain[j] not in OCEAN_TYPES or owner.get(j, 0) > 0:
                continue
            nd = d + OCEAN_ENTER.get(terrain[j], 1.0)
            if nd < dist.get(j, float('inf')):
                dist[j] = nd
                owner[j] = own
                heapq.heappush(heap, (nd, j, own))

    # 兜底：个别未连通到任何海省核心的零碎海域，按最近已有归属补齐
    heap = []
    for i, own in owner.items():
        dist[i] = 0
        heapq.heappush(heap, (0, i, own))
    while heap:
        d, i, own = heapq.heappop(heap)
        if d != dist.get(i):
            continue
        for j in neighbors(i % COLS, i // COLS):
            if terrain[j] not in OCEAN_TYPES or j in owner:
                continue
            nd = d + 1.0
            if nd < dist.get(j, float('inf')):
                dist[j] = nd
                owner[j] = own
                heapq.heappush(heap, (nd, j, own))
    return owner


def classify(members, terrain):
    counts = collections.Counter(terrain[i] for i in members)
    total = len(members)
    if counts['TRENCH'] / total > 0.10:
        return '海沟', counts
    if counts['MID_OCEAN_RIDGE'] / total > 0.10:
        return '洋脊', counts
    if counts['COAST'] / total > 0.24:
        return '海域', counts
    return '深海', counts


def build_groups(terrain, owner, land_owner, used_names):
    extensions = collections.defaultdict(list)
    sea_members = collections.defaultdict(list)
    for i in range(COLS * ROWS):
        if terrain[i] not in OCEAN_TYPES:
            continue
        own = owner.get(i, 0)
        if own > 0:
            extensions[own].append(i)
        elif own < 0:
            sea_members[-own - 1].append(i)

    rng = random.Random(20261126)
    pools = {k: list(v) for k, v in NAME_POOL.items()}
    groups = []
    for k in sorted(sea_members):
        members = sea_members[k]
        if not members:
            continue
        cat, counts = classify(members, terrain)
        pool = pools[cat]
        if not pool:
            pool = pools['海域']
            cat = '海域'
        base = pool.pop(0)
        name = base + '海省'
        if name in used_names:
            for prefix in ('东', '西', '南', '北', '中'):
                if prefix + name not in used_names:
                    name = prefix + name
                    break
        used_names.add(name)
        top = ', '.join('%s %d' % (code, n) for code, n in counts.most_common(3))
        groups.append({
            'seed': k,
            'members': members,
            'category': cat,
            'name': name,
            'color': COLOR_POOL[cat][k % len(COLOR_POOL[cat])],
            'type': 'FRONTIER' if len(members) < 40 else 'PROVINCE',
            'description': '以%s为主的海域行省，%d 地块；%s。' % (cat, len(members), top),
        })
    return extensions, groups


def print_plan(extensions, groups, terrain, provinces):
    extended = sum(len(v) for v in extensions.values())
    print('陆海混合行省: %d 个（新增海岸 %d 格）' % (
        sum(1 for v in extensions.values() if v), extended))
    by_id = {p['id']: p['name'] for p in provinces}
    for pid, cells in sorted(extensions.items(), key=lambda x: -len(x[1])):
        if cells:
            print('  %-14s +%4d 格' % (by_id.get(pid, '行省#%d' % pid), len(cells)))
    print('海域行省: %d 个，覆盖 %d 格' % (len(groups), sum(len(g['members']) for g in groups)))
    for g in groups:
        print('  %-12s %-4s %4d格 %s' % (g['name'], g['category'], len(g['members']), g['color']))


def push_tiles(pid, indices):
    tiles = [{'col': i % COLS, 'row': i // COLS} for i in indices]
    for offset in range(0, len(tiles), 300):
        req = urllib.request.Request(
            '%s/worlds/%d/provinces/%d/tiles' % (BASE, WORLD_ID, pid),
            data=json.dumps({'tiles': tiles[offset:offset + 300], 'mode': 'ADD'}).encode('utf-8'),
            headers={'Content-Type': 'application/json'}, method='PUT')
        with urllib.request.urlopen(req) as r:
            json.load(r)


def create_group(group):
    payload = {k: group[k] for k in ('name', 'type', 'color', 'description')}
    req = urllib.request.Request(
        '%s/worlds/%d/provinces' % (BASE, WORLD_ID),
        data=json.dumps(payload).encode('utf-8'),
        headers={'Content-Type': 'application/json'}, method='POST')
    with urllib.request.urlopen(req) as r:
        return json.load(r)['data']


def apply_plan(groups, extensions):
    provinces = api('/worlds/%d/provinces' % WORLD_ID)
    existing = {p['name'] for p in provinces}
    conflict = [g['name'] for g in groups if g['name'] in existing]
    if conflict:
        raise SystemExit('行省已存在，避免重复导入：' + ', '.join(conflict))
    for group in groups:
        created = create_group(group)
        push_tiles(created['id'], group['members'])
        print('已导入 %-12s %4d 地块 (ID %d)' % (group['name'], len(group['members']), created['id']))
    for pid, cells in sorted(extensions.items()):
        if cells:
            push_tiles(pid, cells)
            print('已为行省 #%d 追加海岸 %d 格' % (pid, len(cells)))
    print('导入完成：%d 个海省，%d 个混合省。' % (
        len(groups), sum(1 for v in extensions.values() if v)))


def save_plan(path, groups, extensions, provinces, terrain):
    land_plan = json.load(open(LAND_PLAN, encoding='utf-8'))
    combined = []
    for idx, g in enumerate(land_plan):
        pid = provinces[idx]['id'] if idx < len(provinces) else None
        extra = extensions.get(pid, [])
        item = dict(g)
        item['members'] = list(g['members']) + extra
        item['oceanMembers'] = extra
        combined.append(item)
    combined.extend({'name': g['name'], 'category': g['category'], 'color': g['color'],
                     'type': g['type'], 'description': g['description'], 'members': g['members'],
                     'oceanMembers': list(g['members'])} for g in groups)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(combined, f, ensure_ascii=False, indent=1)
    ocean_total = sum(1 for i in range(COLS * ROWS) if terrain[i] in OCEAN_TYPES)
    covered = sum(len(g['members']) for g in combined)
    print('方案已保存: %s（%d 行省 / %d 格，其中海洋 %d 格）' % (path, len(combined), covered, ocean_total))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--apply', action='store_true', help='实际写入数据库')
    parser.add_argument('--save-plan', help='保存合并方案 JSON 到指定路径')
    parser.add_argument('--ocean-seeds', type=int, default=SEED_COUNT, help='海域核心数量')
    args = parser.parse_args()

    tiles = api('/worlds/%d/tiles' % WORLD_ID)
    provinces = api('/worlds/%d/provinces' % WORLD_ID)
    terrain = [t['terrain'] for t in tiles]
    landform = [t['landform'] for t in tiles]
    land_owner = [t.get('provinceId') or 0 for t in tiles]
    ocean = {i for i in range(COLS * ROWS) if terrain[i] in OCEAN_TYPES}
    dist_land = distance_to_land(ocean, terrain)
    seeds = pick_seeds(ocean, terrain, landform, dist_land, args.ocean_seeds,
                       random.Random(20261126))
    owner = assign_ocean(terrain, land_owner, seeds)
    missing = sum(1 for i in ocean if i not in owner)
    if missing:
        raise SystemExit('有 %d 个海洋格未分配，请检查种子覆盖' % missing)
    extensions, groups = build_groups(terrain, owner, land_owner,
                                      {p['name'] for p in provinces})
    print_plan(extensions, groups, terrain, provinces)
    if args.save_plan:
        save_plan(args.save_plan, groups, extensions, provinces, terrain)
    if args.apply:
        apply_plan(groups, extensions)


if __name__ == '__main__':
    main()
