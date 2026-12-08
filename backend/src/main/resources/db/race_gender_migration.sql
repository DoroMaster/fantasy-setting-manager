-- ============================================
-- 种族性别限制迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < race_gender_migration.sql
--
-- 规则：
--   1. 种族（t_race）增加 gender_limit 字段，描述该种族的性别构成。
--   2. 取值：BOTH 男女两性 / MALE_ONLY 只有男性 / FEMALE_ONLY 只有女性 /
--            HERMAPHRODITE 双性别（雌雄同体） / NONE 无性别。
--   3. 默认 BOTH（男女两性）；本脚本幂等，可重复执行。
-- ============================================

USE fantasy_world;

SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_race'
      AND COLUMN_NAME = 'gender_limit'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_race ADD COLUMN gender_limit VARCHAR(32) NOT NULL DEFAULT ''BOTH'' COMMENT ''性别限制：BOTH男女两性/MALE_ONLY只有男性/FEMALE_ONLY只有女性/HERMAPHRODITE双性别/NONE无性别'' AFTER parent_id',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
