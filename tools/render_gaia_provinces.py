# -*- coding: utf-8 -*-
"""把盖亚世界行省方案渲染为静态预览图。

输入：tools/gaia_all_province_plan.json（陆省 + 海省，由两个生成脚本合并）
输出：frontend/docs/world-map/gaia-provinces-preview.png
可用 --plan 指定其它方案文件。
"""

import argparse
import json
import math
import os
import sys
import urllib.request

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)

from generate_hex_world_preview import COLS, ROWS, TERRAINS, hex_center, hex_points, load_font  # noqa: E402
from generate_gaia_provinces import neighbors, OCEAN_TYPES  # noqa: E402
from generate_province_preview import edge_of, blend  # noqa: E402

PLAN_PATH = os.path.join(HERE, 'gaia_all_province_plan.json')
OUT = os.path.join(ROOT, 'frontend', 'docs', 'world-map', 'gaia-provinces-preview.png')


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--plan', default=PLAN_PATH, help='行省方案 JSON')
    parser.add_argument('--out', default=OUT, help='预览图输出路径')
    args = parser.parse_args()
    plan = json.load(open(args.plan, encoding='utf-8'))
    with urllib.request.urlopen('http://localhost:8080/api/world-map/worlds/1/tiles') as r:
        tiles = json.load(r)['data']
    terrain = [t['terrain'] for t in tiles]
    colors = {t['code']: t['color'] for t in TERRAINS}

    province_of = [-1] * (COLS * ROWS)
    for k, group in enumerate(plan):
        for i in group['members']:
            province_of[i] = k

    radius = 4.55
    ox, oy = 34, 70
    map_w = int(math.sqrt(3) * radius * (COLS + 0.5)) + ox - 10
    map_h = int(1.5 * radius * (ROWS - 1) + 2 * radius) + oy + 8
    legend_x = map_w + 24
    per_col = 24
    legend_cols = max(1, math.ceil(len(plan) / per_col))
    legend_w = max(300, legend_cols * 145 + 10)
    width = legend_x + legend_w + 22
    height = max(map_h + 18, 820)

    image = Image.new('RGB', (width, height), '#f4efe3')
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((16, 54, map_w - 8, map_h), radius=10, fill='#e8dec9', outline='#c9bda5')

    font_title = load_font(19, bold=True)
    font_sub = load_font(12)
    font_label = load_font(10, bold=True)
    font_legend = load_font(11)
    draw.text((20, 16), '盖亚世界 · 自然行省划分', font=font_title, fill='#3b3124')
    sea_cells = sum(1 for code in terrain if code in OCEAN_TYPES)
    draw.text((260, 22), '%d 个行省 · %d 格（陆地 %d / 海域 %d）· 陆海可同省' % (
        len(plan), len(terrain), len(terrain) - sea_cells, sea_cells),
        font=font_sub, fill='#6b6253')

    for row in range(ROWS):
        for col in range(COLS):
            i = row * COLS + col
            cx, cy = hex_center(col, row, radius, ox, oy)
            pts = hex_points(cx, cy, radius)
            fill = colors[terrain[i]]
            k = province_of[i]
            if k >= 0:
                fill = blend(fill, plan[k]['color'], 0.34)
            draw.polygon(pts, fill=fill, outline='#ffffff')

    # 统一边境线：深色打底 + 金色内衬；相邻行省只在编号较小的一侧画，未归属侧不画
    for row in range(ROWS):
        for col in range(COLS):
            i = row * COLS + col
            k = province_of[i]
            if k < 0:
                continue
            cx, cy = hex_center(col, row, radius, ox, oy)
            pts = hex_points(cx, cy, radius)
            for ni in neighbors(col, row):
                other = province_of[ni]
                if other == k:
                    continue
                if other >= 0 and k > other:
                    continue
                nc, nr = ni % COLS, ni // COLS
                a, b = edge_of(col, row, nc, nr)
                seg = (pts[a][0], pts[a][1], pts[b][0], pts[b][1])
                draw.line(seg, fill='#2a2017', width=3)
                draw.line(seg, fill='#d8b45c', width=1)

    for k, group in enumerate(plan):
        members = group['members']
        col = round(sum(i % COLS for i in members) / len(members))
        row = round(sum(i // COLS for i in members) / len(members))
        cx, cy = hex_center(col, row, radius, ox, oy)
        text = group['name']
        tw = draw.textlength(text, font=font_label)
        lx = min(max(cx - tw / 2 - 4, 20), map_w - tw - 24)
        ly = max(cy - 18, 58)
        # 行省标签：深色锦旗 + 金色描边 + 金色字
        draw.rounded_rectangle((lx, ly, lx + tw + 10, ly + 16), radius=4,
                               fill='#1a140e', outline='#d8b45c', width=1)
        draw.text((lx + 5, ly + 2), text, font=font_label, fill='#e8c877')

    draw.text((legend_x, 58), '行省一览', font=load_font(14, bold=True), fill='#3b3124')
    sorted_plan = sorted(plan, key=lambda g: (-len(g['members']), g['name']))
    for idx, g in enumerate(sorted_plan):
        x = legend_x + (idx // per_col) * 145
        y = 84 + (idx % per_col) * 29
        draw.rectangle((x, y, x + 12, y + 12), fill=g['color'], outline='#8a8172')
        draw.text((x + 17, y - 1), g['name'], font=font_legend, fill='#3b3124')
        draw.text((x + 17, y + 13), '%s · %d格' % (g['category'], len(g['members'])),
                  font=font_sub, fill='#6b6253')

    image.save(args.out)
    print('预览图已生成:', args.out, image.size)


if __name__ == '__main__':
    main()
