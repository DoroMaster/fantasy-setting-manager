# -*- coding: utf-8 -*-
"""从预览数据生成后端目录 JSON 与盖亚世界地块种子 SQL。

预览数据由 generate_hex_world_preview.py 产出，因此预览图、交互原型与数据库种子完全一致。
"""

import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA_PATH = os.path.join(ROOT, 'frontend', 'docs', 'world-map', 'gaia-hex-data.js')
CATALOG_PATH = os.path.join(ROOT, 'backend', 'src', 'main', 'resources', 'hex-catalog.json')
SEED_PATH = os.path.join(ROOT, 'backend', 'src', 'main', 'resources', 'db', 'hex_world_seed.sql')
B64 = '0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ'
BATCH = 500


def load_data():
    with open(DATA_PATH, encoding='utf-8') as f:
        raw = f.read().strip()
    prefix = 'window.GAIA_HEX_DATA = '
    if not raw.startswith(prefix):
        raise RuntimeError('unexpected data file format')
    return json.loads(raw[len(prefix):].rstrip(';'))


def write_catalog(data):
    catalog = {
        'terrains': data['terrains'],
        'landforms': [
            {'code': l['code'], 'label': l['label'], 'allowedTerrains': l['allowed']}
            for l in data['landforms']
        ],
        'resources': [
            {'code': r['code'], 'label': r['label'], 'color': r['color'], 'allowedTerrains': r['allowed']}
            for r in data['resources']
        ],
    }
    with open(CATALOG_PATH, 'w', encoding='utf-8') as f:
        json.dump(catalog, f, ensure_ascii=False, indent=2)
        f.write('\n')


def sql_text(value):
    if value is None:
        return 'NULL'
    return "'" + value.replace('\\', '\\\\').replace("'", "''") + "'"


def write_seed(data):
    cols, rows = data['cols'], data['rows']
    terrains = data['terrains']
    landforms = data['landforms']
    resources = data['resources']
    total = cols * rows
    lines = [
        '-- 盖亚世界地块种子：由 tools/generate_hex_seed.py 生成，可重复执行（ON DUPLICATE KEY UPDATE）',
        'USE fantasy_world;',
        "SET @world_id = (SELECT id FROM t_hex_world WHERE name = '盖亚世界' LIMIT 1);",
        '',
    ]
    rows_buffer = []
    for i in range(total):
        col, row = i % cols, i // cols
        tcode = terrains[B64.index(data['terrain'][i])]['code']
        lf_char = data['landform'][i]
        lf = None if lf_char == '-' else landforms[B64.index(lf_char)]['code']
        mask = 0
        for k, shift in enumerate((12, 6, 0)):
            mask |= B64.index(data['resourceMask'][i * 3 + k]) << shift
        codes = [resources[k]['code'] for k in range(len(resources)) if mask & (1 << k)]
        res_json = json.dumps(codes, ensure_ascii=False, separators=(',', ':'))
        rows_buffer.append('(@world_id, %d, %d, %s, %s, %s, NULL)' % (
            col, row, sql_text(tcode), sql_text(lf), sql_text(res_json)))
        if len(rows_buffer) >= BATCH or i == total - 1:
            statement = ('INSERT INTO t_hex_tile (world_id, col_no, row_no, terrain, landform, resources, note) VALUES\n'
                         + ','.join(rows_buffer)
                         + '\nON DUPLICATE KEY UPDATE terrain=VALUES(terrain), landform=VALUES(landform), '
                           'resources=VALUES(resources), note=VALUES(note), updated_at=NOW();')
            lines.append(statement)
            lines.append('')
            rows_buffer = []
    with open(SEED_PATH, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines))
    return total


def main():
    data = load_data()
    write_catalog(data)
    total = write_seed(data)
    print('catalog:', CATALOG_PATH)
    print('seed:', SEED_PATH, 'tiles:', total)


if __name__ == '__main__':
    main()
