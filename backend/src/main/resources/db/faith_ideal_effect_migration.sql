-- ============================================
-- 信仰理念的社会理念增减：五项 -5~5，单项理念五项合计恒为 0
-- 执行方式: mysql -uroot -proot < faith_ideal_effect_migration.sql
--
-- 前置：先执行 faith_ideal_library_migration.sql。
--
-- 规则：
--   1. 给 t_faith_ideal 增加 destruction/fusion/order/reason/nature 五列。
--   2. 按理念语义为已有理念写入初始值（每项 -5~5、五项合计 0），
--      仅在五列均为 NULL 时写入，不覆盖用户后续编辑。
--   3. 最后把五列改为 NOT NULL DEFAULT 0；重复执行不会覆盖已有数据。
-- ============================================

USE fantasy_world;

-- 1. 幂等加列（先允许 NULL，便于区分「尚未初始化」与用户设定的 0）
SET @col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faith_ideal' AND COLUMN_NAME = 'destruction'
);
SET @sql = IF(@col = 0,
    'ALTER TABLE t_faith_ideal ADD COLUMN destruction INT NULL COMMENT ''增减·毁灭（-5~5）'' AFTER effects',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faith_ideal' AND COLUMN_NAME = 'fusion'
);
SET @sql = IF(@col = 0,
    'ALTER TABLE t_faith_ideal ADD COLUMN fusion INT NULL COMMENT ''增减·融合（-5~5）'' AFTER destruction',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faith_ideal' AND COLUMN_NAME = 'order'
);
SET @sql = IF(@col = 0,
    'ALTER TABLE t_faith_ideal ADD COLUMN `order` INT NULL COMMENT ''增减·秩序（-5~5）'' AFTER fusion',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faith_ideal' AND COLUMN_NAME = 'reason'
);
SET @sql = IF(@col = 0,
    'ALTER TABLE t_faith_ideal ADD COLUMN reason INT NULL COMMENT ''增减·理性（-5~5）'' AFTER `order`',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faith_ideal' AND COLUMN_NAME = 'nature'
);
SET @sql = IF(@col = 0,
    'ALTER TABLE t_faith_ideal ADD COLUMN nature INT NULL COMMENT ''增减·自然（-5~5）'' AFTER reason',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 初始五项值（按理念语义设计，每组五项合计为 0）
UPDATE t_faith_ideal i
JOIN (
    -- 神学
    SELECT 'DIVINE_ESSENCE' AS code, -1 AS destruction, 0 AS fusion, 2 AS `order`, 2 AS reason, -3 AS nature
    UNION ALL SELECT 'CREATOR_DEITY', -1, 0, 3, 1, -3
    UNION ALL SELECT 'DIVINE_JUSTICE', 1, -2, 3, 1, -3
    UNION ALL SELECT 'COVENANT_FAITH', -1, -1, 3, 1, -2
    UNION ALL SELECT 'DIVINE_PRESENCE', -3, 2, 1, -1, 1
    -- 宇宙
    UNION ALL SELECT 'STAR_DESTINY', -1, -2, 1, 3, -1
    UNION ALL SELECT 'COSMIC_CYCLE', -1, 1, -1, -2, 3
    UNION ALL SELECT 'CELESTIAL_ORDER', -2, -1, 4, 1, -2
    UNION ALL SELECT 'WORLD_AXIS', -3, 1, 2, -2, 2
    -- 伦理
    UNION ALL SELECT 'GOOD_EVIL_DUAL', 2, -2, 1, 1, -2
    UNION ALL SELECT 'DUTY_OBEDIENCE', -1, -1, 4, -1, -1
    UNION ALL SELECT 'COMPASSION', -3, 3, -1, 0, 1
    UNION ALL SELECT 'HONOR_OATH', 1, -2, 2, 1, -2
    UNION ALL SELECT 'FREE_WILL', -1, -1, -2, 3, 1
    -- 社会
    UNION ALL SELECT 'DIVINE_RIGHT', 1, -2, 4, -1, -2
    UNION ALL SELECT 'SACRED_KINGSHIP', 1, -2, 3, -3, 1
    UNION ALL SELECT 'FAITH_EQUALITY', -1, 3, -2, 1, -1
    UNION ALL SELECT 'CLERICAL_RULE', -1, -2, 3, 2, -2
    UNION ALL SELECT 'COMMUNAL_RITE', -3, 4, 1, -3, 1
    -- 生死
    UNION ALL SELECT 'AFTERLIFE_JUDGMENT', 1, -2, 3, 1, -3
    UNION ALL SELECT 'KARMA_REBIRTH', -2, 1, 1, -2, 2
    UNION ALL SELECT 'ANCESTOR_BLESSING', -2, 2, 1, -3, 2
    UNION ALL SELECT 'SACRED_LIFE', -3, 1, 1, -3, 4
    UNION ALL SELECT 'SOUL_JOURNEY', -3, 2, -2, 1, 2
    -- 奥秘
    UNION ALL SELECT 'ARCANE_GIFT', -1, -1, 0, 3, -1
    UNION ALL SELECT 'FORBIDDEN_LORE', 1, -2, -2, 3, 0
    UNION ALL SELECT 'RUNE_GLYPH', -1, -1, 2, 2, -2
    UNION ALL SELECT 'MAGIC_TABOO', 1, -1, 3, -2, -1
    UNION ALL SELECT 'PROPHECY', -1, 1, -1, 3, -2
    -- 仪轨
    UNION ALL SELECT 'FIRE_PURIFICATION', 2, -2, 2, 1, -3
    UNION ALL SELECT 'BLOOD_OFFERING', 4, 1, 1, -4, -2
    UNION ALL SELECT 'SEASONAL_FESTIVAL', -3, 1, 1, -3, 4
    UNION ALL SELECT 'PILGRIMAGE', -3, 2, 1, -1, 1
    UNION ALL SELECT 'SACRED_CHANT', -3, 2, 2, -2, 1
    -- 战争
    UNION ALL SELECT 'HOLY_CRUSADE', 4, -2, 1, -1, -2
    UNION ALL SELECT 'JUST_DEFENSE', 1, -2, 2, 1, -2
    UNION ALL SELECT 'WAR_PEACE_VOW', -3, 3, -1, 0, 1
    UNION ALL SELECT 'MARTYRDOM', 2, 2, 1, -2, -3
    -- 知识
    UNION ALL SELECT 'SACRED_TEXT', -2, -2, 4, 2, -2
    UNION ALL SELECT 'DREAM_REVELATION', -3, 2, -2, 2, 1
    UNION ALL SELECT 'SECRET_INITIATION', -1, -2, 1, 2, 0
    UNION ALL SELECT 'ORACLE_WISDOM', -1, -1, 1, 4, -3
    UNION ALL SELECT 'FORBIDDEN_INDEX', 1, -1, 3, -2, -1
    -- 自然
    UNION ALL SELECT 'SPIRIT_OF_LAND', -3, 1, 1, -3, 4
    UNION ALL SELECT 'WIND_ANCESTOR', -3, 2, -3, 1, 3
    UNION ALL SELECT 'SACRED_GROVE', -3, 1, 1, -3, 4
    UNION ALL SELECT 'HARMONY_NATURE', -2, 2, -1, -3, 4
    -- 其他
    UNION ALL SELECT 'SYMBOLIC_MEANING', -2, 1, 2, 2, -3
    UNION ALL SELECT 'RELIC_WORSHIP', -3, 2, 1, -2, 2
    UNION ALL SELECT 'MYSTERY_CULT', -1, 2, -1, 1, -1
) s ON s.code = i.code
SET i.destruction = s.destruction,
    i.fusion = s.fusion,
    i.`order` = s.`order`,
    i.reason = s.reason,
    i.nature = s.nature
WHERE i.destruction IS NULL
  AND i.fusion IS NULL
  AND i.`order` IS NULL
  AND i.reason IS NULL
  AND i.nature IS NULL;

-- 3. 固定为非空：未匹配种子的历史/自建理念统一为 0（合法基线）
ALTER TABLE t_faith_ideal MODIFY COLUMN destruction INT NOT NULL DEFAULT 0 COMMENT '增减·毁灭（-5~5）';
ALTER TABLE t_faith_ideal MODIFY COLUMN fusion      INT NOT NULL DEFAULT 0 COMMENT '增减·融合（-5~5）';
ALTER TABLE t_faith_ideal MODIFY COLUMN `order`     INT NOT NULL DEFAULT 0 COMMENT '增减·秩序（-5~5）';
ALTER TABLE t_faith_ideal MODIFY COLUMN reason      INT NOT NULL DEFAULT 0 COMMENT '增减·理性（-5~5）';
ALTER TABLE t_faith_ideal MODIFY COLUMN nature      INT NOT NULL DEFAULT 0 COMMENT '增减·自然（-5~5）';

-- 4. 汇总校验：每项理念五项合计应为 0
SELECT COUNT(*) AS unbalanced_ideals
FROM t_faith_ideal
WHERE destruction + fusion + `order` + reason + nature <> 0;
