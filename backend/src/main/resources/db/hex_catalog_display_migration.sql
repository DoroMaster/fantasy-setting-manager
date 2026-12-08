-- 世界地图目录：稳定槽位与地图显示配置迁移脚本（可重复执行）
-- 依赖：hex_catalog_migration.sql
-- slot 一旦分配不再变更或复用，保证地块里保存的目录序号长期有效。

USE fantasy_world;

SET @db := DATABASE();

SET @sql := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE t_hex_catalog ADD COLUMN slot INT DEFAULT NULL COMMENT ''稳定槽位：地形/地貌为数组下标，资源为位掩码下标''',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_hex_catalog' AND COLUMN_NAME = 'slot');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE t_hex_catalog ADD COLUMN symbol VARCHAR(8) DEFAULT NULL COMMENT ''地图符号，1-4 个字符，优先于内置矢量图案''',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_hex_catalog' AND COLUMN_NAME = 'symbol');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE t_hex_catalog ADD COLUMN show_on_map TINYINT NOT NULL DEFAULT 1 COMMENT ''是否在地图上绘制地貌/资源标记''',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_hex_catalog' AND COLUMN_NAME = 'show_on_map');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 历史数据按原目录顺序分配槽位（只补 NULL，避免重跑脚本时压缩已删除留下的空洞）
SET @slot := (SELECT COALESCE(MAX(slot), -1) FROM t_hex_catalog WHERE kind = 'TERRAIN');
UPDATE t_hex_catalog SET slot = (@slot := @slot + 1) WHERE kind = 'TERRAIN' AND slot IS NULL ORDER BY sort_order, id;
SET @slot := (SELECT COALESCE(MAX(slot), -1) FROM t_hex_catalog WHERE kind = 'LANDFORM');
UPDATE t_hex_catalog SET slot = (@slot := @slot + 1) WHERE kind = 'LANDFORM' AND slot IS NULL ORDER BY sort_order, id;
SET @slot := (SELECT COALESCE(MAX(slot), -1) FROM t_hex_catalog WHERE kind = 'RESOURCE');
UPDATE t_hex_catalog SET slot = (@slot := @slot + 1) WHERE kind = 'RESOURCE' AND slot IS NULL ORDER BY sort_order, id;

UPDATE t_hex_catalog SET show_on_map = 1 WHERE show_on_map IS NULL;

-- 槽位水位：删除后不复用已分配的槽位
CREATE TABLE IF NOT EXISTS t_hex_catalog_slot (
  kind VARCHAR(16) NOT NULL COMMENT 'TERRAIN / LANDFORM / RESOURCE',
  next_slot INT NOT NULL COMMENT '下一次分配的槽位',
  PRIMARY KEY (kind)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='世界地图目录槽位水位';

INSERT INTO t_hex_catalog_slot (kind, next_slot)
  SELECT 'TERRAIN', COALESCE(MAX(slot) + 1, 0) FROM t_hex_catalog WHERE kind = 'TERRAIN'
  ON DUPLICATE KEY UPDATE next_slot = GREATEST(next_slot, VALUES(next_slot));
INSERT INTO t_hex_catalog_slot (kind, next_slot)
  SELECT 'LANDFORM', COALESCE(MAX(slot) + 1, 0) FROM t_hex_catalog WHERE kind = 'LANDFORM'
  ON DUPLICATE KEY UPDATE next_slot = GREATEST(next_slot, VALUES(next_slot));
INSERT INTO t_hex_catalog_slot (kind, next_slot)
  SELECT 'RESOURCE', COALESCE(MAX(slot) + 1, 0) FROM t_hex_catalog WHERE kind = 'RESOURCE'
  ON DUPLICATE KEY UPDATE next_slot = GREATEST(next_slot, VALUES(next_slot));
