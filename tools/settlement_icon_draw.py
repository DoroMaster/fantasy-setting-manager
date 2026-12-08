# -*- coding: utf-8 -*-
"""定居点分级图标的 PIL 绘制工具（与前端 drawSettlementIcon 图形一致）。

四个规模：村庄小屋 / 乡镇烟囱屋舍 / 城市城堡 / 城市群群塔。
以 (cx, cy) 为中心、r 为半尺寸，主体填充为定居点颜色，浅色描边。
"""

OUTLINE = '#fffaf0'
DARK = (26, 20, 14, 200)


def _box(draw, x, y, w, h, fill, outline=None, width=1):
    if w <= 0 or h <= 0:
        return
    draw.rectangle((x, y, x + w, y + h), fill=fill, outline=outline, width=width)


def _poly(draw, pts, fill, outline=None, width=1):
    draw.polygon(pts, fill=fill, outline=outline, width=width)


def draw_settlement_icon(draw, cx, cy, r, level, color):
    """在 PIL ImageDraw 上绘制图标。level 为 VILLAGE/TOWN/CITY/CITY_CLUSTER。"""
    lw = max(1, round(r * 0.2))
    X = lambda v: cx + v * r
    Y = lambda v: cy + v * r

    if level == 'VILLAGE':
        _poly(draw, [(X(-1), Y(0)), (X(0), Y(-0.95)), (X(1), Y(0))],
              fill=color, outline=OUTLINE, width=lw)
        _box(draw, X(-0.72), Y(0), 1.44 * r, 0.88 * r, color, OUTLINE, lw)
        _box(draw, X(-0.14), Y(0.32), 0.28 * r, 0.56 * r, DARK)
    elif level == 'TOWN':
        _poly(draw, [(X(-1), Y(0.04)), (X(0), Y(-0.78)), (X(1), Y(0.04))],
              fill=color, outline=OUTLINE, width=lw)
        _box(draw, X(-0.76), Y(0.04), 1.52 * r, 0.84 * r, color, OUTLINE, lw)
        _box(draw, X(0.34), Y(-1.02), 0.3 * r, 0.66 * r, color, OUTLINE, lw)
        _box(draw, X(-0.54), Y(0.28), 0.2 * r, 0.2 * r, DARK)
        _box(draw, X(0.16), Y(0.28), 0.2 * r, 0.2 * r, DARK)
    elif level == 'CITY':
        _box(draw, X(-0.9), Y(-0.06), 1.8 * r, 0.94 * r, color, OUTLINE, lw)
        for k in (-0.9, -0.45, 0, 0.45):
            _box(draw, X(k), Y(-0.52), 0.34 * r, 0.46 * r, color, OUTLINE, lw)
        _box(draw, X(-0.14), Y(0.2), 0.28 * r, 0.68 * r, DARK)
        draw.pieslice((X(-0.14), Y(0.06), X(0.14), Y(0.34)), 180, 360, fill=DARK)
    else:
        towers = [
            (-1, -0.36, 0.64, 0.86),
            (-0.32, -1, 0.64, 1.5),
            (0.36, -0.62, 0.64, 1.12),
        ]
        for tx, ty, tw, th in towers:
            _box(draw, X(tx), Y(ty), tw * r, th * r, color, OUTLINE, lw)
            _box(draw, X(tx), Y(ty - 0.15), tw * 0.4 * r, 0.15 * r, color, OUTLINE, lw)
            _box(draw, X(tx + tw * 0.6), Y(ty - 0.15), tw * 0.4 * r, 0.15 * r, color, OUTLINE, lw)
        _box(draw, X(-1.04), Y(0.5), 2.08 * r, 0.36 * r, color, OUTLINE, lw)
