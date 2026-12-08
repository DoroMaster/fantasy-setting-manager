# -*- coding: utf-8 -*-
"""生成盖亚世界 180x94 六边形地块预览图与原型数据。

产出：
  frontend/docs/world-map/gaia-180x94-preview.png
  frontend/docs/world-map/gaia-hex-data.js
  frontend/docs/world-map/world-map-preview.html  (由模板注入数据生成)

规则与 docs/world-map/README.md 中的目录/兼容矩阵一致，随机种子固定，结果可复现。
"""

import json
import math
import os
import random
from collections import deque

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, 'frontend', 'docs', 'world-map')
COLS, ROWS = 180, 94
SEED = 'gaia-2026'
# 海洋家族：四种新地形，所有「是否海域」判定统一走这里
OCEAN_TYPES = ('COAST', 'DEEP_SEA', 'TRENCH', 'MID_OCEAN_RIDGE')

# 海洋拆分为四级：海岸 / 深海 / 海沟 / 洋中脊
TERRAINS = [
    {'code': 'COAST', 'label': '海岸', 'color': '#a4d3dd'},
    {'code': 'DEEP_SEA', 'label': '深海', 'color': '#7cabc4'},
    {'code': 'TRENCH', 'label': '海沟', 'color': '#4f6f91'},
    {'code': 'MID_OCEAN_RIDGE', 'label': '洋中脊', 'color': '#8fbcae'},
    {'code': 'LAKE', 'label': '湖泊', 'color': '#9fcddd'},
    {'code': 'RIVER', 'label': '大河', 'color': '#74adc9'},
    {'code': 'PLAIN', 'label': '平原', 'color': '#d9d99d'},
    {'code': 'HILL', 'label': '丘陵', 'color': '#c7b988'},
    {'code': 'MOUNTAIN', 'label': '山脉', 'color': '#ae9c85'},
    {'code': 'VOLCANO', 'label': '火山', 'color': '#a57462'},
    {'code': 'DESERT', 'label': '荒漠', 'color': '#e4cf93'},
    {'code': 'SWAMP', 'label': '沼泽', 'color': '#aebf9c'},
    {'code': 'ICE', 'label': '冰原', 'color': '#e7eef1'},
]

LANDFORMS = [
    {'code': 'FOREST', 'label': '森林', 'allowed': ['PLAIN']},
    {'code': 'RAINFOREST', 'label': '雨林', 'allowed': ['PLAIN']},
    {'code': 'GRASSLAND', 'label': '草原', 'allowed': ['PLAIN', 'HILL']},
    {'code': 'WETLAND', 'label': '湿地', 'allowed': ['PLAIN', 'SWAMP', 'LAKE']},
    {'code': 'WOODLAND', 'label': '疏林', 'allowed': ['HILL']},
    {'code': 'STONE_FOREST', 'label': '石林', 'allowed': ['HILL', 'MOUNTAIN', 'DESERT']},
    {'code': 'SNOWCAP', 'label': '雪顶', 'allowed': ['MOUNTAIN']},
    {'code': 'GLACIER', 'label': '冰川', 'allowed': ['MOUNTAIN', 'ICE']},
    {'code': 'CRATER', 'label': '火山口', 'allowed': ['VOLCANO']},
    {'code': 'LAVA_FIELD', 'label': '熔岩流', 'allowed': ['VOLCANO']},
    {'code': 'ASH_FIELD', 'label': '火山灰原', 'allowed': ['VOLCANO']},
    {'code': 'REED', 'label': '芦苇荡', 'allowed': ['SWAMP', 'LAKE']},
    {'code': 'RAPIDS', 'label': '急流', 'allowed': ['RIVER']},
    {'code': 'REEF', 'label': '礁石', 'allowed': ['COAST']},
    {'code': 'ATOLL', 'label': '环礁', 'allowed': ['COAST']},
]

