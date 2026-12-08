-- ============================================
-- 时代体系迁移：部落 → 城邦 → 帝国 → 工业 → 界域
-- 执行方式: mysql -uroot -proot < era_migration.sql
--
-- 社会发展度每 20 点晋升一个时代：部落 0~20 / 城邦 21~40 / 帝国 41~60 / 工业 61~80 / 界域 81 以上
-- 门槛（区间下限）：部落 0 / 城邦 21 / 帝国 41 / 工业 61 / 界域 81
--
-- 规则：
--   1. 科技节点 t_tech_node 增加 era（时代）；研发时阵营时代须不低于节点时代。
--   2. 价值观轴 t_value_axis 增加 era（时代限制）。
--   3. 政体节点 t_polity_node 增加 era、req_tech_ids（所需科技 JSON）、五项理念下限 min_*。
--   4. 种族权利档位 t_race_right_option 增加 era、req_tech_ids、五项理念下限 min_*。
--   5. 本脚本幂等，可重复执行；已有数据默认归入部落时代，不覆盖用户后续编辑。
-- ============================================

USE fantasy_world;

-- --------------------------------------------
-- 通用：按列是否存在来决定是否 ALTER（每个字段一段）
-- --------------------------------------------

SET @db = 'fantasy_world';

-- t_tech_node.era
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_tech_node' AND COLUMN_NAME='era');
SET @sql = IF(@c=0, 'ALTER TABLE t_tech_node ADD COLUMN era VARCHAR(20) NOT NULL DEFAULT ''TRIBE'' COMMENT ''时代：TRIBE/CITY_STATE/EMPIRE/INDUSTRIAL/REALM'' AFTER tree_id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- t_value_axis.era
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_value_axis' AND COLUMN_NAME='era');
SET @sql = IF(@c=0, 'ALTER TABLE t_value_axis ADD COLUMN era VARCHAR(20) NOT NULL DEFAULT ''TRIBE'' COMMENT ''时代限制：阵营时代不低于该值才可选'' AFTER category', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- t_polity_node.era
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_polity_node' AND COLUMN_NAME='era');
SET @sql = IF(@c=0, 'ALTER TABLE t_polity_node ADD COLUMN era VARCHAR(20) NOT NULL DEFAULT ''TRIBE'' COMMENT ''时代限制'' AFTER type', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- t_polity_node.req_tech_ids
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_polity_node' AND COLUMN_NAME='req_tech_ids');
SET @sql = IF(@c=0, 'ALTER TABLE t_polity_node ADD COLUMN req_tech_ids VARCHAR(500) NULL COMMENT ''所需科技ID列表（JSON数组，NULL/空表示不限）'' AFTER pre_ids', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- t_race_right_option.era
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_race_right_option' AND COLUMN_NAME='era');
SET @sql = IF(@c=0, 'ALTER TABLE t_race_right_option ADD COLUMN era VARCHAR(20) NOT NULL DEFAULT ''TRIBE'' COMMENT ''时代限制'' AFTER right_id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- t_race_right_option.req_tech_ids
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_race_right_option' AND COLUMN_NAME='req_tech_ids');
SET @sql = IF(@c=0, 'ALTER TABLE t_race_right_option ADD COLUMN req_tech_ids VARCHAR(500) NULL COMMENT ''所需科技ID列表（JSON数组）'' AFTER era', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 政体节点与种族权利档位的五项理念下限（逐列显式声明，保持脚本幂等）
-- t_polity_node
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_polity_node' AND COLUMN_NAME='min_destruction');
SET @sql = IF(@c=0, 'ALTER TABLE t_polity_node ADD COLUMN min_destruction INT NULL COMMENT ''选择限制·毁灭下限（NULL 不限）''', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_polity_node' AND COLUMN_NAME='min_fusion');
SET @sql = IF(@c=0, 'ALTER TABLE t_polity_node ADD COLUMN min_fusion INT NULL COMMENT ''选择限制·融合下限（NULL 不限）''', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_polity_node' AND COLUMN_NAME='min_order');
SET @sql = IF(@c=0, 'ALTER TABLE t_polity_node ADD COLUMN min_order INT NULL COMMENT ''选择限制·秩序下限（NULL 不限）''', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_polity_node' AND COLUMN_NAME='min_reason');
SET @sql = IF(@c=0, 'ALTER TABLE t_polity_node ADD COLUMN min_reason INT NULL COMMENT ''选择限制·理性下限（NULL 不限）''', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_polity_node' AND COLUMN_NAME='min_nature');
SET @sql = IF(@c=0, 'ALTER TABLE t_polity_node ADD COLUMN min_nature INT NULL COMMENT ''选择限制·自然下限（NULL 不限）''', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- t_race_right_option
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_race_right_option' AND COLUMN_NAME='min_destruction');
SET @sql = IF(@c=0, 'ALTER TABLE t_race_right_option ADD COLUMN min_destruction INT NULL COMMENT ''选择限制·毁灭下限（NULL 不限）''', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_race_right_option' AND COLUMN_NAME='min_fusion');
SET @sql = IF(@c=0, 'ALTER TABLE t_race_right_option ADD COLUMN min_fusion INT NULL COMMENT ''选择限制·融合下限（NULL 不限）''', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_race_right_option' AND COLUMN_NAME='min_order');
SET @sql = IF(@c=0, 'ALTER TABLE t_race_right_option ADD COLUMN min_order INT NULL COMMENT ''选择限制·秩序下限（NULL 不限）''', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_race_right_option' AND COLUMN_NAME='min_reason');
SET @sql = IF(@c=0, 'ALTER TABLE t_race_right_option ADD COLUMN min_reason INT NULL COMMENT ''选择限制·理性下限（NULL 不限）''', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_race_right_option' AND COLUMN_NAME='min_nature');
SET @sql = IF(@c=0, 'ALTER TABLE t_race_right_option ADD COLUMN min_nature INT NULL COMMENT ''选择限制·自然下限（NULL 不限）''', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- --------------------------------------------
-- 存量数据规整
--  tol：历史种子节点中的异常下限清零（部落节点无需设置选择下限）。
--  仅影响 era='TRIBE' 且 min 下限合计 > 0 的节点；此类节点当前无阵营研发。
-- --------------------------------------------
UPDATE t_tech_node
SET min_destruction = NULL, min_fusion = NULL, min_order = NULL,
    min_reason = NULL, min_nature = NULL
WHERE era = 'TRIBE'
  AND COALESCE(min_destruction,0) + COALESCE(min_fusion,0) + COALESCE(min_order,0)
    + COALESCE(min_reason,0) + COALESCE(min_nature,0) > 0;

-- --------------------------------------------
-- 核对（供执行后人工查看）
-- --------------------------------------------
SELECT 't_tech_node' AS tbl, COUNT(*) AS total,
       SUM(era = 'TRIBE') AS tribe, SUM(era <> 'TRIBE') AS other_era FROM t_tech_node;
SELECT 't_value_axis' AS tbl, COUNT(*) AS total FROM t_value_axis;
SELECT 't_polity_node' AS tbl, COUNT(*) AS total FROM t_polity_node;
SELECT 't_race_right_option' AS tbl, COUNT(*) AS total FROM t_race_right_option;
