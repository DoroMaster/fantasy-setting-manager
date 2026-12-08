-- ============================================
-- 阵营文化占比迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < faction_culture_ratio_migration.sql
--
-- 规则：
--   1. 文化引用表新增 ratio（0~100），同一阵营所有文化的占比必须合计为 100%。
--   2. 原「规模」下拉（reference_level）不再由用户设置，改为服务端按占比派生：
--      某文化与其所有亚文化的占比合计 > 50% 时视为主流文化；
--      若某个亚文化单独 > 50%，则以该亚文化（而非其主文化）作为主流文化。
--   3. reference_level 保留为派生结果缓存，供历史查询与兼容使用；
--      阵营态度 attitude 不变，官方文化仍最多一个。
--   4. 历史数据回填：占比合计不等于 100% 的阵营，原主流行填 100、其余填 0；
--      没有主流行的阵营取首行填 100。已满足 100% 的数据不改动。
--   5. 本脚本幂等，可重复执行。
-- ============================================

USE fantasy_world;

-- 1. 增加占比列（已存在则跳过）
SET @has_col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_culture_reference'
      AND COLUMN_NAME = 'ratio'
);
SET @add_col = IF(@has_col = 0,
    'ALTER TABLE t_culture_reference ADD COLUMN ratio INT NOT NULL DEFAULT 0 COMMENT ''文化占比（0~100），同一阵营合计必须为100'' AFTER reference_level',
    'SELECT 1');
PREPARE stmt FROM @add_col;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 越界兜底
UPDATE t_culture_reference SET ratio = 0 WHERE ratio < 0 OR ratio > 100;

-- 3. 仅对占比合计不为 100% 的阵营做回填
DROP TEMPORARY TABLE IF EXISTS tmp_culture_ratio_fill;
CREATE TEMPORARY TABLE tmp_culture_ratio_fill AS
SELECT faction_id FROM t_culture_reference GROUP BY faction_id HAVING SUM(ratio) <> 100;

UPDATE t_culture_reference cr
JOIN tmp_culture_ratio_fill t ON t.faction_id = cr.faction_id
SET cr.ratio = 0;

UPDATE t_culture_reference cr
JOIN (
    SELECT faction_id, MIN(id) AS main_id
    FROM t_culture_reference
    WHERE reference_level = 'MAIN'
    GROUP BY faction_id
) m ON m.main_id = cr.id
JOIN tmp_culture_ratio_fill t ON t.faction_id = cr.faction_id
SET cr.ratio = 100;

DROP TEMPORARY TABLE IF EXISTS tmp_culture_no_main;
CREATE TEMPORARY TABLE tmp_culture_no_main AS
SELECT t.faction_id
FROM tmp_culture_ratio_fill t
WHERE NOT EXISTS (
    SELECT 1 FROM t_culture_reference cr
    WHERE cr.faction_id = t.faction_id AND cr.reference_level = 'MAIN'
);

UPDATE t_culture_reference cr
JOIN (
    SELECT faction_id, MIN(id) AS first_id
    FROM t_culture_reference
    GROUP BY faction_id
) f ON f.first_id = cr.id
JOIN tmp_culture_no_main t ON t.faction_id = cr.faction_id
SET cr.ratio = 100;

DROP TEMPORARY TABLE IF EXISTS tmp_culture_ratio_fill;
DROP TEMPORARY TABLE IF EXISTS tmp_culture_no_main;

-- 4. 明确 reference_level 现为派生缓存，不再由用户直接设置
ALTER TABLE t_culture_reference
    MODIFY COLUMN reference_level VARCHAR(20) NOT NULL DEFAULT 'PARTIAL'
    COMMENT '派生规模：MAIN主流（占比+层级推导）/PARTIAL其他，不再由用户设置';