RESOURCES = [
    {'code': 'IRON_ORE', 'label': '铁矿', 'color': '#6c7480', 'allowed': ['HILL', 'MOUNTAIN', 'VOLCANO'], 'weight': 0.10},
    {'code': 'COAL', 'label': '煤矿', 'color': '#4b5563', 'allowed': ['PLAIN', 'HILL', 'MOUNTAIN'], 'weight': 0.07},
    {'code': 'MITHRIL', 'label': '秘银矿', 'color': '#6f9bd1', 'allowed': ['MOUNTAIN', 'VOLCANO'], 'weight': 0.025},
    {'code': 'CRYSTAL', 'label': '水晶矿', 'color': '#9b7fd4', 'allowed': ['MOUNTAIN', 'VOLCANO'], 'weight': 0.03},
    {'code': 'GOLD', 'label': '金矿', 'color': '#c99022', 'allowed': ['HILL', 'MOUNTAIN', 'RIVER'], 'weight': 0.035},
    {'code': 'OBSIDIAN', 'label': '黑曜石', 'color': '#3c3340', 'allowed': ['VOLCANO'], 'weight': 0.06},
    {'code': 'SULFUR', 'label': '硫磺', 'color': '#c6a93b', 'allowed': ['VOLCANO', 'DESERT'], 'weight': 0.05},
    {'code': 'TIMBER', 'label': '木材', 'color': '#4d7f3f', 'allowed': ['PLAIN', 'HILL'], 'weight': 0.14},
    {'code': 'MANDRAKE', 'label': '曼陀罗草', 'color': '#a3559a', 'allowed': ['PLAIN', 'SWAMP', 'HILL'], 'weight': 0.03},
    {'code': 'HERBS', 'label': '草药', 'color': '#5da25c', 'allowed': ['PLAIN', 'SWAMP', 'HILL'], 'weight': 0.05},
    {'code': 'HORSE', 'label': '马', 'color': '#b07b4d', 'allowed': ['PLAIN', 'HILL'], 'weight': 0.07},
    {'code': 'FISH', 'label': '鱼获', 'color': '#2f8faf', 'allowed': list(OCEAN_TYPES) + ['LAKE', 'RIVER'], 'weight': 0.12},
    {'code': 'SALT', 'label': '盐', 'color': '#d9d2bd', 'allowed': ['DESERT', 'LAKE'] + list(OCEAN_TYPES), 'weight': 0.05},
    {'code': 'CORAL', 'label': '珊瑚', 'color': '#e2776d', 'allowed': list(OCEAN_TYPES), 'weight': 0.07},
]

ALPHABET = '0123456789abcdefghijklmnopqrstuvwxyz'
TERRAIN_INDEX = {t['code']: i for i, t in enumerate(TERRAINS)}
LANDFORM_INDEX = {l['code']: i for i, l in enumerate(LANDFORMS)}
RESOURCE_INDEX = {r['code']: i for i, r in enumerate(RESOURCES)}
N = COLS * ROWS
LAND_ALLOW = {l['code']: set(l['allowed']) for l in LANDFORMS}
RES_ALLOW = {r['code']: set(r['allowed']) for r in RESOURCES}
# 生成阶段先用 OCEAN 哨兵产出海陆/湖泊/河流与地貌资源，最后一步再拆成四地形；
# 这里让兼容矩阵同时接受哨兵，导出给目录时仍只含真实地形代码。
for _m in (LAND_ALLOW, RES_ALLOW):
    for _set in _m.values():
        if any(_c in OCEAN_TYPES for _c in _set):
            _set.add('OCEAN')
rng = random.Random(20261125)


def idx(col, row):
    return row * COLS + col


def neighbors(col, row):
    deltas = ([(0, -1), (1, -1), (-1, 0), (1, 0), (0, 1), (1, 1)]
              if row & 1 else
              [(-1, -1), (0, -1), (-1, 0), (1, 0), (-1, 1), (0, 1)])
    for dc, dr in deltas:
        nc, nr = col + dc, row + dr
        if 0 <= nc < COLS and 0 <= nr < ROWS:
            yield nc, nr


