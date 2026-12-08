-- ============================================
-- 定居点地图：每个世界地块展开为 6×6 方格（36 个子格）
-- 幂等脚本，可重复执行
--   1. t_settlement_map 增加 subdivision（每世界格展开的子格边长，1=旧版单格，6=新版 6×6）
--   2. t_settlement_map_cell 的 col_no/row_no 含义变为「本地方格坐标」，无需改表结构
--      世界地块 (wc,wr) -> 本地格 ( (wc-origin_col)*subdivision+subCol, (wr-origin_row)*subdivision+subRow )
-- 已有地图由后端在 ensure 时按 subdivision 自动升级到 6×6；此脚本不直接改数据。
-- 追加顺序：... → settlement_map_terrain_migration.sql → settlement_map_subdivision_migration.sql
-- ============================================

USE fantasy_world;

SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map'
      AND COLUMN_NAME = 'subdivision'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map ADD COLUMN subdivision INT NOT NULL DEFAULT 1 COMMENT ''每个世界地块展开的方格边长：1=旧版单格，6=6×6子格'' AFTER origin_row',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'settlement_map_subdivision' AS kind,
       (SELECT COUNT(*) FROM t_settlement_map WHERE subdivision = 6) AS upgraded_maps,
       (SELECT COUNT(*) FROM t_settlement_map WHERE subdivision <> 6) AS legacy_maps;
