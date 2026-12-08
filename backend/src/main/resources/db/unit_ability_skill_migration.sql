-- ============================================================
-- 特有能力技能化（幂等）
-- 1. 给全局单位 / 阵营单位增加 ability_skill_ids（JSON 技能ID数组）；
-- 2. 把历史「野外生存 / 林间隐蔽」补入技能库并回填引用；
-- 3. abilities 继续作为历史名称列，保存时由 ability_skill_ids 同步。
-- 依赖：unit_skill_migration.sql
-- ============================================================

USE fantasy_world;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_unit' AND COLUMN_NAME = 'ability_skill_ids');
SET @sql = IF(@c = 0, 'ALTER TABLE t_unit ADD COLUMN ability_skill_ids VARCHAR(500) NULL COMMENT ''特有能力技能ID列表（JSON数组）'' AFTER abilities', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faction_unit' AND COLUMN_NAME = 'ability_skill_ids');
SET @sql = IF(@c = 0, 'ALTER TABLE t_faction_unit ADD COLUMN ability_skill_ids VARCHAR(500) NULL COMMENT ''特有能力技能ID列表（JSON数组）'' AFTER abilities', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 历史特有能力补入技能库，按 code 判重
INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'WILDERNESS_SURVIVAL', '野外生存', '在荒野中寻路、设营与获取给养的生存技能', '#22c55e', 170 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'WILDERNESS_SURVIVAL');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'FOREST_CONCEALMENT', '林间隐蔽', '借助林木与地形掩蔽身形、降低被发现概率的技能', '#84cc16', 180 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'FOREST_CONCEALMENT');

-- 回填历史纯文本特有能力（只处理尚未技能化的记录）
SET @id = (SELECT id FROM t_unit_skill WHERE code = 'WILDERNESS_SURVIVAL');
UPDATE t_unit SET ability_skill_ids = CONCAT('[', @id, ']'), abilities = '["野外生存"]'
WHERE abilities = '野外生存' AND (ability_skill_ids IS NULL OR ability_skill_ids = '');
UPDATE t_faction_unit SET ability_skill_ids = CONCAT('[', @id, ']'), abilities = '["野外生存"]'
WHERE abilities = '野外生存' AND (ability_skill_ids IS NULL OR ability_skill_ids = '');

SET @id = (SELECT id FROM t_unit_skill WHERE code = 'FOREST_CONCEALMENT');
UPDATE t_unit SET ability_skill_ids = CONCAT('[', @id, ']'), abilities = '["林间隐蔽"]'
WHERE abilities = '林间隐蔽' AND (ability_skill_ids IS NULL OR ability_skill_ids = '');
UPDATE t_faction_unit SET ability_skill_ids = CONCAT('[', @id, ']'), abilities = '["林间隐蔽"]'
WHERE abilities = '林间隐蔽' AND (ability_skill_ids IS NULL OR ability_skill_ids = '');
