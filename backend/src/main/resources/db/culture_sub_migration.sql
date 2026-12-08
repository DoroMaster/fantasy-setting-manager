-- ============================================
-- 亚文化层级迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < culture_sub_migration.sql
--
-- 规则：
--   1. t_culture.parent_id 为空表示主文化，非空表示亚文化（可多级，形成文化树）。
--   2. 新建亚文化时由后端复制主文化的价值尺度与习俗作为初始草稿，之后各自独立编辑。
--   3. 亚文化归属不允许形成循环；存在亚文化的文化不允许直接删除。
--   4. 本脚本幂等：重复执行不会重复加列或索引，也不会改动已有归属关系。
-- ============================================

USE fantasy_world;

-- 1. 增加 parent_id 列（兼容已有库，MySQL 8.0 无 ADD COLUMN IF NOT EXISTS，用 INFORMATION_SCHEMA 判定）
SET @col_exists = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_culture'
      AND COLUMN_NAME = 'parent_id'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_culture ADD COLUMN parent_id BIGINT NULL COMMENT ''所属主文化ID，为空表示主文化'' AFTER carrier',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 增加索引，方便按主文化查询亚文化
SET @idx_exists = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_culture'
      AND INDEX_NAME = 'idx_culture_parent'
);
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE t_culture ADD KEY idx_culture_parent (parent_id)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 示例亚文化：挂在「城邦契约文化」下，展示层级（种子只在对应主文化存在且尚无亚文化时写入）
INSERT INTO t_culture (name, description, community_scale, creed, origin, region, carrier, parent_id)
SELECT '行会契约亚文化',
       '城邦契约文化在商人行会中的分支，更强调行会内部规章与契约的可执行性。',
       '行会 / 商会', '契约先于人情，账目即是良心。', '中央平原商路', '白银山脉南麓商道', '行会 / 商会 / 仲裁庭', c.id
FROM t_culture c
WHERE c.name = '城邦契约文化'
  AND NOT EXISTS (SELECT 1 FROM t_culture s WHERE s.name = '行会契约亚文化');

-- 3.1 示例亚文化继承主文化的价值尺度与习俗（与应用内「新建亚文化」行为一致）
INSERT INTO t_culture_value (culture_id, axis_id, option_id)
SELECT s.id, v.axis_id, v.option_id
FROM t_culture s
JOIN t_culture p ON p.name = '城邦契约文化'
JOIN t_culture_value v ON v.culture_id = p.id
WHERE s.name = '行会契约亚文化'
  AND NOT EXISTS (SELECT 1 FROM t_culture_value sv WHERE sv.culture_id = s.id);

INSERT INTO t_culture_custom (culture_id, category, title, content, sort_order)
SELECT s.id, c.category, c.title, c.content, c.sort_order
FROM t_culture s
JOIN t_culture p ON p.name = '城邦契约文化'
JOIN t_culture_custom c ON c.culture_id = p.id
WHERE s.name = '行会契约亚文化'
  AND NOT EXISTS (SELECT 1 FROM t_culture_custom sc WHERE sc.culture_id = s.id);
