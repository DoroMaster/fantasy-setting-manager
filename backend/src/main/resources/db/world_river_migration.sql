-- 世界地图：地块河流边迁移脚本（可重复执行）
-- t_hex_tile 增加 river_edges：6 位边掩码，bit 0..5 依次为右上、右、右下、左下、左、左上。
-- 与前端 worldMapGeometry.neighborsOf 的边顺序一致；相邻地块共享边时两侧存储互为反向边。
-- 历史地块默认无河流（0），不影响既有地形/地貌/资源/地标数据。

USE fantasy_world;

SET @db := DATABASE();
SET @sql := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE t_hex_tile ADD COLUMN river_edges INT NOT NULL DEFAULT 0 COMMENT ''河流边掩码 0..63''',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_hex_tile' AND COLUMN_NAME = 'river_edges');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE t_hex_tile SET river_edges = 0 WHERE river_edges IS NULL OR river_edges < 0 OR river_edges > 63;