def axial(col, row):
    return col - (row - (row & 1)) // 2, row


def hex_distance(a, b):
    aq, ar = axial(*a)
    bq, br = axial(*b)
    dq, dr = aq - bq, ar - br
    return (abs(dq) + abs(dr) + abs(dq + dr)) // 2


def hash2(ix, iy, seed):
    v = math.sin(ix * 127.1 + iy * 311.7 + seed * 74.7) * 43758.5453123
    return v - math.floor(v)


def smooth(t):
    return t * t * (3 - 2 * t)


def value_noise(x, y, seed):
    ix, iy = math.floor(x), math.floor(y)
    fx, fy = x - ix, y - iy
    a, b = hash2(ix, iy, seed), hash2(ix + 1, iy, seed)
    c, d = hash2(ix, iy + 1, seed), hash2(ix + 1, iy + 1, seed)
    u, v = smooth(fx), smooth(fy)
    return (a * (1 - u) + b * u) * (1 - v) + (c * (1 - u) + d * u) * v


def fbm(x, y, seed, octaves=4):
    total, amp, freq, norm = 0.0, 0.5, 1.0, 0.0
    for o in range(octaves):
        total += amp * value_noise(x * freq, y * freq, seed + o * 13)
        norm += amp
        amp *= 0.5
        freq *= 2.0
    return total / norm


def bfs_distance(sources):
    dist = [-1] * N
    queue = deque()
    for i in sources:
        dist[i] = 0
        queue.append(i)
    while queue:
        i = queue.popleft()
        row, col = divmod(i, COLS)
        for nc, nr in neighbors(col, row):
            ni = idx(nc, nr)
            if dist[ni] < 0:
                dist[ni] = dist[i] + 1
                queue.append(ni)
    return dist


def split_ocean(terrain, height, dist_land):
    """将生成阶段的 OCEAN 掩膜拆分为海岸 / 深海 / 海沟 / 洋中脊。

    判定完全确定（只用高度场、离陆距离与固定种子噪声），不消耗 rng，
    因此不改变既有陆地、湖泊、河流、地貌与资源的生成序列。
    """
    sea_level = sorted(height)[int(N * 0.52)]
    min_h = min(height)
    span = max(1e-6, sea_level - min_h)
    ridge = [0.0] * N
    trench = [0.0] * N
    for row in range(ROWS):
        for col in range(COLS):
            i = idx(col, row)
            cx = col + 0.5 * (row & 1)
            ridge[i] = 1 - abs(2 * fbm(cx * 0.024 + 40, row * 0.024 + 70, 241, 3) - 1)
            trench[i] = 1 - abs(2 * fbm(cx * 0.020 + 90, row * 0.020 + 30, 317, 3) - 1)
    for i in range(N):
        if terrain[i] != 'OCEAN':
            continue
        depth = (sea_level - height[i]) / span
        d = dist_land[i]
        if d <= 2 or depth < 0.09:
            terrain[i] = 'COAST'
        elif depth > 0.42 and trench[i] > 0.93 and d >= 4:
            terrain[i] = 'TRENCH'
        elif depth > 0.22 and ridge[i] > 0.93 and d >= 4:
            terrain[i] = 'MID_OCEAN_RIDGE'
        else:
            terrain[i] = 'DEEP_SEA'


