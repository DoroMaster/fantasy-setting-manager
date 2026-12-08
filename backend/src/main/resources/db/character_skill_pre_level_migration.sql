-- ============================================
-- 角色技能树前置等级需求迁移脚本（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < character_skill_pre_level_migration.sql
--
-- 规则：
--   1. t_character_skill_node 增加 pre_level_requirements 列，JSON 对象「前置节点ID -> 所需等级」。
--   2. 未配置的需求按 1 级处理，历史节点统一初始化为 {}，不改变现有前置关系。
--   3. 每项需求须在 1 ~ 前置节点 maxLevel 之间；降低前置节点最大等级时，
--      若有后续节点要求更高等级，后端会拒绝保存。
-- 脚本链: ... → character_module_migration.sql → character_culture_migration.sql
--          → character_faith_migration.sql → character_value_selection_migration.sql
--          → character_skill_pre_level_migration.sql（本脚本）
-- ============================================

USE fantasy_world;

SET @db = 'fantasy_world';

-- 1. 增加前置等级需求列
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character_skill_node'
            AND COLUMN_NAME = 'pre_level_requirements');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character_skill_node ADD COLUMN pre_level_requirements TEXT NULL COMMENT ''前置节点等级需求（JSON对象：前置节点ID -> 所需等级，缺省1）'' AFTER pre_ids',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 历史数据初始化：空值统一为 {}
UPDATE t_character_skill_node
SET pre_level_requirements = '{}'
WHERE pre_level_requirements IS NULL OR TRIM(pre_level_requirements) = '';

-- 核对：列定义与需求分布
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character_skill_node'
  AND COLUMN_NAME = 'pre_level_requirements';

SELECT COUNT(*) AS nodes_with_level_requirement
FROM t_character_skill_node
WHERE pre_level_requirements IS NOT NULL AND pre_level_requirements <> '{}';
