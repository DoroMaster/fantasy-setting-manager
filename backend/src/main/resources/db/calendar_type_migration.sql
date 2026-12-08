-- ============================================
-- 历法类型迁移脚本：在已有 t_calendar 表上增加 calendar_type 列（幂等）
-- 执行方式: mysql -uroot -proot --default-character-set=utf8mb4 < calendar_type_migration.sql
--
-- 新增五种历法类型：
--   SOLAR      太阳历
--   LUNAR      月亮历
--   LUNISOLAR  日月合历
--   STELLAR    星历
--   STELLUNAR  星月合历
-- ============================================

USE fantasy_world;

-- 1. 加列（MySQL 无 ADD COLUMN IF NOT EXISTS，用 information_schema 判断）
SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_calendar' AND COLUMN_NAME = 'calendar_type'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_calendar ADD COLUMN calendar_type VARCHAR(20) NOT NULL DEFAULT ''SOLAR'' COMMENT ''历法类型：SOLAR太阳历/LUNAR月亮历/LUNISOLAR日月合历/STELLAR星历/STELLUNAR星月合历'' AFTER description',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 回填五套示例历法的类型（按 code 定位，幂等覆盖）
UPDATE t_calendar SET calendar_type = 'SOLAR'      WHERE code = 'GREGORIAN';
UPDATE t_calendar SET calendar_type = 'LUNAR'      WHERE code = 'ELVEN';
UPDATE t_calendar SET calendar_type = 'LUNISOLAR'  WHERE code = 'DWARVEN';
UPDATE t_calendar SET calendar_type = 'STELLAR'    WHERE code = 'DRACONIC';
UPDATE t_calendar SET calendar_type = 'STELLUNAR'  WHERE code = 'ASTRAL';

-- 3. 历史自由录入的历法若尚未归类，统一为太阳历
UPDATE t_calendar SET calendar_type = 'SOLAR' WHERE calendar_type IS NULL OR calendar_type = '';
