-- ----------------------------------------------------------------------------
-- 异典分歧迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 同信仰派系之间，一方持有「不属于所属信仰经典清单」且对方不持有的经典时，
-- 视为严重分歧（异典）：首部 50 分，第二部起每部追加 10 分，最高 70 分。
-- 该分数独立落库为 divergence_external，与信仰/经典/价值观三项相加后截断到 0~100。
-- ----------------------------------------------------------------------------

DROP PROCEDURE IF EXISTS migrate_faith_sect_external_classic;
DELIMITER $$
CREATE PROCEDURE migrate_faith_sect_external_classic()
BEGIN
    DECLARE column_count INT;

    SELECT COUNT(*) INTO column_count
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_relation'
      AND COLUMN_NAME = 'divergence_external';

    IF column_count = 0 THEN
        ALTER TABLE t_faith_sect_relation
            ADD COLUMN divergence_external INT NOT NULL DEFAULT 0
            COMMENT '异典分歧（同信仰内独占的非本信仰经典，最高70）' AFTER divergence_classic;
    END IF;
END$$
DELIMITER ;

CALL migrate_faith_sect_external_classic();
DROP PROCEDURE migrate_faith_sect_external_classic;

-- 字段新增后需调用 POST /api/faith-sects/relations/recalculate 回填历史关系
