-- 世界地图：地标 + 地下世界迁移脚本（可重复执行）
-- 依赖：hex_world_migration.sql / hex_catalog_migration.sql / hex_catalog_display_migration.sql
--   t_hex_catalog 增加 layer / portal
--   t_hex_tile   增加 landmark（每格至多一个地标）
--   t_hex_world  增加 surface_world_id / layer（地表世界的 id 为空，地下世界指向其地表世界）
-- 目录项首次启动由 hex-catalog.json 灌库，之后以数据库为唯一数据源；本脚本的 INSERT IGNORE 只补缺失项，不覆盖用户编辑。

USE fantasy_world;

SET @db := DATABASE();

-- ---------- t_hex_catalog.layer ----------
SET @sql := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE t_hex_catalog ADD COLUMN layer VARCHAR(16) NOT NULL DEFAULT ''SURFACE'' COMMENT ''SURFACE / UNDERGROUND / BOTH''',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_hex_catalog' AND COLUMN_NAME = 'layer');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- t_hex_catalog.portal ----------
SET @sql := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE t_hex_catalog ADD COLUMN portal TINYINT NOT NULL DEFAULT 0 COMMENT ''地标是否为地表/地下通道''',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_hex_catalog' AND COLUMN_NAME = 'portal');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- t_hex_tile.landmark ----------
SET @sql := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE t_hex_tile ADD COLUMN landmark VARCHAR(64) DEFAULT NULL COMMENT ''地标代码，每格至多一个''',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_hex_tile' AND COLUMN_NAME = 'landmark');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- t_hex_world.surface_world_id ----------
SET @sql := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE t_hex_world ADD COLUMN surface_world_id BIGINT DEFAULT NULL COMMENT ''地下世界所属地表世界，地表世界为 NULL''',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_hex_world' AND COLUMN_NAME = 'surface_world_id');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- t_hex_world.layer ----------
SET @sql := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE t_hex_world ADD COLUMN layer VARCHAR(16) NOT NULL DEFAULT ''SURFACE'' COMMENT ''SURFACE / UNDERGROUND''',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_hex_world' AND COLUMN_NAME = 'layer');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 一个地表世界至多一个地下世界（NULL 可重复）
SET @sql := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE t_hex_world ADD UNIQUE KEY uk_hex_world_surface (surface_world_id)',
  'SELECT 1')
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_hex_world' AND INDEX_NAME = 'uk_hex_world_surface');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE t_hex_world SET layer = 'SURFACE' WHERE layer IS NULL OR layer = '';

-- ---------- 地下专用地形（槽位 13-21，沿用已分配槽位不复用原则） ----------
INSERT IGNORE INTO t_hex_catalog (kind, code, label, color, allowed_terrains, description, slot, symbol, show_on_map, sort_order, layer, portal) VALUES
('TERRAIN', 'CAVERN',              '洞窟',     '#575467', NULL, '地下岩层中的开阔空腔',        13, NULL, 1, 100, 'UNDERGROUND', 0),
('TERRAIN', 'TUNNEL',              '地道',     '#6f6252', NULL, '狭窄的地下通道',              14, NULL, 1, 101, 'UNDERGROUND', 0),
('TERRAIN', 'CHASM',               '深渊裂谷', '#2b2836', NULL, '深不见底的断裂峡谷',          15, NULL, 1, 102, 'UNDERGROUND', 0),
('TERRAIN', 'MAGMA',               '岩浆',     '#b34a2f', NULL, '流动的炽热岩浆',              16, NULL, 1, 103, 'UNDERGROUND', 0),
('TERRAIN', 'SUBTERRANEAN_LAKE',   '地下湖',   '#3b7186', NULL, '地下暗河汇成的湖泊',          17, NULL, 1, 104, 'UNDERGROUND', 0),
('TERRAIN', 'FUNGAL_GROVE',        '菌菇林',   '#6a7f52', NULL, '依靠地热与孢子生长的菌林',    18, NULL, 1, 105, 'UNDERGROUND', 0),
('TERRAIN', 'CRYSTAL_CAVE',        '水晶洞',   '#7a6ba0', NULL, '洞壁布满发光晶体的洞窟',      19, NULL, 1, 106, 'UNDERGROUND', 0),
('TERRAIN', 'MINE',                '矿坑',     '#8b7b5f', NULL, '人工或古代开采留下的坑道',    20, NULL, 1, 107, 'UNDERGROUND', 0),
('TERRAIN', 'FROZEN_CAVE',         '冰洞',     '#a9bfc9', NULL, '终年冰封的地下洞窟',          21, NULL, 1, 108, 'UNDERGROUND', 0);

-- ---------- 地下专用地貌（槽位 16-22） ----------
INSERT IGNORE INTO t_hex_catalog (kind, code, label, color, allowed_terrains, description, slot, symbol, show_on_map, sort_order, layer, portal) VALUES
('LANDFORM', 'STALACTITE',        '钟乳石',   NULL, '["CAVERN","TUNNEL","FROZEN_CAVE"]', '自洞顶垂下的石柱',        16, '乳', 1, 200, 'UNDERGROUND', 0),
('LANDFORM', 'STALAGMITE',        '石笋',     NULL, '["CAVERN","CRYSTAL_CAVE"]',        '自地面生长的尖锥石',      17, '笋', 1, 201, 'UNDERGROUND', 0),
('LANDFORM', 'LAVA_POOL',         '熔岩池',   NULL, '["MAGMA"]',                        '地表下涌出的熔岩潭',      18, '熔', 1, 202, 'UNDERGROUND', 0),
('LANDFORM', 'MYCELIUM',          '菌丝毯',   NULL, '["FUNGAL_GROVE","CAVERN"]',        '蔓延的发光菌丝',          19, '菌', 1, 203, 'UNDERGROUND', 0),
('LANDFORM', 'UNDERGROUND_RIVER', '暗河',     NULL, '["SUBTERRANEAN_LAKE","TUNNEL"]',   '在地下流动的河流',        20, '河', 1, 204, 'UNDERGROUND', 0),
('LANDFORM', 'CRYSTAL_CLUSTER',   '晶簇',     NULL, '["CRYSTAL_CAVE","CHASM"]',         '成簇生长的结晶体',        21, '晶', 1, 205, 'UNDERGROUND', 0),
('LANDFORM', 'COLLAPSE',          '塌方',     NULL, '["TUNNEL","MINE","CAVERN"]',       '崩落的碎石堆',            22, '塌', 1, 206, 'UNDERGROUND', 0);

-- ---------- 地下专用资源（槽位 14-16） ----------
INSERT IGNORE INTO t_hex_catalog (kind, code, label, color, allowed_terrains, description, slot, symbol, show_on_map, sort_order, layer, portal) VALUES
('RESOURCE', 'GLOW_MOSS',      '荧光苔',   '#9bd45f', '["CAVERN","FUNGAL_GROVE","TUNNEL"]', '可发光的地下苔藓', 14, NULL, 1, 300, 'UNDERGROUND', 0),
('RESOURCE', 'DWARF_IRON',     '矮人铁',   '#8b98a5', '["MINE","CAVERN","CHASM"]',         '地下精炼的优质铁', 15, NULL, 1, 301, 'UNDERGROUND', 0),
('RESOURCE', 'ABYSS_CRYSTAL',  '深渊晶石', '#b58ad8', '["CRYSTAL_CAVE","CHASM"]',         '深渊中凝结的稀有晶体', 16, NULL, 1, 302, 'UNDERGROUND', 0);

-- ---------- 地标（每格至多一个；portal=1 为地表/地下通道） ----------
INSERT IGNORE INTO t_hex_catalog (kind, code, label, color, allowed_terrains, description, slot, symbol, show_on_map, sort_order, layer, portal) VALUES
('LANDMARK', 'RUINED_CASTLE',   '废弃古堡',   '#8a6a4f', '["PLAIN","HILL","MOUNTAIN","DESERT","VOLCANO"]', '残破的古代要塞',           0, '堡', 1, 400, 'SURFACE',     0),
('LANDMARK', 'DRAGON_LAIR',     '巨龙巢穴',   '#b34a2f', '["MOUNTAIN","VOLCANO"]',                        '巨龙盘踞的洞府',           1, '龙', 1, 401, 'SURFACE',     0),
('LANDMARK', 'WORLD_TREE',      '世界之树',   '#3f8a5c', '["PLAIN","HILL","SWAMP"]',                     '连接世界的远古巨树',       2, '树', 1, 402, 'SURFACE',     0),
('LANDMARK', 'UNDERWORLD_GATE', '地下世界入口', '#6d4fa3', '["PLAIN","HILL","MOUNTAIN","VOLCANO","DESERT","SWAMP"]', '通往对应地下世界的通道', 3, '入', 1, 403, 'SURFACE',     1),
('LANDMARK', 'SURFACE_GATE',    '地表出口',   '#c9a24a', '["CAVERN","TUNNEL","CRYSTAL_CAVE","MINE"]',   '返回地表世界的通道',       4, '出', 1, 404, 'UNDERGROUND', 1),
('LANDMARK', 'ANCIENT_ALTAR',   '远古祭坛',   '#c9b26a', '["PLAIN","HILL","MOUNTAIN","CAVERN","CRYSTAL_CAVE","FUNGAL_GROVE"]', '横跨两界的古代祭坛', 5, '祭', 1, 405, 'BOTH',        0);

-- ---------- 槽位水位：新增目录项后同步抬高，删除后仍不复用 ----------
INSERT INTO t_hex_catalog_slot (kind, next_slot)
  SELECT 'TERRAIN', COALESCE(MAX(slot) + 1, 0) FROM t_hex_catalog WHERE kind = 'TERRAIN'
  ON DUPLICATE KEY UPDATE next_slot = GREATEST(next_slot, VALUES(next_slot));
INSERT INTO t_hex_catalog_slot (kind, next_slot)
  SELECT 'LANDFORM', COALESCE(MAX(slot) + 1, 0) FROM t_hex_catalog WHERE kind = 'LANDFORM'
  ON DUPLICATE KEY UPDATE next_slot = GREATEST(next_slot, VALUES(next_slot));
INSERT INTO t_hex_catalog_slot (kind, next_slot)
  SELECT 'RESOURCE', COALESCE(MAX(slot) + 1, 0) FROM t_hex_catalog WHERE kind = 'RESOURCE'
  ON DUPLICATE KEY UPDATE next_slot = GREATEST(next_slot, VALUES(next_slot));
INSERT INTO t_hex_catalog_slot (kind, next_slot)
  SELECT 'LANDMARK', COALESCE(MAX(slot) + 1, 0) FROM t_hex_catalog WHERE kind = 'LANDMARK'
  ON DUPLICATE KEY UPDATE next_slot = GREATEST(next_slot, VALUES(next_slot));
