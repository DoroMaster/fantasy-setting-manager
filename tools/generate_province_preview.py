# -*- coding: utf-8 -*-
"""生成行省编辑方案的静态预览图（基于盖亚世界现有地块数据）。

产出：frontend/docs/world-map/province-preview.png
仅用于方案展示：行省归属由固定种子按陆地 Voronoi 划分，不写入业务数据库。
"""

import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_hex_world_preview import (  # noqa: E402
    COLS, ROWS, ALPHABET, TERRAINS, RESOURCES, OCEAN_TYPES,
    hex_center, hex_points, draw_landform, load_font,
)

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, 'frontend', 'docs', 'world-map')
DATA_PATH = os.path.join(OUT_DIR, 'gaia-hex-data.js')
OUT_PATH = os.path.join(OUT_DIR, 'province-preview.png')
N = COLS * ROWS

PROVINCES = [
    ('苍岭行省', '#c98b3f'), ('赤原行省', '#b4543f'), ('银湾行省', '#5c8fa8'),
    ('暮森行省', '#4f7a4a'), ('铜丘行省', '#a97c46'), ('雪冠行省', '#9fb4c4'),
    ('曜石行省', '#6f5b78'), ('长河行省', '#427f8c'), ('霜原行省', '#8fa8a4'),
    ('翠泽行省', '#6b945c'), ('焦土行省', '#9c6a3e'), ('风蚀行省', '#b9a06a'),
    ('幽沼行省', '#64795a'), ('龙脊行省', '#8d5f57'),
]


def decode_data():
    text = open(DATA_PATH, encoding='utf-8').read().strip()
    data = json.loads(text[len('window.GAIA_HEX_DATA = '):].rstrip(';'))
    terrain_codes = [t['code'] for t in data['terrains']]
    landform_codes = [l['code'] for l in data['landforms']]
    res_by_code = {r['code']: r['color'] for r in data['resources']}
    terrain = [terrain_codes[ALPHABET.index(ch)] for ch in data['terrain']]
    landform = [None if ch == '-' else landform_codes[ALPHABET.index(ch)] for ch in data['landform']]
    resources = []
    for i in range(N):
        mask = 0
        for k in range(3):
            mask |= ALPHABET.index(data['resourceMask'][i * 3 + k]) << (12 - 6 * k)
        resources.append([data['resources'][j]['code'] for j in range(len(data['resources'])) if mask & (1 << j)])
    return terrain, landform, resources, res_by_code


def axial(col, row):
    return col - (row - (row & 1)) // 2, row


def hex_distance(a, b):
    aq, ar = axial(*a)
    bq, br = axial(*b)
    dq, dr = aq - bq, ar - br
    return (abs(dq) + abs(dr) + abs(dq + dr)) // 2


def neighbors(col, row):
    deltas = ([(0, -1), (1, -1), (-1, 0), (1, 0), (0, 1), (1, 1)]
              if row & 1 else
              [(-1, -1), (0, -1), (-1, 0), (1, 0), (-1, 1), (0, 1)])
    for dc, dr in deltas:
        nc, nr = col + dc, row + dr
        if 0 <= nc < COLS and 0 <= nr < ROWS:
            yield nc, nr


