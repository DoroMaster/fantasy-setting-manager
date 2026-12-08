-- ============================================
-- 价值观轴「阵营特有 -> 文化特有」迁移脚本
-- 执行方式: mysql -uroot -proot < value_axis_culture_migration.sql
--
-- 规则：
--   1. t_value_axis.faction_id 更名为 culture_id，category 的 FACTION 改为 CULTURE。
--   2. 文化特有轴归某个文化所有；当阵营把该文化作为主流文化（引用级别 MAIN）时，
--      该轴才对阵营开放（通用轴始终开放）。
--   3. 旧 FACTION 轴无法自动推断归属文化，迁移时清空 culture_id，需人工在管理页指定。
--   4. 本脚本幂等：重复执行不会重复改列、改类别或重复写入示例轴。
-- ============================================

USE fantasy_world;

-- 1. 列更名（MySQL 8.0 无 CHANGE COLUMN IF EXISTS，用 INFORMATION_SCHEMA 判定）
SET @culture_col = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_value_axis' AND COLUMN_NAME = 'culture_id'
);
SET @faction_col = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_value_axis' AND COLUMN_NAME = 'faction_id'
);
SET @ddl = IF(@culture_col = 0 AND @faction_col > 0,
    'ALTER TABLE t_value_axis CHANGE COLUMN faction_id culture_id BIGINT NULL COMMENT ''所属文化ID（仅文化特有轴使用）''',
    IF(@culture_col = 0,
        'ALTER TABLE t_value_axis ADD COLUMN culture_id BIGINT NULL COMMENT ''所属文化ID（仅文化特有轴使用）''',
        'SELECT 1'));
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 增加归属文化索引
SET @idx_exists = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_value_axis' AND INDEX_NAME = 'idx_value_axis_culture'
);
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE t_value_axis ADD KEY idx_value_axis_culture (culture_id)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 类别迁移：旧阵营特有轴的归属无法自动推断，先清空归属再改类别，留待人工指定
UPDATE t_value_axis SET culture_id = NULL WHERE category = 'FACTION';
UPDATE t_value_axis SET category = 'CULTURE' WHERE category = 'FACTION';

-- 4. 示例文化特有轴：归属「城邦契约文化」，该文化被阵营设为主流文化时开放给该阵营
INSERT INTO t_value_axis (code, name, description, category, culture_id, left_name, right_name, sort_order)
SELECT 'CULTURE_OATH_EXPEDIENT', '誓约与权变',
       '在成文誓约的严格遵守与具体情境下的灵活变通之间取舍。',
       'CULTURE', c.id, '守约', '权变', 14
FROM t_culture c
WHERE c.name = '城邦契约文化'
  AND NOT EXISTS (SELECT 1 FROM t_value_axis WHERE code = 'CULTURE_OATH_EXPEDIENT');

-- 5. 示例轴的五档尺度（每档五项增减合计为 0）
INSERT INTO t_value_option (axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT a.id, s.code, s.name, s.description, s.destruction, s.fusion, s.`order`, s.reason, s.nature, s.sort_order
FROM t_value_axis a
JOIN (
    SELECT 'EXTREME_A' AS code, '一诺千金' AS name, '诺言重于一切，即便处境改变也绝不改口。' AS description,
           -1 AS destruction, -2 AS fusion, 4 AS `order`, 2 AS reason, -3 AS nature, 1 AS sort_order
    UNION ALL SELECT 'MODERATE_A', '言出法随', '既出之言即为规则，仅在不伤根本时略作通融。',
           -1, 0, 2, 1, -2, 2
    UNION ALL SELECT 'NEUTRAL', '因地制宜', '守约与变通各得其宜，不做极端偏向。',
           0, 0, 0, 0, 0, 3
    UNION ALL SELECT 'MODERATE_B', '随机应变', '以现实效果为先，允许在誓约上留有余地。',
           1, 0, -2, -1, 2, 4
    UNION ALL SELECT 'EXTREME_B', '朝令夕改', '完全依当下需要调整承诺，不把誓约视为约束。',
           1, 2, -4, -2, 3, 5
) s ON 1 = 1
WHERE a.code = 'CULTURE_OATH_EXPEDIENT'
  AND NOT EXISTS (SELECT 1 FROM t_value_option o WHERE o.axis_id = a.id);
