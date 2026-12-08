-- ============================================
-- 习俗库迁移：文化独占的习俗改为全局习俗库 + 文化引用
-- 执行方式: mysql -uroot -proot < custom_library_migration.sql
--
-- 前置：先执行 culture_migration.sql。
--
-- 规则：
--   1. 新建 t_culture_custom_link，记录文化与习俗库条目的引用及展示顺序。
--   2. 旧 t_culture_custom 每行属于一个文化；按标题去重为全局习俗条目，
--      再为每个文化写入引用（不同文化可引用同一条习俗）。
--   3. 迁移完成后删除 t_culture_custom.culture_id，习俗表成为全局库。
--   4. 本脚本幂等，可重复执行，不覆盖用户已有数据。
-- ============================================

USE fantasy_world;

-- 1. 文化与习俗库条目的引用表
CREATE TABLE IF NOT EXISTS t_culture_custom_link (
    id          BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    culture_id  BIGINT NOT NULL                COMMENT '文化ID',
    custom_id   BIGINT NOT NULL                COMMENT '习俗库条目ID',
    sort_order  INT    NOT NULL DEFAULT 0      COMMENT '该文化内的展示顺序',
    PRIMARY KEY (id),
    UNIQUE KEY uk_culture_custom_link (culture_id, custom_id),
    KEY idx_culture_custom_link_custom (custom_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文化引用的习俗（同一习俗可被多个文化引用）';

-- 2. 旧数据迁移：仅在 t_culture_custom 仍有 culture_id 列时执行
SET @has_legacy = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_culture_custom'
      AND COLUMN_NAME = 'culture_id'
);

SET @sql = IF(@has_legacy > 0,
    'INSERT INTO t_culture_custom_link (culture_id, custom_id, sort_order)
     SELECT c.culture_id, keep.id, c.sort_order
     FROM t_culture_custom c
     JOIN (SELECT title, MIN(id) AS id FROM t_culture_custom GROUP BY title) keep
       ON keep.title = c.title
     WHERE c.culture_id IS NOT NULL
       AND NOT EXISTS (
           SELECT 1 FROM t_culture_custom_link l
           WHERE l.culture_id = c.culture_id AND l.custom_id = keep.id
       )',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 删除按文化重复存储的习俗，只保留同名条目的第一条作为全局库条目
DELETE c FROM t_culture_custom c
JOIN (SELECT title, MIN(id) AS min_id FROM t_culture_custom GROUP BY title) keep
  ON keep.title = c.title
WHERE c.id > keep.min_id;

-- 4. 习俗表不再属于单个文化
SET @sql = IF(@has_legacy > 0,
    'ALTER TABLE t_culture_custom DROP COLUMN culture_id',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 供核对：SELECT COUNT(*) FROM t_culture_custom; SELECT culture_id,COUNT(*) FROM t_culture_custom_link GROUP BY culture_id;
