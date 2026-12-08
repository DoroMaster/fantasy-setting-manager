# -*- coding: utf-8 -*-
"""根据定居点方案 JSON 渲染盖亚世界定居点分布预览图。

输出：frontend/docs/world-map/gaia-settlements-preview.png
仅用于方案展示：读取 gaia_settlement_plan.json，不修改业务数据库。
"""

import json
import math
import os
import sys
import urllib.request

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)

from generate_hex_world_preview import (  # noqa: E402
    COLS, ROWS, TERRAINS, hex_center, hex_points, load_font,
)
from generate_province_preview import blend  # noqa: E402
from generate_gaia_settlements import neighbors  # noqa: E402
from settlement_icon_draw import draw_settlement_icon  # noqa: E402

PLAN_PATH = os.path.join(HERE, 'gaia_settlement_plan.json')
OUT = os.path.join(ROOT, 'frontend', 'docs', 'world-map', 'gaia-settlements-preview.png')

TYPE_LABEL = {
    'VILLAGE': '村庄', 'TOWN': '乡镇',
    'CITY': '城市', 'CITY_CLUSTER': '城市群',
}
TYPE_MARK = {'VILLAGE': 3.0, 'TOWN': 4.0, 'CITY': 5.2, 'CITY_CLUSTER': 6.8}
TYPE_ORDER = ['VILLAGE', 'TOWN', 'CITY', 'CITY_CLUSTER']


