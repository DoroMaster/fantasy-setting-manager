# -*- coding: utf-8 -*-
"""定居点四级规模效果的静态预览图（示例数据，不写入数据库）。

输出：frontend/docs/world-map/settlement-preview.png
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

from generate_hex_world_preview import COLS, ROWS, TERRAINS, OCEAN_TYPES, hex_center, hex_points, load_font  # noqa: E402
from generate_gaia_provinces import neighbors  # noqa: E402
from generate_province_preview import blend  # noqa: E402
from settlement_icon_draw import draw_settlement_icon  # noqa: E402

OUT = os.path.join(ROOT, 'frontend', 'docs', 'world-map', 'settlement-preview.png')

# 四级规模：名称、类型、颜色、符号半径、示例中心、成员数
SAMPLES = [
    ('青篱村', 'VILLAGE', '#a8875c', 4.6, (100, 55), 3),
    ('石桥镇', 'TOWN', '#c99a4e', 6.0, (110, 58), 5),
    ('赤炎城', 'CITY', '#cf6d4a', 7.4, (116, 51), 7),
    ('星辉城市群', 'CITY_CLUSTER', '#a163b5', 9.0, (123, 61), 9),
]
TYPE_LABEL = {'VILLAGE': '村庄', 'TOWN': '乡镇', 'CITY': '城市', 'CITY_CLUSTER': '城市群'}


def pick_members(terrain, center, count):
    """以目标坐标附近优先，取 count 个陆地块作为示例成员。"""
    col, row = center
    candidates = []
    for dr in range(-3, 4):
        for dc in range(-3, 4):
            c, r = col + dc, row + dr
            if not (0 <= c < COLS and 0 <= r < ROWS):
                continue
            i = r * COLS + c
            if terrain[i] not in OCEAN_TYPES:
                candidates.append((abs(dc) + abs(dr), i))
    candidates.sort(key=lambda x: (x[0], x[1]))
    return [i for _, i in candidates[:count]]


def main():
    with urllib.request.urlopen('http://localhost:8080/api/world-map/worlds/1/tiles') as r:
        tiles = json.load(r)['data']
    terrain = [t['terrain'] for t in tiles]
    colors = {t['code']: t['color'] for t in TERRAINS}

    radius = 6.0
    ox, oy = 42, 76
    c0, c1, r0, r1 = 92, 132, 45, 68
    map_w = int(math.sqrt(3) * radius * (c1 - c0 + 0.5)) + ox + 10
    map_h = int(1.5 * radius * (r1 - r0 - 1) + 2 * radius) + oy + 12
    legend_x = map_w + 18
    width = legend_x + 300
    height = max(map_h + 20, 640)

    image = Image.new('RGB', (width, height), '#f4efe3')
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((16, 54, map_w - 8, map_h), radius=10, fill='#e8dec9', outline='#c9bda5')
    draw.text((20, 16), '盖亚世界 · 定居点四级规模预览', font=load_font(19, bold=True), fill='#3b3124')
    draw.text((330, 22), '示例数据：村庄 → 乡镇 → 城市 → 城市群（一个定居点占多格）',
              font=load_font(12), fill='#6b6253')

    owner = {}
    groups = []
    for name, typ, color, mark, center, count in SAMPLES:
        members = pick_members(terrain, center, count)
        groups.append((name, typ, color, mark, members))
        for i in members:
            owner[i] = color

    for row in range(r0, r1 + 1):
        for col in range(c0, c1 + 1):
            i = row * COLS + col
            cx, cy = hex_center(col - c0, row - r0, radius, ox, oy)
            pts = hex_points(cx, cy, radius)
            fill = colors[terrain[i]]
            if i in owner:
                fill = blend(fill, owner[i], 0.40)
            draw.polygon(pts, fill=fill, outline='#ffffff')

    font_label = load_font(11, bold=True)
    for name, typ, color, mark, members in groups:
        col = round(sum(i % COLS for i in members) / len(members))
        row = round(sum(i // COLS for i in members) / len(members))
        cx, cy = hex_center(col - c0, row - r0, radius, ox, oy)
        draw_settlement_icon(draw, cx, cy, mark, typ, color)
        text = '%s·%s' % (TYPE_LABEL[typ], name)
        tw = draw.textlength(text, font=font_label)
        ly = cy + mark + 7
        lx = min(max(cx - tw / 2 - 5, 20), map_w - tw - 26)
        # 定居点标签：浅色羊皮纸底 + 左侧规模色条 + 深色字
        draw.rounded_rectangle((lx, ly, lx + tw + 12, ly + 17), radius=4,
                               fill='#f8f0dc', outline='#8a8172', width=1)
        draw.rounded_rectangle((lx, ly, lx + 3, ly + 17), radius=1, fill=color)
        draw.text((lx + 7, ly + 2), text, font=font_label, fill='#3b3124')

    draw.text((legend_x, 58), '规模对照', font=load_font(14, bold=True), fill='#3b3124')
    for idx, (name, typ, color, mark, members) in enumerate(groups):
        y = 90 + idx * 62
        draw.text((legend_x, y), TYPE_LABEL[typ], font=load_font(12, bold=True), fill='#3b3124')
        draw.text((legend_x, y + 18), '%s · %d 格' % (name, len(members)), font=load_font(11), fill='#6b6253')
        draw_settlement_icon(draw, legend_x + 148, y + 10, 12, typ, color)

    draw.text((legend_x, 360), '渲染规则', font=load_font(14, bold=True), fill='#3b3124')
    for idx, line in enumerate([
        '地块底色：地形原色 + 定居点半透明着色',
        '分级图标：小屋 / 烟囱屋舍 / 城堡 / 群塔',
        '符号颜色：定居点自定义颜色',
        '标签落点：成员地块几何中心',
        '归属：每格至多一个定居点，可与行省共存',
    ]):
        draw.text((legend_x, 386 + idx * 24), line, font=load_font(11), fill='#6b6253')

    image.save(OUT)
    print('预览图已生成:', OUT, image.size)


if __name__ == '__main__':
    main()
