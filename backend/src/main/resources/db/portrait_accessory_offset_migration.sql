-- ============================================
-- 角色形象：通用配件角色级位置覆盖
-- 执行方式: mysql -uroot -proot < portrait_accessory_offset_migration.sql
--
-- 规则：
--   1. accessory_offsets 存储「配件ID -> {offsetX, offsetY}」JSON。
--   2. 数值为相对 t_portrait_universal_part 默认 offsetX / offsetY 的额外偏移，
--      这样管理员调整库中默认位置后，角色仍能保留自己的相对微调。
--   3. 幂等，可重复执行，不删除任何既有数据。
-- ============================================

USE fantasy_world;

SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'fantasy_world'
    AND TABLE_NAME = 't_character_portrait'
    AND COLUMN_NAME = 'accessory_offsets'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE t_character_portrait ADD COLUMN accessory_offsets VARCHAR(2000) NOT NULL DEFAULT ''{}'' COMMENT ''通用配件角色级位置覆盖JSON'' AFTER accessory_part_ids',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
