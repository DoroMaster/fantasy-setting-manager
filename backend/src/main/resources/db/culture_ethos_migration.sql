-- ============================================
-- 文化精神特质迁移：每种文化至多选择一项
-- 执行方式: mysql -uroot -proot < culture_ethos_migration.sql
--
-- 前置：先执行 culture_migration.sql（与 custom_library_migration.sql 同级）。
--
-- 规则：
--   1. 为 t_culture 增加 ethos 列，存 CultureEthos 编码；NULL 表示未选择。
--   2. 本脚本幂等，可重复执行，不覆盖用户已有数据。
-- ============================================

USE fantasy_world;

SET @has_ethos = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_culture'
      AND COLUMN_NAME = 'ethos'
);

SET @sql = IF(@has_ethos = 0,
    'ALTER TABLE t_culture ADD COLUMN ethos VARCHAR(32) NULL COMMENT ''精神特质编码（CultureEthos，NULL 表示未选择）'' AFTER carrier',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 供核对：SHOW COLUMNS FROM t_culture LIKE 'ethos';
