-- ============================================
-- 阵营文化态度迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < faction_culture_attitude_migration.sql
--
-- 规则：
--   1. 文化在阵营中的「规模」存于 t_culture_reference.reference_level：
--      MAIN 主流 / PARTIAL 次要。后续 faction_culture_ratio_migration.sql 将其改为
--      按占比与父子层级派生，用户不再直接设置。
--   2. 新增 attitude「阵营态度」列：OFFICIAL 官方文化 / RECOGNIZED 认可 /
--      TOLERATED 容忍 / OPPOSED 反对，官方文化从 t_faction 独立字段收拢到此列。
--   3. 只有「主流文化」或态度为「官方文化」的文化，其文化特有价值观轴才对该阵营开放。
--   4. 历史数据回填：旧 official_culture_id 对应行标记为 OFFICIAL；若该行不存在则补建。
--   5. 本脚本幂等，可重复执行。
-- ============================================

USE fantasy_world;

-- 1. 增加阵营态度列（已存在则跳过）
SET @has_col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_culture_reference'
      AND COLUMN_NAME = 'attitude'
);
SET @add_col = IF(@has_col = 0,
    'ALTER TABLE t_culture_reference ADD COLUMN attitude VARCHAR(20) NOT NULL DEFAULT ''RECOGNIZED'' COMMENT ''阵营态度：OFFICIAL官方/RECOGNIZED认可/TOLERATED容忍/OPPOSED反对'' AFTER reference_level',
    'SELECT 1');
PREPARE stmt FROM @add_col;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 统一规模口径：旧的 LOOSE 一律归为次要
UPDATE t_culture_reference SET reference_level = 'PARTIAL' WHERE reference_level = 'LOOSE';

-- 3. 回填官方态度：旧 t_faction.official_culture_id 指向的引用行
UPDATE t_culture_reference cr
JOIN t_faction f ON f.id = cr.faction_id AND f.official_culture_id = cr.culture_id
SET cr.attitude = 'OFFICIAL'
WHERE cr.attitude <> 'OFFICIAL';

-- 4. 旧官方文化若未出现在引用表中，补建一条「次要 + 官方」记录，避免配置丢失
INSERT INTO t_culture_reference (culture_id, faction_id, reference_level, attitude, note)
SELECT f.official_culture_id, f.id, 'PARTIAL', 'OFFICIAL', '由原官方文化配置迁移'
FROM t_faction f
WHERE f.official_culture_id IS NOT NULL
  AND EXISTS (SELECT 1 FROM t_culture c WHERE c.id = f.official_culture_id)
  AND NOT EXISTS (
      SELECT 1 FROM t_culture_reference cr
      WHERE cr.faction_id = f.id AND cr.culture_id = f.official_culture_id
  );

-- 5. 非法态度兜底，保证后续枚举校验可通过
UPDATE t_culture_reference SET attitude = 'RECOGNIZED'
WHERE attitude NOT IN ('OFFICIAL', 'RECOGNIZED', 'TOLERATED', 'OPPOSED');

-- 6. 更新规模列注释（后续占比迁移会再次改为"派生缓存"）
ALTER TABLE t_culture_reference
    MODIFY COLUMN reference_level VARCHAR(20) NOT NULL DEFAULT 'PARTIAL'
    COMMENT '规模：MAIN主流/PARTIAL次要（文化在阵营中的客观占比）';
