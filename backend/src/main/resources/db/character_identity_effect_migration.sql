-- ============================================
-- 角色身份理念影响迁移脚本（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < character_identity_effect_migration.sql
--
-- 规则：
--   1. t_character_identity 增加五项理念影响列，范围 -10 ~ 10，历史默认 0。
--   2. 仅对当前五项影响全为 0 的种子身份填入主题化初始影响，不覆盖已编辑的身份。
--   3. 角色所选身份的理念影响计入角色社会理念汇总。
-- 脚本链: ... → character_module_migration.sql → character_skill_pre_level_migration.sql
--          → character_identity_effect_migration.sql（本脚本）
-- ============================================

USE fantasy_world;

SET @db = 'fantasy_world';

-- 1. 增加五项理念影响列（按 trait 表同口径）
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character_identity' AND COLUMN_NAME = 'effect_destruction');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character_identity ADD COLUMN effect_destruction INT NOT NULL DEFAULT 0 COMMENT ''身份理念影响（-10 ~ 10）'' AFTER color',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character_identity' AND COLUMN_NAME = 'effect_fusion');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character_identity ADD COLUMN effect_fusion INT NOT NULL DEFAULT 0 COMMENT ''身份理念影响（-10 ~ 10）'' AFTER effect_destruction',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character_identity' AND COLUMN_NAME = 'effect_order');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character_identity ADD COLUMN effect_order INT NOT NULL DEFAULT 0 COMMENT ''身份理念影响（-10 ~ 10）'' AFTER effect_fusion',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character_identity' AND COLUMN_NAME = 'effect_reason');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character_identity ADD COLUMN effect_reason INT NOT NULL DEFAULT 0 COMMENT ''身份理念影响（-10 ~ 10）'' AFTER effect_order',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character_identity' AND COLUMN_NAME = 'effect_nature');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character_identity ADD COLUMN effect_nature INT NOT NULL DEFAULT 0 COMMENT ''身份理念影响（-10 ~ 10）'' AFTER effect_reason',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 种子身份初始影响：仅全零身份回填，避免覆盖用户编辑
UPDATE t_character_identity SET effect_destruction=0, effect_fusion=1, effect_order=-1, effect_reason=0, effect_nature=1
WHERE code='ID_NOBLE' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=0, effect_fusion=1, effect_order=-1, effect_reason=0, effect_nature=1
WHERE code='ID_COMMONER' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=-1, effect_fusion=0, effect_order=1, effect_reason=3, effect_nature=-1
WHERE code='ID_SCHOLAR' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=0, effect_fusion=0, effect_order=1, effect_reason=1, effect_nature=1
WHERE code='ID_ARTISAN' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=0, effect_fusion=2, effect_order=1, effect_reason=-1, effect_nature=0
WHERE code='ID_PRIEST' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=1, effect_fusion=0, effect_order=2, effect_reason=0, effect_nature=-1
WHERE code='ID_KNIGHT' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=0, effect_fusion=2, effect_order=-1, effect_reason=1, effect_nature=0
WHERE code='ID_MERCHANT' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=0, effect_fusion=2, effect_order=0, effect_reason=-1, effect_nature=1
WHERE code='ID_POET' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=-1, effect_fusion=0, effect_order=0, effect_reason=1, effect_nature=2
WHERE code='ID_HEALER' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=1, effect_fusion=0, effect_order=-1, effect_reason=0, effect_nature=1
WHERE code='ID_ADVENTURER' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=0, effect_fusion=-1, effect_order=0, effect_reason=1, effect_nature=2
WHERE code='ID_HERMIT' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;
UPDATE t_character_identity SET effect_destruction=0, effect_fusion=1, effect_order=2, effect_reason=1, effect_nature=-1
WHERE code='ID_COURTIER' AND effect_destruction=0 AND effect_fusion=0 AND effect_order=0 AND effect_reason=0 AND effect_nature=0;

-- 核对：五列定义与非零种子数量
SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_DEFAULT, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character_identity'
  AND COLUMN_NAME IN ('effect_destruction','effect_fusion','effect_order','effect_reason','effect_nature')
ORDER BY ORDINAL_POSITION;

SELECT COUNT(*) AS identities_with_effect
FROM t_character_identity
WHERE effect_destruction <> 0 OR effect_fusion <> 0 OR effect_order <> 0
   OR effect_reason <> 0 OR effect_nature <> 0;