def generate():
    height = [0.0] * N
    moist = [0.0] * N
    shade = [0.0] * N
    for row in range(ROWS):
        for col in range(COLS):
            cx = col + 0.5 * (row & 1)
            i = idx(col, row)
            edge = min(col, COLS - 1 - col, row, ROWS - 1 - row)
            falloff = max(0.0, 1.0 - edge / 14.0) * 0.10
            height[i] = (0.58 * fbm(cx * 0.022, row * 0.022, 11, 4)
                         + 0.28 * fbm(cx * 0.060, row * 0.060, 23, 3)
                         + 0.14 * fbm(cx * 0.150, row * 0.150, 37, 2)) - falloff
            moist[i] = (0.72 * fbm(cx * 0.030 + 30, row * 0.030 + 70, 59, 3)
                        + 0.28 * fbm(cx * 0.090, row * 0.090, 71, 2))
            shade[i] = fbm(cx * 0.11 + 5, row * 0.11 + 9, 97, 2)

    ordered = sorted(height)
    sea_level = ordered[int(N * 0.52)]
    max_land = ordered[-1]
    terrain = [None] * N
    for row in range(ROWS):
        for col in range(COLS):
            i = idx(col, row)
            h = height[i]
            if h < sea_level:
                terrain[i] = 'OCEAN'
                continue
            cx = col + 0.5 * (row & 1)
            lat = abs(row / (ROWS - 1) - 0.5) * 2
            temp = 1 - lat * 0.95 + 0.10 * (fbm(cx * 0.02, row * 0.02, 83, 2) - 0.5)
            hn = (h - sea_level) / max(0.001, max_land - sea_level)
            m = moist[i]
            if temp < 0.10 or (hn > 0.80 and temp < 0.28):
                terrain[i] = 'ICE'
            elif hn < 0.10:
                terrain[i] = 'PLAIN'
            elif hn < 0.42:
                if m < 0.30 and temp > 0.55:
                    terrain[i] = 'DESERT'
                elif m > 0.72:
                    terrain[i] = 'SWAMP'
                else:
                    terrain[i] = 'PLAIN'
            elif hn < 0.66:
                terrain[i] = 'HILL'
            else:
                terrain[i] = 'MOUNTAIN'

    # 火山热点：5 个簇，核心必为火山，外围概率递减
    peaks = sorted((i for i in range(N) if terrain[i] == 'MOUNTAIN'),
                   key=lambda i: -height[i])
    centers = []
    for i in peaks:
        row, col = divmod(i, COLS)
        if all(hex_distance((col, row), c) > 24 for c in centers):
            centers.append((col, row))
        if len(centers) >= 5:
            break
    for center in centers:
        for row in range(max(0, center[1] - 3), min(ROWS, center[1] + 4)):
            for col in range(max(0, center[0] - 3), min(COLS, center[0] + 4)):
                d = hex_distance((col, row), center)
                if d <= 1 or (d <= 3 and rng.random() < 0.60 - d * 0.15):
                    terrain[idx(col, row)] = 'VOLCANO'

    dist_ocean = bfs_distance([i for i, t in enumerate(terrain) if t == 'OCEAN'])

    # 湖泊：低洼湿润内陆小片积水
    lake_seeds = [i for i in range(N)
                  if terrain[i] in ('PLAIN', 'HILL', 'SWAMP')
                  and moist[i] > 0.45 and height[i] < sea_level + 0.060
                  and rng.random() < 0.020]
    rng.shuffle(lake_seeds)
    for seed_i in lake_seeds[:30]:
        row, col = divmod(seed_i, COLS)
        cur = seed_i
        for _ in range(rng.randint(2, 6)):
            terrain[cur] = 'LAKE'
            row, col = divmod(cur, COLS)
            cand = [idx(nc, nr) for nc, nr in neighbors(col, row)
                    if terrain[idx(nc, nr)] not in ('OCEAN', 'LAKE', 'VOLCANO')]
            if not cand:
                break
            cur = min(cand, key=lambda i: height[i])

    # 大河：从山地追踪到海洋。允许极小上坡越过局部洼地边缘，避免河流过早断流。
    sources = [i for i in range(N) if terrain[i] in ('MOUNTAIN', 'HILL')
               and height[i] > sea_level + 0.05]
    rng.shuffle(sources)
    used = []
    carved = 0
    for source in sources:
        if carved >= 60:
            break
        row, col = divmod(source, COLS)
        if any(hex_distance((col, row), c) < 10 for c in used):
            continue
        used.append((col, row))
        cur, path = source, []
        seen = set()
        for _ in range(240):
            if cur in seen:
                break
            seen.add(cur)
            r, c = divmod(cur, COLS)
            if terrain[cur] in ('OCEAN', 'LAKE'):
                break
            cand = [idx(nc, nr) for nc, nr in neighbors(c, r)
                    if terrain[idx(nc, nr)] != 'VOLCANO' and idx(nc, nr) not in seen]
            if not cand:
                break
            path.append(cur)

            def score(ni):
                climb = max(0.0, height[ni] - height[cur])
                descent = max(0.0, height[cur] - height[ni])
                return climb * 2.6 - descent * 0.9 \
                    + (dist_ocean[ni] - dist_ocean[cur]) * 0.0022 + rng.random() * 0.004

            cur = min(cand, key=score)
        if len(path) < 10:
            continue
        carved += 1
        for p in path:
            if terrain[p] not in ('OCEAN', 'LAKE'):
                terrain[p] = 'RIVER'

    dist_land = bfs_distance([i for i, t in enumerate(terrain) if t != 'OCEAN'])

    landform = [None] * N
    resources = [[] for _ in range(N)]
    for row in range(ROWS):
        for col in range(COLS):
            i = idx(col, row)
            t = terrain[i]
            m = moist[i]
            hn = (height[i] - sea_level) / max(0.001, max_land - sea_level)
            lat = abs(row / (ROWS - 1) - 0.5) * 2
            temp = 1 - lat * 0.95
            d_land = dist_land[i]
            p = rng.random()
            lf = None
            if t == 'OCEAN':
                if d_land <= 2 and p < 0.30:
                    lf = 'REEF'
                elif d_land <= 1 and p > 0.985:
                    lf = 'ATOLL'
            elif t == 'PLAIN':
                if m > 0.78 and temp > 0.55 and p < 0.70:
                    lf = 'RAINFOREST'
                elif m > 0.52 and p < 0.58:
                    lf = 'FOREST'
                elif m < 0.30 and p < 0.38:
                    lf = 'GRASSLAND'
                elif p > 0.93:
                    lf = 'WETLAND'
            elif t == 'HILL':
                if m > 0.55 and p < 0.40:
                    lf = 'WOODLAND'
                elif p < 0.18:
                    lf = 'STONE_FOREST'
                elif p > 0.86:
                    lf = 'GRASSLAND'
            elif t == 'MOUNTAIN':
                if (hn > 0.82 or temp < 0.30) and p < 0.78:
                    lf = 'SNOWCAP'
                elif p < 0.22:
                    lf = 'STONE_FOREST'
                elif temp < 0.35 and p > 0.85:
                    lf = 'GLACIER'
            elif t == 'VOLCANO':
                lf = 'CRATER' if p < 0.25 else ('LAVA_FIELD' if p < 0.62 else 'ASH_FIELD')
            elif t == 'DESERT':
                if p < 0.10:
                    lf = 'STONE_FOREST'
            elif t == 'SWAMP':
                lf = 'WETLAND' if p < 0.60 else ('REED' if p < 0.85 else None)
            elif t == 'LAKE':
                if p < 0.18:
                    lf = 'REED'
            elif t == 'RIVER':
                if p < 0.12:
                    lf = 'RAPIDS'
            elif t == 'ICE':
                if p < 0.50:
                    lf = 'GLACIER'
            if lf and t not in LAND_ALLOW[lf]:
                lf = None
            landform[i] = lf

            chosen = []
            for res in RESOURCES:
                code = res['code']
                if t not in RES_ALLOW[code]:
                    continue
                w = res['weight']
                if code == 'TIMBER':
                    w = 0.24 if lf in ('FOREST', 'RAINFOREST', 'WOODLAND') else 0.01
                elif code == 'CORAL':
                    w = 0.32 if lf in ('REEF', 'ATOLL') else 0.005
                elif code == 'MANDRAKE':
                    w = 0.06 if lf in ('FOREST', 'RAINFOREST', 'WETLAND') else w
                elif code == 'FISH':
                    w = 0.16 if t in ('LAKE', 'RIVER') else w
                if rng.random() < w:
                    chosen.append(code)
                if len(chosen) >= 3:
                    break
            resources[i] = chosen

    # 最后一步：把海洋掩膜拆成四种地形（不影响此前 rng 序列）
    split_ocean(terrain, height, dist_land)
    return terrain, landform, resources, dist_ocean, shade


