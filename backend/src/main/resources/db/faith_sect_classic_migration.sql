-- ----------------------------------------------------------------------------
-- 派系认可经典迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 新建 t_faith_sect_classic_link：派系可独立认可经典，与信仰经典互不联动。
-- 2. 已有派系首次执行时，按所属信仰的经典清单回填（默认与父级相同）；
--    重复执行不会覆盖派系此后的独立编辑。
-- 3. 经典可从全局经典库任意选择，不要求信仰已经收录。
-- ----------------------------------------------------------------------------

DROP PROCEDURE IF EXISTS migrate_faith_sect_classic;
DELIMITER $$
CREATE PROCEDURE migrate_faith_sect_classic()
BEGIN
    DECLARE table_count INT;

    SELECT COUNT(*) INTO table_count
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_classic_link';

    IF table_count = 0 THEN
        CREATE TABLE t_faith_sect_classic_link (
            id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
            sect_id BIGINT NOT NULL COMMENT '派系ID',
            classic_id BIGINT NOT NULL COMMENT '全局经典库ID（可与信仰经典不同）',
            sort_order INT NOT NULL DEFAULT 0 COMMENT '派系内展示顺序',
            created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
            PRIMARY KEY (id),
            UNIQUE KEY uk_faith_sect_classic (sect_id, classic_id),
            KEY idx_faith_sect_classic_classic (classic_id)
        ) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '派系认可经典（默认继承信仰经典，可独立编辑）';
    END IF;

    -- 仅为尚未建立任何认可经典的派系回填父信仰经典，保留用户此后的独立修改
    INSERT INTO t_faith_sect_classic_link (sect_id, classic_id, sort_order)
    SELECT s.id, l.classic_id, COALESCE(l.sort_order, 0)
    FROM t_faith_sect s
    JOIN t_faith_classic_link l ON l.faith_id = s.faith_id
    WHERE NOT EXISTS (
        SELECT 1 FROM t_faith_sect_classic_link existing WHERE existing.sect_id = s.id
    )
    AND NOT EXISTS (
        SELECT 1 FROM t_faith_sect_classic_link dup
        WHERE dup.sect_id = s.id AND dup.classic_id = l.classic_id
    );
END$$
DELIMITER ;

CALL migrate_faith_sect_classic();
DROP PROCEDURE migrate_faith_sect_classic;

-- 供核对：SELECT sect_id, COUNT(*) FROM t_faith_sect_classic_link GROUP BY sect_id;
