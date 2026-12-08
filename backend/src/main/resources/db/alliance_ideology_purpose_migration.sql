-- ----------------------------------------------------------------------------
-- 联盟理念目的限制迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. t_alliance_ideology 增加 purpose_codes 列，存储该理念适用的联盟目的代号 JSON 数组。
-- 2. 空数组表示不限目的，任何联盟都可以设置该理念。
-- 3. 首次加列时按六个种子理念的语义回填目的限制；后续执行不覆盖用户已有编辑。
-- 4. 后端在设置联盟理念、修改联盟目的与修改理念限制时都会校验交集。
-- ----------------------------------------------------------------------------

USE fantasy_world;

-- 1. 增加目的限制列（已存在则跳过）
SET @has_col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_alliance_ideology'
      AND COLUMN_NAME = 'purpose_codes'
);
SET @add_col = IF(@has_col = 0,
    'ALTER TABLE t_alliance_ideology ADD COLUMN purpose_codes TEXT NULL COMMENT ''适用联盟目的代号 JSON 数组，空数组表示不限目的'' AFTER description',
    'SELECT 1');
PREPARE stmt FROM @add_col;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 仅首次加列时回填六个种子理念的目的限制，复跑不覆盖已有编辑
SET @backfill = IF(@has_col = 0,
    'UPDATE t_alliance_ideology SET purpose_codes = CASE code
        WHEN ''TARIFF_REDUCTION'' THEN ''["TRADE_UNION"]''
        WHEN ''SCHOLAR_RESIDENCE'' THEN ''["RESEARCH_COOP"]''
        WHEN ''CLERICAL_PRIVILEGE'' THEN ''["SACRED_COVENANT"]''
        WHEN ''JOINT_MANEUVER'' THEN ''["MILITARY_PACT"]''
        WHEN ''RESOURCE_SHARING'' THEN ''["TRADE_UNION","MILITARY_PACT","RESEARCH_COOP"]''
        WHEN ''STANDARDIZED_LAW'' THEN ''["SUPREME_ORDER","TRADE_UNION"]''
        ELSE ''[]'' END',
    'SELECT 1');
PREPARE stmt FROM @backfill;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 兜底空值与 NOT NULL 约束
UPDATE t_alliance_ideology
SET purpose_codes = '[]'
WHERE purpose_codes IS NULL OR TRIM(purpose_codes) = '';

ALTER TABLE t_alliance_ideology
    MODIFY COLUMN purpose_codes TEXT NOT NULL
    COMMENT '适用联盟目的代号 JSON 数组，空数组表示不限目的';

-- 核对：
-- SELECT code, name, purpose_codes FROM t_alliance_ideology ORDER BY sort_order;