def hex_center(col, row, radius, ox, oy):
    return (ox + math.sqrt(3) * radius * (col + 0.5 * (row & 1)),
            oy + 1.5 * radius * row)


def hex_points(cx, cy, radius):
    return [(cx + radius * math.cos(math.radians(-90 + 60 * i)),
             cy + radius * math.sin(math.radians(-90 + 60 * i))) for i in range(6)]


def tint(color, shade):
    color = color.lstrip('#')
    k = 0.90 + shade * 0.20
    rgb = [max(0, min(255, int(int(color[i:i + 2], 16) * k))) for i in (0, 2, 4)]
    return '#%02x%02x%02x' % tuple(rgb)


def draw_landform(draw, cx, cy, r, code):
    if code == 'FOREST':
        for dx, dy in ((-3, -1), (2, -2), (-1, 3)):
            draw.polygon([(cx + dx, cy + dy - 3), (cx + dx - 2.4, cy + dy + 2),
                          (cx + dx + 2.4, cy + dy + 2)], fill='#3f6b3b')
    elif code == 'RAINFOREST':
        for dx, dy in ((-4, -2), (0, -3), (4, -1), (-2, 3), (3, 3)):
            draw.ellipse((cx + dx - 2, cy + dy - 2, cx + dx + 2, cy + dy + 2), fill='#2f6135')
    elif code == 'GRASSLAND':
        for dx in (-3, 1, 4):
            draw.line((cx + dx, cy - 2, cx + dx - 1, cy + 3), fill='#7f9a4e', width=1)
    elif code == 'WOODLAND':
        for dx, dy in ((-3, 0), (3, 1)):
            draw.ellipse((cx + dx - 2, cy + dy - 2, cx + dx + 2, cy + dy + 2), fill='#5b7f45')
    elif code == 'STONE_FOREST':
        for dx in (-4, 0, 4):
            draw.line((cx + dx, cy + 3, cx + dx + 1, cy - 4), fill='#72685d', width=2)
    elif code == 'SNOWCAP':
        draw.polygon([(cx - r * 0.7, cy - r * 0.2), (cx, cy - r * 0.8),
                      (cx + r * 0.7, cy - r * 0.2), (cx, cy + r * 0.1)], fill='#f6f8f8')
    elif code == 'GLACIER':
        for dx in (-4, 0, 4):
            draw.line((cx + dx - 2, cy + 3, cx + dx + 2, cy - 3), fill='#c5dfe8', width=2)
    elif code == 'CRATER':
        draw.ellipse((cx - 4, cy - 3, cx + 4, cy + 3), outline='#5c3b33', width=2)
        draw.ellipse((cx - 1.5, cy - 1, cx + 1.5, cy + 1), fill='#d7793f')
    elif code == 'LAVA_FIELD':
        for dx, dy in ((-3, -1), (2, 2), (1, -3)):
            draw.ellipse((cx + dx - 1.5, cy + dy - 1.5, cx + dx + 1.5, cy + dy + 1.5), fill='#e17a36')
    elif code == 'ASH_FIELD':
        for dx, dy in ((-3, 0), (1, -2), (4, 2)):
            draw.point((cx + dx, cy + dy), fill='#6e6763')
    elif code == 'REED':
        for dx in (-3, 0, 3):
            draw.line((cx + dx, cy + 3, cx + dx + 1, cy - 3), fill='#6d8a48', width=1)
    elif code == 'RAPIDS':
        draw.line((cx - 4, cy - 1, cx - 1, cy + 1, cx + 2, cy - 1, cx + 4, cy + 1), fill='#eef6fa', width=1)
    elif code == 'REEF':
        draw.arc((cx - 5, cy - 4, cx + 5, cy + 4), 200, 340, fill='#4ea5b3', width=2)
    elif code == 'ATOLL':
        draw.ellipse((cx - 5, cy - 4, cx + 5, cy + 4), outline='#e9dfb4', width=2)
        draw.ellipse((cx - 2, cy - 1.5, cx + 2, cy + 1.5), fill='#79c2ce')
    elif code == 'WETLAND':
        for dx, dy in ((-4, 1), (2, -2), (4, 3)):
            draw.ellipse((cx + dx - 2, cy + dy - 1.5, cx + dx + 2, cy + dy + 1.5), fill='#7fa08c')


