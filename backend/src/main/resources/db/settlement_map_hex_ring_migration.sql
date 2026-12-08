-- ============================================
-- 定居点地图：世界地图每个 hex 展开为半径 6 的同心六边形（六环，127 个子格）
-- 幂等脚本，可重复执行
--   1. t_settlement_map 增加 cell_mode（SQUARE=旧 6×6 方格，HEX_RING=六环六边形）
--   2. t_settlement_map_cell 增加 world_col/world_row（所属世界地块 odd-r 坐标）
--      与 sub_q/sub_r（该子格相对世界地块中心的 axial 偏移，范围 -6..6）
-- 已有地图由后端在 ensure 时按 cell_mode 自动升级；此脚本不直接改数据。
-- 追加顺序：... → settlement_map_subdivision_migration.sql → settlement_map_hex_ring_migration.sql
-- ============================================

USE fantasy_world;

SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map'
      AND COLUMN_NAME = 'cell_mode'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map ADD COLUMN cell_mode VARCHAR(16) NOT NULL DEFAULT ''SQUARE'' COMMENT ''子格形态：SQUARE=6×6方格，HEX_RING=六环六边形127格'' AFTER subdivision',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map_cell'
      AND COLUMN_NAME = 'world_col'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map_cell ADD COLUMN world_col INT NULL COMMENT ''所属世界地块列（odd-r）'' AFTER row_no',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map_cell'
      AND COLUMN_NAME = 'world_row'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map_cell ADD COLUMN world_row INT NULL COMMENT ''所属世界地块行（odd-r）'' AFTER world_col',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map_cell'
      AND COLUMN_NAME = 'sub_q'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map_cell ADD COLUMN sub_q INT NULL COMMENT ''相对世界地块中心的 axial q 偏移（-6..6）'' AFTER world_row',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map_cell'
      AND COLUMN_NAME = 'sub_r'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map_cell ADD COLUMN sub_r INT NULL COMMENT ''相对世界地块中心的 axial r 偏移（-6..6）'' AFTER sub_q',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'settlement_map_hex_ring' AS kind,
       (SELECT COUNT(*) FROM t_settlement_map WHERE cell_mode = 'HEX_RING') AS ring_maps,
       (SELECT COUNT(*) FROM t_settlement_map WHERE cell_mode <> 'HEX_RING') AS legacy_maps;