def assign_provinces(terrain):
    rng = random.Random(20261126)
    land = [i for i, t in enumerate(terrain) if t not in OCEAN_TYPES]
    rng.shuffle(land)
    seeds = []
    for i in land:
        col, row = i % COLS, i // COLS
        if all(hex_distance((col, row), (s % COLS, s // COLS)) >= 13 for s in seeds):
            seeds.append(i)
        if len(seeds) == len(PROVINCES):
            break
    province_of = [-1] * N
    for i in land:
        col, row = i % COLS, i // COLS
        best, best_d = -1, 10 ** 9
        for k, s in enumerate(seeds):
            d = hex_distance((col, row), (s % COLS, s // COLS))
            if d < best_d:
                best, best_d = k, d
        province_of[i] = best
    return province_of, seeds


def rgb(color):
    color = color.lstrip('#')
    return tuple(int(color[i:i + 2], 16) for i in (0, 2, 4))


def blend(a, b, t):
    ca, cb = rgb(a), rgb(b)
    return '#%02x%02x%02x' % tuple(int(ca[i] * (1 - t) + cb[i] * t) for i in range(3))


def edge_of(col, row, nc, nr):
    dc, dr = nc - col, nr - row
    if (dc, dr) == (-1, 0):
        return 4, 5
    if (dc, dr) == (1, 0):
        return 1, 2
    if row & 1:
        return {(0, -1): (5, 0), (1, -1): (0, 1), (0, 1): (3, 4), (1, 1): (2, 3)}.get((dc, dr), (0, 1))
    return {(-1, -1): (5, 0), (0, -1): (0, 1), (-1, 1): (3, 4), (0, 1): (2, 3)}.get((dc, dr), (0, 1))


def main():
    terrain, landform, resources, res_colors = decode_data()
    province_of, seeds = assign_provinces(terrain)
    terrain_colors = {t['code']: t['color'] for t in TERRAINS}

    radius = 4.8
    ox, oy = 42, 66
    map_w = int(math.sqrt(3) * radius * (COLS + 0.5)) + ox + 20
    map_h = int(1.5 * radius * (ROWS - 1) + 2 * radius) + oy + 44
    panel_x = map_w + 26
    panel_w = 350
    width = panel_x + panel_w + 24
    height = max(map_h + 20, 900)

    image = Image.new('RGB', (width, height), '#f2ecdd')
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((18, 18, map_w - 10, map_h - 10), radius=10, fill='#e8dec9', outline='#c9bda5')

    counts = [0] * len(PROVINCES)
    for pid in province_of:
        if pid >= 0:
            counts[pid] += 1

    for row in range(ROWS):
        for col in range(COLS):
            i = row * COLS + col
            cx, cy = hex_center(col, row, radius, ox, oy)
            pts = hex_points(cx, cy, radius)
            base = terrain_colors[terrain[i]]
            pid = province_of[i]
            fill = blend(base, PROVINCES[pid][1], 0.30) if pid >= 0 else base
            draw.polygon(pts, fill=fill, outline='#ffffff')
            if landform[i]:
                draw_landform(draw, cx, cy, radius, landform[i])
            for k, code in enumerate(resources[i][:3]):
                rx = cx + (k - 1) * 3.4
                ry = cy + radius * 0.55
                draw.ellipse((rx - 1.6, ry - 1.6, rx + 1.6, ry + 1.6),
                             fill=res_colors[code], outline='#fffaf0')

    for row in range(ROWS):
        for col in range(COLS):
            i = row * COLS + col
            pid = province_of[i]
            if pid < 0:
                continue
            cx, cy = hex_center(col, row, radius, ox, oy)
            pts = hex_points(cx, cy, radius)
            for nc, nr in neighbors(col, row):
                npid = province_of[nr * COLS + nc]
                if npid == pid:
                    continue
                a, b = edge_of(col, row, nc, nr)
                draw.line((pts[a][0], pts[a][1], pts[b][0], pts[b][1]),
                          fill=blend(PROVINCES[pid][1], '#2f2419', 0.35), width=2)

    font_label = load_font(13, bold=True)
    font_small = load_font(11)
    font_title = load_font(17, bold=True)
    font_h = load_font(13, bold=True)
    font_body = load_font(12)

    for k, seed in enumerate(seeds):
        cx, cy = hex_center(seed % COLS, seed // COLS, radius, ox, oy)
        text = '%s · %d' % (PROVINCES[k][0], counts[k])
        box = draw.textbbox((0, 0), text, font=font_label)
        w, h = box[2] - box[0] + 14, box[3] - box[1] + 8
        draw.rounded_rectangle((cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2),
                               radius=5, fill='#2f2419', outline=PROVINCES[k][1], width=2)
        draw.text((cx - w / 2 + 7, cy - h / 2 + 3), text, fill='#fff6e5', font=font_label)

    draw.text((42, 26), '盖亚世界 · 180 × 94 地块', fill='#4a3b28', font=font_title)
    draw.text((330, 30), '行省着色 / 边界 / 标签为方案预览效果', fill='#7a6a52', font=font_small)
    draw.text((42, map_h - 26), '陆地地块按固定种子划分为 14 个示例行省；海洋保持未划分。同一地块至多属于一个行省，地形与资源不变。',
              fill='#6b5c46', font=font_small)

    draw.rounded_rectangle((panel_x, 18, panel_x + panel_w, height - 18), radius=12,
                           fill='#20243a', outline='#d8b45a')
    px = panel_x + 18
    draw.text((px, 36), '行省编辑', fill='#e9c878', font=font_title)
    draw.text((px, 66), '选择行省后，用「划入 / 移出」笔刷调整成员', fill='#a7a9bd', font=font_small)

    y = 96
    draw.text((px, y), '行省列表', fill='#d8b45a', font=font_h)
    y += 24
    for k, (name, color) in enumerate(PROVINCES):
        active = k == 2
        if active:
            draw.rounded_rectangle((px - 6, y - 3, px + panel_w - 30, y + 24), radius=6,
                                   fill='#333a58', outline='#d8b45a')
        draw.rounded_rectangle((px, y + 2, px + 12, y + 14), radius=3, fill=color)
        draw.text((px + 20, y), name, fill='#f5f0e4' if active else '#c8cad6', font=font_body)
        draw.text((px + panel_w - 96, y), '%d 格' % counts[k], fill='#d8b45a', font=font_body)
        y += 29

    y += 12
    draw.text((px, y), '选中行省 · 银湾行省', fill='#d8b45a', font=font_h)
    y += 24
    fields = [('名称', PROVINCES[2][0]), ('类型', '海外领地'), ('颜色', PROVINCES[2][1]),
              ('所属阵营', '潮汐同盟'), ('地块数', '268')]
    for label, value in fields:
        draw.text((px, y), label, fill='#a7a9bd', font=font_small)
        draw.rounded_rectangle((px + 62, y - 3, px + panel_w - 36, y + 20), radius=4,
                               fill='#2c314b', outline='#4b5271')
        draw.text((px + 70, y), value, fill='#f5f0e4', font=font_body)
        y += 29

    y += 8
    draw.text((px, y), '统计（由成员地块汇总）', fill='#d8b45a', font=font_h)
    y += 24
    stat_lines = [('地块数', str(counts[2])), ('海洋地块', '148'), ('资源条目', '213'), ('占陆地比例', '3.7%')]
    for label, value in stat_lines:
        draw.text((px, y), label, fill='#a7a9bd', font=font_small)
        draw.text((px + panel_w - 96, y), value, fill='#f5f0e4', font=font_body)
        y += 22
    draw.text((px, y + 4), '改名 / 改色选择即存；成员调整停止绘制后批量提交', fill='#8d90a6', font=font_small)

    image.save(OUT_PATH)
    print('provinces:', len(PROVINCES), 'assigned tiles:', sum(counts))
    print('counts:', counts)
    print('saved', OUT_PATH)


if __name__ == '__main__':
    main()