def load_font(size, bold=False):
    candidates = (['C:/Windows/Fonts/msyhbd.ttc'] if bold else []) + [
        'C:/Windows/Fonts/msyh.ttc', 'C:/Windows/Fonts/simsun.ttc']
    for path in candidates:
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def render_png(terrain, landform, resources, shade, out_path):
    radius = 7.6
    ox, oy = 66, 82
    width = int(math.sqrt(3) * radius * (COLS + 0.5)) + ox + 26
    height = int(1.5 * radius * (ROWS - 1) + 2 * radius) + oy + 156
    image = Image.new('RGB', (width, height), '#f5efe1')
    draw = ImageDraw.Draw(image)
    font_title = load_font(25, bold=True)
    font_sub = load_font(13)
    font_legend = load_font(12)

    draw.text((ox, 22), '盖亚世界 · 六边形地块地图预览', fill='#332a1d', font=font_title)
    counts = {t['code']: terrain.count(t['code']) for t in TERRAINS}
    ocean_total = sum(counts.get(c, 0) for c in OCEAN_TYPES)
    draw.text((ox, 57),
              '180 列 × 94 行 = 16,920 地块   ·   地形 %d 类 / 地貌 %d 类 / 资源 %d 类   ·   海域 %.1f%%'
              % (len(TERRAINS), len(LANDFORMS), len(RESOURCES), ocean_total * 100.0 / N),
              fill='#6b5c46', font=font_sub)

    for row in range(ROWS):
        for col in range(COLS):
            i = idx(col, row)
            cx, cy = hex_center(col, row, radius, ox, oy)
            pts = hex_points(cx, cy, radius - 0.18)
            code = terrain[i]
            draw.polygon(pts, fill=tint(TERRAINS[TERRAIN_INDEX[code]]['color'], shade[i]),
                         outline='#ffffff')
            if landform[i]:
                draw_landform(draw, cx, cy, radius, landform[i])
            res = resources[i]
            if res:
                for n, rcode in enumerate(res):
                    rx = cx + (n - (len(res) - 1) / 2.0) * 3.6
                    ry = cy + radius * 0.52
                    color = RESOURCES[RESOURCE_INDEX[rcode]]['color']
                    draw.ellipse((rx - 1.6, ry - 1.6, rx + 1.6, ry + 1.6), fill=color,
                                 outline='#ffffff')

    ly = oy + int(1.5 * radius * (ROWS - 1) + 2 * radius) + 18
    draw.text((ox, ly), '地形', fill='#4a3b28', font=font_sub)
    x = ox + 36
    for t in TERRAINS:
        draw.rectangle((x, ly + 2, x + 14, ly + 14), fill=t['color'], outline='#a89b83')
        draw.text((x + 18, ly), '%s %d' % (t['label'], counts[t['code']]), fill='#4a3b28', font=font_legend)
        x += 118
    ly += 26
    draw.text((ox, ly), '资源', fill='#4a3b28', font=font_sub)
    x = ox + 36
    for r in RESOURCES:
        draw.ellipse((x, ly + 3, x + 10, ly + 13), fill=r['color'], outline='#ffffff')
        draw.text((x + 14, ly), r['label'], fill='#4a3b28', font=font_legend)
        x += 70
        if x > width - 110:
            x = ox + 36
            ly += 20
    ly += 32
    draw.text((ox, ly), '地貌以纹理表示：森林/雨林/草原/石林/雪顶/火山口/礁石/环礁等，每个地块至多一种；资源以底部圆点表示，每个地块可多种。',
              fill='#6b5c46', font=font_sub)
    image.save(out_path)
    return counts


