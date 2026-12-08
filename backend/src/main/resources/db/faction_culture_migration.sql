-- ============================================
-- 阵营文化配置迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < faction_culture_migration.sql
--
-- 规则：
--   1. 阵营的主流文化 / 次要文化存于 t_culture_reference（MAIN / PARTIAL），表示客观占比。
--   2. official_culture_id 为历史字段，官方文化已收拢为 t_culture_reference.attitude = 'OFFICIAL'，
--      由 faction_culture_attitude_migration.sql 负责迁移；本脚本保留字段仅为兼容旧数据。
--   3. 主流文化与态度为「官方文化」的文化，其「文化特有」价值观轴对相应阵营开放。
--   4. 本脚本幂等，列与索引不存在时才添加，可重复执行。
-- ============================================

USE fantasy_world;

SET @has_col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_faction'
      AND COLUMN_NAME = 'official_culture_id'
);
SET @add_col = IF(@has_col = 0,
    'ALTER TABLE t_faction ADD COLUMN official_culture_id BIGINT NULL DEFAULT NULL COMMENT ''官方文化ID（其文化特有价值观轴对该阵营开放）'' AFTER council_system_id',
    'SELECT 1');
PREPARE stmt FROM @add_col;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_idx = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_faction'
      AND INDEX_NAME = 'idx_faction_official_culture'
);
SET @add_idx = IF(@has_idx = 0,
    'ALTER TABLE t_faction ADD INDEX idx_faction_official_culture (official_culture_id)',
    'SELECT 1');
PREPARE stmt FROM @add_idx;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
