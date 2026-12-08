-- ============================================
-- 定居点地图：继承世界地块的河流线（river_edges）
-- 幂等脚本，可重复执行
--   世界地图的河流由 t_hex_tile.river_edges（6 位边掩码）绘制，
--   此前定居点地图只继承地形/地貌，缺少河流线。此脚本给格子表
--   增加 river_edges 列，由后端在 ensure/resync 重建时从世界地块继承。
-- 追加顺序：... → settlement_map_hex_ring_migration.sql → settlement_map_river_migration.sql
-- ============================================

USE fantasy_world;

SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map_cell'
      AND COLUMN_NAME = 'river_edges'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map_cell ADD COLUMN river_edges INT NOT NULL DEFAULT 0 COMMENT ''继承世界地块的河流边掩码（bit 0..5：右上/右/右下/左下/左/左上）'' AFTER landform',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'settlement_map_river' AS kind,
       (SELECT COUNT(*) FROM t_settlement_map_cell WHERE river_edges > 0) AS cells_with_river;