def pack(terrain, landform, resources):
    terrain_s = ''.join(ALPHABET[TERRAIN_INDEX[t]] for t in terrain)
    landform_s = ''.join(ALPHABET[LANDFORM_INDEX[l]] if l else '-' for l in landform)
    mask_s = ''.join(
        ''.join(ALPHABET[(m >> (6 * k)) & 63] for k in (2, 1, 0))
        for m in (sum(1 << RESOURCE_INDEX[r] for r in rs) for rs in resources))
    return terrain_s, landform_s, mask_s


def write_data(terrain_s, landform_s, mask_s, out_path):
    data = {
        'cols': COLS, 'rows': ROWS, 'seed': SEED,
        'terrains': [{'code': t['code'], 'label': t['label'], 'color': t['color']} for t in TERRAINS],
        'landforms': [{'code': l['code'], 'label': l['label'], 'allowed': l['allowed']} for l in LANDFORMS],
        'resources': [{'code': r['code'], 'label': r['label'], 'color': r['color'], 'allowed': r['allowed']} for r in RESOURCES],
        'terrain': terrain_s, 'landform': landform_s, 'resourceMask': mask_s,
    }
    with open(out_path, 'w', encoding='utf-8') as f:
        f.write('window.GAIA_HEX_DATA = ')
        json.dump(data, f, ensure_ascii=False, separators=(',', ':'))
        f.write(';\n')


