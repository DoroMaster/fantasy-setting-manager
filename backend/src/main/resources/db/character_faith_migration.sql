-- ============================================
-- 角色信仰迁移脚本（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < character_faith_migration.sql
--
-- 规则：
--   1. 角色信仰「至多一个」，不是必填，t_character 增加可空 faith_id。
--   2. 信仰取自 t_faith（与阵营 official_faith_id 同一口径），不取派系。
--   3. 历史角色不回填默认信仰，保留空值，由用户在角色编辑页自行选择。
--   4. 建立 faith_id 查询索引，用于删除信仰时校验角色引用。
-- 脚本链: ... → character_module_migration.sql → character_culture_migration.sql
--          → character_faith_migration.sql（本脚本）
-- ============================================

USE fantasy_world;

SET @db = 'fantasy_world';

-- 1. 增加可空 faith_id 列
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character' AND COLUMN_NAME = 'faith_id');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character ADD COLUMN faith_id BIGINT NULL COMMENT ''角色信仰ID（至多一个，来自 t_faith，可为空）'' AFTER culture_id',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 查询索引
SET @c = (SELECT COUNT(*) FROM information_schema.STATISTICS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character' AND INDEX_NAME = 'idx_character_faith');
SET @sql = IF(@c = 0, 'CREATE INDEX idx_character_faith ON t_character (faith_id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 核对：列定义与信仰引用分布（允许为空）
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character' AND COLUMN_NAME = 'faith_id';

SELECT f.name AS faith, COUNT(*) AS characters
FROM t_character ch
JOIN t_faith f ON f.id = ch.faith_id
GROUP BY f.name
ORDER BY f.name;
