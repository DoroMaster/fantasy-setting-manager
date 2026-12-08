-- ----------------------------------------------------------------------------
-- 派系关系迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 新建 t_faith_sect_relation：记录任意两个派系之间的分歧度与外交关系。
-- 2. 关系无方向（sect_a_id < sect_b_id），两个派系看到的是同一份关系，备注与外交态度共享。
-- 3. 分歧度由后端按「从属信仰 40 + 认可经典 30 + 价值观 30」加权计算，
--    同信仰内独占的非本信仰经典另计异典分歧（首部 50，后续每部 +10，最高 70），
--    派系组织选项差异按 Jaccard 距离最高 10，合计截断到 0~100。
--    五项拆分字段一并落库，便于界面展示分歧来源。
-- 4. 正统派系对同信仰某派系发出的外交态度会全局修正该派系与同信仰其他派系的分歧度：
--    结盟 -40% / 友好 -30% / 容忍 -25% / 冷漠 0% / 敌对 +15% / 异端 +25%，双方叠加并截断到 ±50%；
--    修正前分歧落在 divergence_base，百分比落在 orthodox_modifier。
-- 5. attitude 取值：ALLIANCE(结盟) / FRIENDLY(友好) / TOLERATED(容忍) / INDIFFERENT(冷漠) / HOSTILE(敌对) / HERETICAL(异端)。
--    其中 HERETICAL 需「同一信仰 + 分歧度 >= 50」，正统派系可越过分歧门槛直接认定；分歧下降后自动降级。
-- ----------------------------------------------------------------------------

DROP PROCEDURE IF EXISTS migrate_faith_sect_relation;
DELIMITER $$
CREATE PROCEDURE migrate_faith_sect_relation()
BEGIN
    DECLARE table_count INT;
    DECLARE column_count INT;

    SELECT COUNT(*) INTO table_count
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_relation';

    IF table_count = 0 THEN
        CREATE TABLE t_faith_sect_relation (
            id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
            sect_a_id BIGINT NOT NULL COMMENT '派系A（较小ID）',
            sect_b_id BIGINT NOT NULL COMMENT '派系B（较大ID）',
            divergence INT NOT NULL DEFAULT 0 COMMENT '分歧度 0~100（含正统修正）',
            divergence_base INT NOT NULL DEFAULT 0 COMMENT '正统修正前的分歧度 0~100',
            orthodox_modifier INT NOT NULL DEFAULT 0 COMMENT '正统派系外交态度带来的全局百分比修正',
            divergence_faith INT NOT NULL DEFAULT 0 COMMENT '从属信仰造成的分歧（最高40）',
            divergence_classic INT NOT NULL DEFAULT 0 COMMENT '认可经典造成的分歧（最高30）',
            divergence_external INT NOT NULL DEFAULT 0 COMMENT '异典分歧（同信仰内独占的非本信仰经典，最高70）',
            divergence_doctrine INT NOT NULL DEFAULT 0 COMMENT '派系组织选项不同造成的分歧（最高10）',
            divergence_value INT NOT NULL DEFAULT 0 COMMENT '价值观造成的分歧（最高30）',
            attitude VARCHAR(32) NOT NULL DEFAULT 'INDIFFERENT' COMMENT '外交关系',
            note VARCHAR(500) DEFAULT NULL COMMENT '关系备注',
            created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
            updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
            PRIMARY KEY (id),
            UNIQUE KEY uk_faith_sect_relation (sect_a_id, sect_b_id),
            KEY idx_faith_sect_relation_b (sect_b_id)
        ) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '派系之间的关系：分歧度与外交态度';
    ELSE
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
        SELECT COUNT(*) INTO column_count
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_relation'
          AND COLUMN_NAME = 'divergence_faith';
        IF column_count = 0 THEN
            ALTER TABLE t_faith_sect_relation
                ADD COLUMN divergence_faith INT NOT NULL DEFAULT 0 COMMENT '从属信仰造成的分歧（最高40）' AFTER divergence;
        END IF;
        SELECT COUNT(*) INTO column_count
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_relation'
          AND COLUMN_NAME = 'divergence_classic';
        IF column_count = 0 THEN
            ALTER TABLE t_faith_sect_relation
                ADD COLUMN divergence_classic INT NOT NULL DEFAULT 0 COMMENT '认可经典造成的分歧（最高30）' AFTER divergence_faith;
        END IF;
        SELECT COUNT(*) INTO column_count
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_relation'
          AND COLUMN_NAME = 'divergence_external';
        IF column_count = 0 THEN
            ALTER TABLE t_faith_sect_relation
                ADD COLUMN divergence_external INT NOT NULL DEFAULT 0
                COMMENT '异典分歧（同信仰内独占的非本信仰经典，最高70）' AFTER divergence_classic;
        END IF;
        SELECT COUNT(*) INTO column_count
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_relation'
          AND COLUMN_NAME = 'divergence_doctrine';
        IF column_count = 0 THEN
            ALTER TABLE t_faith_sect_relation
                ADD COLUMN divergence_doctrine INT NOT NULL DEFAULT 0
                COMMENT '派系组织选项不同造成的分歧（最高10）' AFTER divergence_external;
        END IF;
        SELECT COUNT(*) INTO column_count
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect_relation'
          AND COLUMN_NAME = 'divergence_value';
        IF column_count = 0 THEN
            ALTER TABLE t_faith_sect_relation
                ADD COLUMN divergence_value INT NOT NULL DEFAULT 0 COMMENT '价值观造成的分歧（最高30）' AFTER divergence_doctrine;
        END IF;
    END IF;

    -- 清理历史脏数据：空 ID 与自环关系（正常入口由服务层保证 a < b）
    DELETE FROM t_faith_sect_relation
    WHERE sect_a_id IS NULL OR sect_b_id IS NULL OR sect_a_id = sect_b_id;
END$$
DELIMITER ;

CALL migrate_faith_sect_relation();
DROP PROCEDURE migrate_faith_sect_relation;

-- 供核对：SELECT COUNT(*) FROM t_faith_sect_relation;
