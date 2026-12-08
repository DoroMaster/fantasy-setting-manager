-- ----------------------------------------------------------------------------
-- 联盟目的按团结度等级产生的社会理念加成可编辑（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 每个联盟目的保存 1~5 级、五项社会理念的数值效果 JSON。
-- 2. 首次执行按旧规则回填：当前目的对应理念在该等级为「等级 × 2」，其余项为 0。
-- 3. 已有非空配置不覆盖，复跑只补空配置，用户可自由编辑五级数值。
-- ----------------------------------------------------------------------------

USE fantasy_world;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_alliance_purpose'
      AND COLUMN_NAME = 'level_effects'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE t_alliance_purpose ADD COLUMN level_effects TEXT NULL COMMENT ''五级社会理念加成 JSON 数组'' AFTER ideology',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE t_alliance_purpose p
SET p.level_effects = JSON_ARRAY(
    JSON_OBJECT('level', 1,
        'destruction', IF(p.ideology = 'DESTRUCTION', 2, 0),
        'fusion',      IF(p.ideology = 'FUSION', 2, 0),
        'order',       IF(p.ideology = 'ORDER', 2, 0),
        'reason',      IF(p.ideology = 'REASON', 2, 0),
        'nature',      IF(p.ideology = 'NATURE', 2, 0)),
    JSON_OBJECT('level', 2,
        'destruction', IF(p.ideology = 'DESTRUCTION', 4, 0),
        'fusion',      IF(p.ideology = 'FUSION', 4, 0),
        'order',       IF(p.ideology = 'ORDER', 4, 0),
        'reason',      IF(p.ideology = 'REASON', 4, 0),
        'nature',      IF(p.ideology = 'NATURE', 4, 0)),
    JSON_OBJECT('level', 3,
        'destruction', IF(p.ideology = 'DESTRUCTION', 6, 0),
        'fusion',      IF(p.ideology = 'FUSION', 6, 0),
        'order',       IF(p.ideology = 'ORDER', 6, 0),
        'reason',      IF(p.ideology = 'REASON', 6, 0),
        'nature',      IF(p.ideology = 'NATURE', 6, 0)),
    JSON_OBJECT('level', 4,
        'destruction', IF(p.ideology = 'DESTRUCTION', 8, 0),
        'fusion',      IF(p.ideology = 'FUSION', 8, 0),
        'order',       IF(p.ideology = 'ORDER', 8, 0),
        'reason',      IF(p.ideology = 'REASON', 8, 0),
        'nature',      IF(p.ideology = 'NATURE', 8, 0)),
    JSON_OBJECT('level', 5,
        'destruction', IF(p.ideology = 'DESTRUCTION', 10, 0),
        'fusion',      IF(p.ideology = 'FUSION', 10, 0),
        'order',       IF(p.ideology = 'ORDER', 10, 0),
        'reason',      IF(p.ideology = 'REASON', 10, 0),
        'nature',      IF(p.ideology = 'NATURE', 10, 0))
)
WHERE p.level_effects IS NULL
   OR TRIM(p.level_effects) = ''
   OR TRIM(p.level_effects) = '[]';

-- 核对：
-- SELECT p.code, JSON_EXTRACT(p.level_effects, '$[3]') FROM t_alliance_purpose p ORDER BY p.sort_order;
