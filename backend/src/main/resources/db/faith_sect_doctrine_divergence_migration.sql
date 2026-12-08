-- ----------------------------------------------------------------------------
-- 组织分歧迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 两个派系持有的派系组织选项不同也会造成少量分歧：
-- 按双方组织选项集合的 Jaccard 距离（交集 / 并集）计分，最高 10 分；
-- 双方都没有组织选项时为 0。结果落库为 divergence_doctrine。
-- ----------------------------------------------------------------------------

DROP PROCEDURE IF EXISTS migrate_faith_sect_doctrine_divergence;
DELIMITER $$
CREATE PROCEDURE migrate_faith_sect_doctrine_divergence()
BEGIN
    DECLARE column_count INT;

    SELECT COUNT(*) INTO column_count
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_relation'
      AND COLUMN_NAME = 'divergence_doctrine';

    IF column_count = 0 THEN
        ALTER TABLE t_faith_sect_relation
            ADD COLUMN divergence_doctrine INT NOT NULL DEFAULT 0
            COMMENT '派系组织选项不同造成的分歧（最高10）' AFTER divergence_external;
    END IF;
END$$
DELIMITER ;

CALL migrate_faith_sect_doctrine_divergence();
DROP PROCEDURE migrate_faith_sect_doctrine_divergence;

-- 字段新增后需调用 POST /api/faith-sects/relations/recalculate 回填历史关系
