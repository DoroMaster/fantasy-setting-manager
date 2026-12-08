-- ============================================
-- 单位位阶迁移脚本（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < unit_rank_migration.sql
--
-- 规则：
--   1. 单位位阶分五档：CORE 核心 / ELITE 精英 / CHAMPION 冠军 /
--      LEGENDARY 传奇 / MYTHIC 神话。
--   2. t_unit（全局单位模板）与 t_faction_unit（阵营单位库）各加一列 unit_rank，
--      默认 CORE；历史单位与非法的空值统一回填为核心。
--   3. 列名使用 unit_rank 而非 rank，避开 MySQL 8 的 RANK 窗口函数保留字。
--   4. Java 实体属性为 unitRank（@TableField("unit_rank")），通过 @JsonProperty("rank")
--      保持接口字段为 rank；这样 MyBatis-Plus 生成的列别名是 unitRank，不与 RANK 保留字冲突。
-- 脚本链: init.sql → unit_library_migration.sql → ... → equipment_enhancement_migration.sql
--         → unit_rank_migration.sql（本脚本，须在两张单位表建好后执行）
-- ============================================

USE fantasy_world;

SET @db = 'fantasy_world';

-- 1. t_unit.unit_rank
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_unit' AND COLUMN_NAME = 'unit_rank');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_unit ADD COLUMN unit_rank VARCHAR(20) NOT NULL DEFAULT ''CORE'' COMMENT ''单位位阶：CORE核心/ELITE精英/CHAMPION冠军/LEGENDARY传奇/MYTHIC神话'' AFTER type',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. t_faction_unit.unit_rank
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_faction_unit' AND COLUMN_NAME = 'unit_rank');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_faction_unit ADD COLUMN unit_rank VARCHAR(20) NOT NULL DEFAULT ''CORE'' COMMENT ''单位位阶：CORE核心/ELITE精英/CHAMPION冠军/LEGENDARY传奇/MYTHIC神话'' AFTER type',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. 历史空值 / 非法值归一为核心，保证前端始终拿到合法位阶
UPDATE t_unit
SET unit_rank = 'CORE'
WHERE unit_rank IS NULL OR unit_rank = '' OR unit_rank NOT IN ('CORE', 'ELITE', 'CHAMPION', 'LEGENDARY', 'MYTHIC');

UPDATE t_faction_unit
SET unit_rank = 'CORE'
WHERE unit_rank IS NULL OR unit_rank = '' OR unit_rank NOT IN ('CORE', 'ELITE', 'CHAMPION', 'LEGENDARY', 'MYTHIC');

-- 4. 查询索引（重复执行不报错）
SET @c = (SELECT COUNT(*) FROM information_schema.STATISTICS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_unit' AND INDEX_NAME = 'idx_unit_rank');
SET @sql = IF(@c = 0, 'CREATE INDEX idx_unit_rank ON t_unit (unit_rank)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.STATISTICS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_faction_unit' AND INDEX_NAME = 'idx_faction_unit_rank');
SET @sql = IF(@c = 0, 'CREATE INDEX idx_faction_unit_rank ON t_faction_unit (unit_rank)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 核对
SELECT 't_unit' AS kind, unit_rank AS rank_code, COUNT(*) AS total
FROM t_unit GROUP BY unit_rank
UNION ALL
SELECT 't_faction_unit', unit_rank, COUNT(*)
FROM t_faction_unit GROUP BY unit_rank;
