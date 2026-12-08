-- ============================================
-- 训练操典 / 制造图纸：解锁科技 -> 解锁需求
-- 执行方式: mysql -uroot -proot < unlock_requirement_migration.sql
--
-- 规则：
--   1. 解锁需求为「单个节点」：unlock_type + unlock_node_id。
--   2. unlock_type 取值：
--        TECH               科技节点（研发该科技后解锁）
--        ORGANIZATION_FORM  组织形态节点（阵营采用该形态后解锁）
--        POWER_SYSTEM       权力制度节点（阵营采用该制度后解锁）
--        COUNCIL_SYSTEM     议政制度节点（阵营采用该制度后解锁）
--      两者均为空表示无解锁限制。
--   3. 旧 req_tech_ids 为 JSON 数组，历史数据取第一个科技 ID 迁移；
--      req_tech_ids 列保留兼容但不再参与操典 / 图纸的解锁判定。
--   4. 幂等：列与索引按 information_schema 判断，迁移只在尚未设置解锁需求时执行。
-- ============================================

USE fantasy_world;

SET @db = 'fantasy_world';

-- 1. t_drill.unlock_type
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_drill' AND COLUMN_NAME='unlock_type');
SET @sql = IF(@c=0,
    'ALTER TABLE t_drill ADD COLUMN unlock_type VARCHAR(20) NULL COMMENT ''解锁需求类型：TECH/ORGANIZATION_FORM/POWER_SYSTEM/COUNCIL_SYSTEM，空表示不限'' AFTER era',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. t_drill.unlock_node_id
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_drill' AND COLUMN_NAME='unlock_node_id');
SET @sql = IF(@c=0,
    'ALTER TABLE t_drill ADD COLUMN unlock_node_id BIGINT NULL COMMENT ''解锁节点ID（对应科技或政体节点）'' AFTER unlock_type',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. t_blueprint.unlock_type
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_blueprint' AND COLUMN_NAME='unlock_type');
SET @sql = IF(@c=0,
    'ALTER TABLE t_blueprint ADD COLUMN unlock_type VARCHAR(20) NULL COMMENT ''解锁需求类型：TECH/ORGANIZATION_FORM/POWER_SYSTEM/COUNCIL_SYSTEM，空表示不限'' AFTER era',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4. t_blueprint.unlock_node_id
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_blueprint' AND COLUMN_NAME='unlock_node_id');
SET @sql = IF(@c=0,
    'ALTER TABLE t_blueprint ADD COLUMN unlock_node_id BIGINT NULL COMMENT ''解锁节点ID（对应科技或政体节点）'' AFTER unlock_type',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5. 索引
SET @i = (SELECT COUNT(*) FROM information_schema.STATISTICS
          WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_drill' AND INDEX_NAME='idx_drill_unlock');
SET @sql = IF(@i=0, 'CREATE INDEX idx_drill_unlock ON t_drill (unlock_type, unlock_node_id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @i = (SELECT COUNT(*) FROM information_schema.STATISTICS
          WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_blueprint' AND INDEX_NAME='idx_blueprint_unlock');
SET @sql = IF(@i=0, 'CREATE INDEX idx_blueprint_unlock ON t_blueprint (unlock_type, unlock_node_id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 6. 历史 JSON 数组科技 -> 单个科技节点（仅迁移尚未设置解锁需求的行）
UPDATE t_drill
SET unlock_type = 'TECH',
    unlock_node_id = CAST(JSON_EXTRACT(req_tech_ids, '$[0]') AS UNSIGNED),
    req_tech_ids = NULL
WHERE unlock_type IS NULL AND unlock_node_id IS NULL
  AND req_tech_ids IS NOT NULL AND JSON_VALID(req_tech_ids)
  AND JSON_LENGTH(req_tech_ids) > 0
  AND JSON_EXTRACT(req_tech_ids, '$[0]') IS NOT NULL;

UPDATE t_blueprint
SET unlock_type = 'TECH',
    unlock_node_id = CAST(JSON_EXTRACT(req_tech_ids, '$[0]') AS UNSIGNED),
    req_tech_ids = NULL
WHERE unlock_type IS NULL AND unlock_node_id IS NULL
  AND req_tech_ids IS NOT NULL AND JSON_VALID(req_tech_ids)
  AND JSON_LENGTH(req_tech_ids) > 0
  AND JSON_EXTRACT(req_tech_ids, '$[0]') IS NOT NULL;

-- 7. 兼容历史纯数字写法（非 JSON 数组）
UPDATE t_drill
SET unlock_type = 'TECH', unlock_node_id = CAST(req_tech_ids AS UNSIGNED), req_tech_ids = NULL
WHERE unlock_type IS NULL AND unlock_node_id IS NULL
  AND req_tech_ids REGEXP '^[0-9]+$';

UPDATE t_blueprint
SET unlock_type = 'TECH', unlock_node_id = CAST(req_tech_ids AS UNSIGNED), req_tech_ids = NULL
WHERE unlock_type IS NULL AND unlock_node_id IS NULL
  AND req_tech_ids REGEXP '^[0-9]+$';

-- 核对
SELECT 'drill_with_unlock' AS kind, COUNT(*) AS total FROM t_drill WHERE unlock_type IS NOT NULL
UNION ALL SELECT 'blueprint_with_unlock', COUNT(*) FROM t_blueprint WHERE unlock_type IS NOT NULL;
