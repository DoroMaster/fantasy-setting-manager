-- ============================================
-- 信仰经典库迁移：按信仰独占的经典改为全局经典库 + 信仰引用
-- 执行方式: mysql -uroot -proot < faith_classic_library_migration.sql
--
-- 前置：先执行 faith_migration.sql 与 faith_advanced_migration.sql。
--
-- 规则：
--   1. 新建 t_faith_classic_link，记录信仰与经典的引用及展示顺序。
--   2. 旧 t_faith_classic 每行属于一个信仰；按著作名称去重为全局经典，
--      再为每个信仰写入引用（不同信仰可引用同一条经典）。
--   3. 迁移完成后删除 t_faith_classic.faith_id，经典表成为全局库。
--   4. 本脚本幂等，可重复执行，不覆盖用户已有数据。
-- ============================================

USE fantasy_world;

-- 1. 信仰与经典的引用表
CREATE TABLE IF NOT EXISTS t_faith_classic_link (
    id          BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    faith_id    BIGINT NOT NULL                COMMENT '信仰ID',
    classic_id  BIGINT NOT NULL                COMMENT '经典库ID',
    sort_order  INT    NOT NULL DEFAULT 0      COMMENT '该信仰内的展示顺序',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faith_classic_link (faith_id, classic_id),
    KEY idx_faith_classic_link_classic (classic_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信仰引用的经典（同一经典可被多个信仰引用）';

-- 2. 旧数据迁移：仅在 t_faith_classic 仍有 faith_id 列时执行
SET @has_legacy = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_faith_classic'
      AND COLUMN_NAME = 'faith_id'
);

SET @sql = IF(@has_legacy > 0,
    'INSERT INTO t_faith_classic_link (faith_id, classic_id, sort_order)
     SELECT c.faith_id, keep.id, c.sort_order
     FROM t_faith_classic c
     JOIN (SELECT title, MIN(id) AS id FROM t_faith_classic GROUP BY title) keep
       ON keep.title = c.title
     WHERE c.faith_id IS NOT NULL
       AND NOT EXISTS (
           SELECT 1 FROM t_faith_classic_link l
           WHERE l.faith_id = c.faith_id AND l.classic_id = keep.id
       )',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 删除按信仰重复存储的经典，只保留同名著作的第一条作为全局经典
DELETE c FROM t_faith_classic c
JOIN (SELECT title, MIN(id) AS min_id FROM t_faith_classic GROUP BY title) keep
  ON keep.title = c.title
WHERE c.id > keep.min_id;

-- 4. 经典表不再属于单个信仰
SET @sql = IF(@has_legacy > 0,
    'ALTER TABLE t_faith_classic DROP COLUMN faith_id',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