def main():
    with urllib.request.urlopen('http://localhost:8080/api/world-map/worlds/1/tiles') as r:
        tiles = json.load(r)['data']
    terrain = [t['terrain'] for t in tiles]
    terrain_colors = {t['code']: t['color'] for t in TERRAINS}
    with open(PLAN_PATH, encoding='utf-8') as f:
        groups = json.load(f)

    radius = 3.4
    ox, oy = 46, 92
    map_w = int(math.sqrt(3) * radius * (COLS + 0.5)) + ox + 18
    map_h = int(1.5 * radius * (ROWS - 1) + 2 * radius) + oy + 24
    legend_x = map_w + 20
    legend_w = 356
    width = legend_x + legend_w
    height = max(map_h + 20, 780)

    image = Image.new('RGB', (width, height), '#f4efe3')
    draw = ImageDraw.Draw(image)
    draw.text((ox, 18), '盖亚世界 · 定居点分布预览', font=load_font(20, bold=True), fill='#3b3124')
    draw.text((ox, 48), '按行省分配名额，四级规模：村庄 / 乡镇 / 城市 / 城市群；共 %d 处、%d 地块。'
              % (len(groups), sum(len(g['members']) for g in groups)),
              font=load_font(12), fill='#6b6253')

    # 地形底色
    for i in range(COLS * ROWS):
        col, row = i % COLS, i // COLS
        cx, cy = hex_center(col, row, radius, ox, oy)
        pts = hex_points(cx, cy, radius)
        draw.polygon(pts, fill=terrain_colors[terrain[i]], outline='#ffffff')

    # 定居点着色（先大后小，保证城市群底色不被小聚落覆盖混乱）
    owner = {}
    for g in sorted(groups, key=lambda x: TYPE_ORDER.index(x['level'])):
        for i in g['members']:
            owner[i] = g['color']
    for i, color in owner.items():
        col, row = i % COLS, i // COLS
        cx, cy = hex_center(col, row, radius, ox, oy)
        pts = hex_points(cx, cy, radius)
        draw.polygon(pts, fill=blend(terrain_colors[terrain[i]], color, 0.55), outline='#ffffff')

    # 多格定居点边界线：只画归属不同的边，深色打底 + 定居点自身颜色内衬
    sid_of = {}
    for gi, g in enumerate(groups):
        if len(g['members']) > 1:
            for i in g['members']:
                sid_of[i] = (gi, g['color'])
    for i, (sid, color) in sid_of.items():
        col, row = i % COLS, i // COLS
        cx, cy = hex_center(col, row, radius, ox, oy)
        pts = hex_points(cx, cy, radius)
        for k, j in enumerate(neighbors(col, row)):
            other = sid_of.get(j, (None, None))[0]
            if other == sid:
                continue
            a, b = pts[k], pts[(k + 1) % 6]
            draw.line((a, b), fill='#14100c', width=3)
            draw.line((a, b), fill=color, width=2)

    # 符号与标签
    font_label = load_font(11, bold=True)
    font_small = load_font(10)
    placed_labels = []
    for g in groups:
        col = round(sum(i % COLS for i in g['members']) / len(g['members']))
        row = round(sum(i // COLS for i in g['members']) / len(g['members']))
        cx, cy = hex_center(col, row, radius, ox, oy)
        color = g['color']
        mark = TYPE_MARK[g['level']]
        draw_settlement_icon(draw, cx, cy, mark, g['level'], color)
        # 仅给城市群 / 城市打标签，避免村庄标签互相遮挡
        if g['level'] in ('CITY', 'CITY_CLUSTER'):
            text = g['name']
            tw = draw.textlength(text, font=font_label)
            ly = cy + mark + 5
            lx = min(max(cx - tw / 2 - 4, ox), map_w - tw - 12)
            # 简单去重叠：若与已有标签太近，向上偏移
            for px, py in placed_labels:
                if abs(lx - px) < tw and abs(ly - py) < 16:
                    ly = py - 18
            placed_labels.append((lx, ly))
            # 定居点标签：浅色羊皮纸底 + 左侧规模色条 + 深色字
            box = (lx, ly, lx + tw + 12, ly + 15)
            draw.rounded_rectangle(box, radius=3, fill='#f8f0dc', outline='#8a8172', width=1)
            draw.rounded_rectangle((lx, ly, lx + 3, ly + 15), radius=1, fill=color)
            draw.text((lx + 6, ly + 1), text, font=font_label, fill='#3b3124')

    # 图例
    y = oy + 6
    draw.text((legend_x, y), '规模图例', font=load_font(14, bold=True), fill='#3b3124')
    y += 26
    for level in TYPE_ORDER:
        cnt = sum(1 for g in groups if g['level'] == level)
        color = {'VILLAGE': '#a8875c', 'TOWN': '#c99a4e',
                 'CITY': '#cf6d4a', 'CITY_CLUSTER': '#a163b5'}[level]
        cx = legend_x + 13
        cy = y + 9
        draw_settlement_icon(draw, cx, cy, 13, level, color)
        draw.text((legend_x + 34, y), '%s  %d 处' % (TYPE_LABEL[level], cnt),
                  font=load_font(12), fill='#3b3124')
        y += 30

    y += 10
    draw.text((legend_x, y), '地形底色', font=load_font(14, bold=True), fill='#3b3124')
    legend_start = y + 24
    for idx, t in enumerate(TERRAINS):
        lx = legend_x + (idx // 5) * 174
        ly = legend_start + (idx % 5) * 22
        draw.rectangle((lx, ly + 2, lx + 16, ly + 16), fill=t['color'], outline='#8a8172')
        draw.text((lx + 22, ly + 2), t['label'], font=font_small, fill='#6b6253')
    y = legend_start + 5 * 22 + 10

    draw.text((legend_x, y), '选址规则', font=load_font(14, bold=True), fill='#3b3124')
    rules = [
        '• 47 行省按面积轮转分配名额',
        '• 中心按地形 / 水源 / 资源 / 地貌选点',
        '• 规模越大，中心间距要求越大',
        '• 成员从中心按适宜度优先扩张',
        '• 每格至多归属一个定居点，可与行省共存',
        '• 名称结合行省特色与局部自然特征',
    ]
    for k, line in enumerate(rules):
        draw.text((legend_x, y + 24 + k * 22), line, font=font_small, fill='#6b6253')

    draw.text((ox, map_h + 6), '说明：本图为方案预览，尚未写入数据库；村庄锚点较密，城市群 / 城市附名称标签。',
              font=font_small, fill='#8a8172')

    image.save(OUT)
    print('预览图已生成:', OUT, image.size)


if __name__ == '__main__':
    main()
