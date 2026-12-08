-- ============================================
-- 角色价值观迁移脚本（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < character_value_selection_migration.sql
--
-- 规则：
--   1. 角色价值观改为「一条轴选一档」，落库为 JSON 对象：axisId -> optionId，存于 value_selections。
--   2. 原 value_notes（自由文本价值观备注）重命名为 value_beliefs，作为「个人信条」自由文本保留历史数据。
--   3. 可选范围由后端按角色上下文推导：通用轴 + 所属文化特有轴 + 所属信仰特有轴，
--      不在脚本中硬编码，写入时由 CharacterServiceImpl 校验。
-- 脚本链: ... → character_module_migration.sql → character_culture_migration.sql
--          → character_faith_migration.sql → character_value_selection_migration.sql（本脚本）
-- ============================================

USE fantasy_world;

SET @db = 'fantasy_world';

-- 1. 新增 value_selections 列（JSON 对象：轴ID -> 档位ID）
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character' AND COLUMN_NAME = 'value_selections');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character ADD COLUMN value_selections TEXT COMMENT ''角色价值观选择（JSON对象：价值观轴ID -> 档位ID）'' AFTER value_notes',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. value_notes 重命名为 value_beliefs（个人信条自由文本，保留历史内容）
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character' AND COLUMN_NAME = 'value_beliefs');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character CHANGE COLUMN value_notes value_beliefs TEXT COMMENT ''角色个人信条（自由文本）''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2.1 旧的 JSON 数组文本转为自然语言（["甲","乙"] → 甲、乙），只转换仍以 [" 开头的行
UPDATE t_character
SET value_beliefs = REPLACE(REPLACE(REPLACE(TRIM(BOTH ']' FROM TRIM(BOTH '[' FROM value_beliefs)), '","', '、'), '"', ''), ' ', '')
WHERE value_beliefs LIKE '["%';

-- 2.2 未做过价值选择的角色统一初始化为空 JSON 对象
UPDATE t_character SET value_selections = '{}' WHERE value_selections IS NULL;

-- 核对：角色表价值相关列
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character'
  AND COLUMN_NAME IN ('value_notes', 'value_beliefs', 'value_selections')
ORDER BY ORDINAL_POSITION;

-- 核对：信条文本样例
SELECT id, name, value_beliefs
FROM t_character
ORDER BY id
LIMIT 8;

-- 核对：已选价值观的角色（初始应为空）
SELECT COUNT(*) AS characters_with_values
FROM t_character
WHERE value_selections IS NOT NULL
  AND value_selections NOT IN ('', '{}');
