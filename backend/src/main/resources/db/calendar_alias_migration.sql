-- ============================================
-- 历法别称迁移脚本：为 t_calendar 增加月份别称与年份别称（幂等）
-- 执行方式: mysql -uroot -proot --default-character-set=utf8mb4 < calendar_alias_migration.sql
--
-- 别称口径：
--   1. month_aliases：月份别称 JSON 数组，第 1 项对应第 1 月，如 ["霜月","雾月",...]。
--      长度可与 months_per_year 不同；超出数组长度的月份回退为「第 N 月」。
--   2. year_alias_mode：年份别称模式
--        NONE            不使用年份别称（默认）
--        SEXAGENARY      六十甲子（天干×地支，60 年循环）
--        EARTHLY_BRANCH  十二地支（子丑寅卯…，12 年循环）
--        CUSTOM          自定义循环，读取 year_aliases
--   3. year_aliases：自定义年份别称 JSON 数组，按 (year-1) mod 长度 取样；
--      负数年份同样按取模循环，保证纪元前也有别称。
--   4. 年份别称只作为展示层的可读别名，不改变历法年份与绝对年份的换算。
-- ============================================

USE fantasy_world;

-- 1. 加列（MySQL 无 ADD COLUMN IF NOT EXISTS，用 information_schema 判断）
SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_calendar' AND COLUMN_NAME = 'month_aliases'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_calendar ADD COLUMN month_aliases TEXT NULL COMMENT ''月份别称 JSON 数组，第1项对应第1月'' AFTER days_per_month',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_calendar' AND COLUMN_NAME = 'year_alias_mode'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_calendar ADD COLUMN year_alias_mode VARCHAR(20) NOT NULL DEFAULT ''NONE'' COMMENT ''年份别称模式：NONE/SEXAGENARY/EARTHLY_BRANCH/CUSTOM'' AFTER month_aliases',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_calendar' AND COLUMN_NAME = 'year_aliases'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_calendar ADD COLUMN year_aliases TEXT NULL COMMENT ''自定义年份别称循环 JSON 数组'' AFTER year_alias_mode',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 历史数据兜底
UPDATE t_calendar SET month_aliases = '[]' WHERE month_aliases IS NULL OR TRIM(month_aliases) = '';
UPDATE t_calendar SET year_aliases  = '[]' WHERE year_aliases  IS NULL OR TRIM(year_aliases)  = '';
UPDATE t_calendar SET year_alias_mode = 'NONE'
WHERE year_alias_mode IS NULL OR TRIM(year_alias_mode) = '';

-- 3. 为示例历法回填别称（按 code 定位，幂等覆盖）
-- 公历：保留通用的十二月令别称，年份不设别称
UPDATE t_calendar SET
    month_aliases = '["孟春","仲春","季春","孟夏","仲夏","季夏","孟秋","仲秋","季秋","孟冬","仲冬","季冬"]',
    year_alias_mode = 'NONE', year_aliases = '[]'
WHERE code = 'GREGORIAN';

-- 精灵历：精灵月令 + 六十甲子纪年
UPDATE t_calendar SET
    month_aliases = '["新芽月","嫩枝叶月","繁花月","暖风月","长日月","烈焰月","金色月","丰收月","落叶月","晦暗月","寒霜月","静谧月"]',
    year_alias_mode = 'SEXAGENARY', year_aliases = '[]'
WHERE code = 'ELVEN';

-- 矮人历：霜月雾月等奇幻月名 + 十二地支纪年
UPDATE t_calendar SET
    month_aliases = '["霜月","雾月","寒月","雪月","冰月","风月","花月","雨月","雷月","炎月","星月","朔月"]',
    year_alias_mode = 'EARTHLY_BRANCH', year_aliases = '[]'
WHERE code = 'DWARVEN';

-- 龙裔历：龙焰月令 + 自定义龙年循环
UPDATE t_calendar SET
    month_aliases = '["初焰月","炽鳞月","焚风月","熔岩月","曜金月","裂谷月","暮炎月","灰烬月","寒鳞月","蛰伏月","醒龙月","祭龙月"]',
    year_alias_mode = 'CUSTOM',
    year_aliases = '["龙初","龙腾","龙翔","龙盛","龙隐","龙寂"]'
WHERE code = 'DRACONIC';

-- 星辉历：星月令 + 十二星次纪年
UPDATE t_calendar SET
    month_aliases = '["星遥月","星寂月","星辉月","星芒月","星轨月","星陨月","星兴月","星灿月","星渡月","星隐月","星幻月","星归月"]',
    year_alias_mode = 'CUSTOM',
    year_aliases = '["星纪","玄枵","娵訾","降娄","大梁","实沈","鹑首","鹑火","鹑尾","寿星","大火","析木"]'
WHERE code = 'ASTRAL';
