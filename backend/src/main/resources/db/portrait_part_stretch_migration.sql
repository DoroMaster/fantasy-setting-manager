-- ============================================
-- 角色形象部件：支持上下左右单向拉伸（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < portrait_part_stretch_migration.sql
--
-- 规则：
--   1. t_portrait_part 增加 scale_x / scale_y 两个拉伸倍率，默认 1（保持原有等比效果）。
--   2. 实际绘制宽 = 图片宽 × part_scale × scale_x，高 = 图片高 × part_scale × scale_y。
--   3. 本脚本可重复执行，不删除任何既有数据。
-- ============================================

USE fantasy_world;

SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'fantasy_world'
    AND TABLE_NAME = 't_portrait_part'
    AND COLUMN_NAME = 'scale_x'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE t_portrait_part ADD COLUMN scale_x DECIMAL(6,3) NOT NULL DEFAULT 1.000 COMMENT ''横向拉伸倍率（相对 part_scale）'' AFTER part_scale',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'fantasy_world'
    AND TABLE_NAME = 't_portrait_part'
    AND COLUMN_NAME = 'scale_y'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE t_portrait_part ADD COLUMN scale_y DECIMAL(6,3) NOT NULL DEFAULT 1.000 COMMENT ''纵向拉伸倍率（相对 part_scale）'' AFTER scale_x',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
