-- ============================================
-- 定居点地图：按世界地图占格与地形地貌预设
-- 幂等脚本，可重复执行
--   1. t_settlement_map 增加布局来源与世界原点（用于把世界坐标映射回本地坐标）
--      layout_source: WORLD=按世界地图占格预设 / GRID=按规模默认网格
--      origin_col / origin_row: 本地 (0,0) 对应的世界地图坐标
--   2. t_settlement_map_cell 增加 terrain / landform，继承世界地块的地形与地貌
-- 追加顺序：... → settlement_map_migration.sql → settlement_map_terrain_migration.sql
-- ============================================

USE fantasy_world;

-- 1. t_settlement_map.layout_source
SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map'
      AND COLUMN_NAME = 'layout_source'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map ADD COLUMN layout_source VARCHAR(16) NOT NULL DEFAULT ''GRID'' COMMENT ''布局来源：WORLD 世界地图占格预设 / GRID 默认网格'' AFTER seed',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. t_settlement_map.origin_col
SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map'
      AND COLUMN_NAME = 'origin_col'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map ADD COLUMN origin_col INT NOT NULL DEFAULT 0 COMMENT ''世界原点列（本地0列对应世界列）'' AFTER layout_source',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. t_settlement_map.origin_row
SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map'
      AND COLUMN_NAME = 'origin_row'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map ADD COLUMN origin_row INT NOT NULL DEFAULT 0 COMMENT ''世界原点行（本地0行对应世界行，保持奇偶）'' AFTER origin_col',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4. t_settlement_map_cell.terrain
SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map_cell'
      AND COLUMN_NAME = 'terrain'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map_cell ADD COLUMN terrain VARCHAR(32) DEFAULT NULL COMMENT ''继承世界地块的地形代码'' AFTER row_no',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 5. t_settlement_map_cell.landform
SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map_cell'
      AND COLUMN_NAME = 'landform'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map_cell ADD COLUMN landform VARCHAR(32) DEFAULT NULL COMMENT ''继承世界地块的地貌代码'' AFTER terrain',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'settlement_map_terrain' AS kind,
       (SELECT COUNT(*) FROM t_settlement_map WHERE layout_source = 'WORLD') AS world_preset_maps,
       (SELECT COUNT(*) FROM t_settlement_map_cell WHERE terrain IS NOT NULL) AS terrain_cells;