def inject_template(data_js):
    template = os.path.join(OUT_DIR, 'world-map-preview.template.html')
    target = os.path.join(OUT_DIR, 'world-map-preview.html')
    if not os.path.exists(template):
        print('template not found, skip html generation:', template)
        return
    with open(template, encoding='utf-8') as f:
        html = f.read()
    if '/*__HEX_DATA__*/' not in html:
        raise RuntimeError('placeholder /*__HEX_DATA__*/ missing in template')
    with open(target, 'w', encoding='utf-8') as f:
        f.write(html.replace('/*__HEX_DATA__*/', data_js.strip()))


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    terrain, landform, resources, _, shade = generate()
    counts = render_png(terrain, landform, resources, shade,
                        os.path.join(OUT_DIR, 'gaia-180x94-preview.png'))
    terrain_s, landform_s, mask_s = pack(terrain, landform, resources)
    data_js_path = os.path.join(OUT_DIR, 'gaia-hex-data.js')
    write_data(terrain_s, landform_s, mask_s, data_js_path)
    with open(data_js_path, encoding='utf-8') as f:
        inject_template(f.read())
    print('tiles:', N, 'ocean:', sum(counts[c] for c in OCEAN_TYPES),
          {c: counts[c] for c in OCEAN_TYPES}, 'river:', counts['RIVER'],
          'lake:', counts['LAKE'], 'volcano:', counts['VOLCANO'])
    print('outputs in', OUT_DIR)


if __name__ == '__main__':
    main()
