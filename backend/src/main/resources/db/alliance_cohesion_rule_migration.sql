-- ----------------------------------------------------------------------------
-- 联盟非自定义团结度条目的基础值与特有计算规则（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 给 t_alliance_cohesion_item 增加 base_value 与 rule_config 两列。
-- 2. 首次执行为六项条目写入基础值与默认规则；已有规则配置不覆盖，复跑只补空配置。
-- 3. 计算口径：文化 / 种族按「每多一种减少 + 亚系比例」，信仰按「每多一派系减少 + 异端额外减少」，
--    理念按「最高理念相同增加 / 不同减少」，外交按每种态度的影响，规模按成员时代增减（负数增加）。
-- ----------------------------------------------------------------------------

USE fantasy_world;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_alliance_cohesion_item'
      AND COLUMN_NAME = 'base_value'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE t_alliance_cohesion_item ADD COLUMN base_value INT NOT NULL DEFAULT 0 COMMENT ''条目基础值，特有规则的计算起点'' AFTER description',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_alliance_cohesion_item'
      AND COLUMN_NAME = 'rule_config'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE t_alliance_cohesion_item ADD COLUMN rule_config TEXT NULL COMMENT ''该条目特有计算规则 JSON'' AFTER base_value',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @rule_json = JSON_OBJECT(
    'extraCulturePenalty', 15,
    'subcultureFactorPercent', 50,
    'extraSectPenalty', 15,
    'heresyPenalty', 20,
    'extraRacePenalty', 15,
    'subraceFactorPercent', 50,
    'sameTopIdeologyBonus', 5,
    'differentTopIdeologyPenalty', 5,
    'attitudeImpacts', JSON_OBJECT(
        'ALLIANCE', 10,
        'COOPERATIVE', 6,
        'INDIFFERENT', 0,
        'WARY', -3,
        'BULLYING', -8,
        'HOSTILE', -12),
    'eraPenalties', JSON_OBJECT(
        'TRIBE', 5,
        'CITY_STATE', 8,
        'EMPIRE', 12,
        'INDUSTRIAL', 15,
        'REALM', 20)
);

UPDATE t_alliance_cohesion_item i
SET i.base_value = CASE i.code
        WHEN 'CULTURE' THEN 30
        WHEN 'FAITH' THEN 30
        WHEN 'RACE' THEN 30
        WHEN 'IDEOLOGY' THEN 35
        WHEN 'DIPLOMACY' THEN 30
        WHEN 'SCALE' THEN 50
        ELSE i.base_value
    END,
    i.rule_config = CAST(@rule_json AS CHAR),
    i.description = CASE i.code
        WHEN 'CULTURE' THEN '成员主流文化的一致性；每多一种文化降低，亚文化按配置比例计入。'
        WHEN 'FAITH' THEN '成员主流信仰派系的一致性；每多一个派系降低，宣布异端额外降低。'
        WHEN 'RACE' THEN '成员主体种族的一致性；每多一个种族降低，亚种按配置比例计入。'
        WHEN 'IDEOLOGY' THEN '成员最高社会理念的相近程度；最高理念相同提升，不同则降低。'
        WHEN 'DIPLOMACY' THEN '成员之间互相采取的外交态度带来的信任基础；不同态度按配置增减。'
        WHEN 'SCALE' THEN '联盟成员规模的可控程度；每多一个成员按其时代降低。'
        ELSE i.description
    END
WHERE (i.rule_config IS NULL OR TRIM(i.rule_config) = '')
  AND i.code IN ('CULTURE', 'FAITH', 'RACE', 'IDEOLOGY', 'DIPLOMACY', 'SCALE');

-- 核对：
-- SELECT code, base_value, rule_config FROM t_alliance_cohesion_item ORDER BY sort_order;
