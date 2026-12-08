-- ----------------------------------------------------------------------------
-- 正统派系与全局分歧修正迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. t_faith_sect 增加 is_orthodox：每个信仰至多一个正统派系，唯一性由服务层保证。
-- 2. t_faith_sect_relation 增加 divergence_base（修正前分歧）与 orthodox_modifier
--    （正统派系对同信仰某派系的六种外交态度，对该派系与同信仰其他派系分歧度的全局百分比修正）。
-- 3. 历史主派系（source_faith_id = faith_id）默认标为正统；已有正统的信仰不覆盖用户选择。
-- ----------------------------------------------------------------------------

DROP PROCEDURE IF EXISTS migrate_faith_sect_orthodoxy;
DELIMITER $$
CREATE PROCEDURE migrate_faith_sect_orthodoxy()
BEGIN
    DECLARE column_count INT;

    -- 1. 派系正统标记
    SELECT COUNT(*) INTO column_count
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect'
      AND COLUMN_NAME = 'is_orthodox';
    IF column_count = 0 THEN
        ALTER TABLE t_faith_sect
            ADD COLUMN is_orthodox TINYINT(1) NOT NULL DEFAULT 0
            COMMENT '是否正统派系（每个信仰至多一个）' AFTER sort_order;
    END IF;

    -- 2. 关系表：修正前分歧与正统修正百分比
    SELECT COUNT(*) INTO column_count
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_relation'
      AND COLUMN_NAME = 'divergence_base';
    IF column_count = 0 THEN
        ALTER TABLE t_faith_sect_relation
            ADD COLUMN divergence_base INT NOT NULL DEFAULT 0
            COMMENT '正统修正前的分歧度 0~100' AFTER divergence;
        UPDATE t_faith_sect_relation SET divergence_base = divergence;
    END IF;
    SELECT COUNT(*) INTO column_count
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_relation'
      AND COLUMN_NAME = 'orthodox_modifier';
    IF column_count = 0 THEN
        ALTER TABLE t_faith_sect_relation
            ADD COLUMN orthodox_modifier INT NOT NULL DEFAULT 0
            COMMENT '正统派系外交态度带来的全局百分比修正' AFTER divergence_base;
    END IF;

    -- 3. 历史主派系默认设为正统；已手工指定过正统的信仰不覆盖
    UPDATE t_faith_sect s
    JOIN (
        SELECT faith_id, MIN(id) AS main_id
        FROM t_faith_sect
        WHERE source_faith_id = faith_id
        GROUP BY faith_id
    ) m ON s.id = m.main_id
    LEFT JOIN t_faith_sect existing
        ON existing.faith_id = s.faith_id AND existing.is_orthodox = 1
    SET s.is_orthodox = 1
    WHERE existing.id IS NULL;
END$$
DELIMITER ;

CALL migrate_faith_sect_orthodoxy();
DROP PROCEDURE migrate_faith_sect_orthodoxy;

-- 供核对：SELECT faith_id, SUM(is_orthodox) FROM t_faith_sect GROUP BY faith_id;
