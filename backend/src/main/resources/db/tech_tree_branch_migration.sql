-- ----------------------------------------------------------------------------
-- 科技树标签卡迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 新建 t_tech_tree 标签卡表：每个标签卡是一张独立的 DAG 画布（如战争、探索）。
-- 2. t_tech_node 增加 tree_id 归属列；历史 16 个节点归入默认标签卡。
-- 3. 预置「基础科技」（承接历史节点）与「战争」「探索」两张空标签卡作演示。
-- 4. 前置科技限定同一标签卡内，避免跨树连线；研发校验仍按全量科技结算。
-- ----------------------------------------------------------------------------

USE fantasy_world;

DROP PROCEDURE IF EXISTS migrate_tech_tree_branch;
DELIMITER $$
CREATE PROCEDURE migrate_tech_tree_branch()
BEGIN
    DECLARE col_count INT;

    -- 1. 标签卡表
    SELECT COUNT(*) INTO col_count
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_tech_tree';
    IF col_count = 0 THEN
        CREATE TABLE t_tech_tree (
            id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '科技树标签卡ID',
            name        VARCHAR(100) NOT NULL                COMMENT '标签卡名称',
            description TEXT                                 COMMENT '标签卡说明',
            color       VARCHAR(32)  NOT NULL DEFAULT '#d8b45a' COMMENT '标签卡主题色',
            sort_order  INT          NOT NULL DEFAULT 0       COMMENT '展示顺序',
            created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
            updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
            PRIMARY KEY (id),
            UNIQUE KEY uk_tech_tree_name (name)
        ) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 AUTO_INCREMENT = 4 COMMENT = '科技树标签卡(每卡一张独立DAG)';
    END IF;

    -- 2. 节点表增加 tree_id 归属列
    SELECT COUNT(*) INTO col_count FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_tech_node' AND COLUMN_NAME = 'tree_id';
    IF col_count = 0 THEN
        ALTER TABLE t_tech_node ADD COLUMN tree_id BIGINT NOT NULL DEFAULT 0 COMMENT '所属科技树标签卡ID' AFTER id;
    END IF;

    -- 3. 预置标签卡：默认树承接历史节点，另附两张空树作演示
    INSERT INTO t_tech_tree (id, name, description, color, sort_order)
    SELECT 1, '基础科技', '文明起源与早期发展的通用技艺。', '#d8b45a', 0
    WHERE NOT EXISTS (SELECT 1 FROM t_tech_tree WHERE id = 1);

    INSERT INTO t_tech_tree (name, description, color, sort_order)
    SELECT '战争', '征服、军械与战术的演化路线。', '#e5484d', 1
    WHERE NOT EXISTS (SELECT 1 FROM t_tech_tree WHERE name = '战争');

    INSERT INTO t_tech_tree (name, description, color, sort_order)
    SELECT '探索', '远航、观测与未知领域的开拓路线。', '#3b82f6', 2
    WHERE NOT EXISTS (SELECT 1 FROM t_tech_tree WHERE name = '探索');

    -- 4. 历史节点回填到默认标签卡
    UPDATE t_tech_node SET tree_id = 1 WHERE tree_id IS NULL OR tree_id = 0;

    -- 5. 归属列索引
    SELECT COUNT(*) INTO col_count FROM information_schema.statistics
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_tech_node' AND INDEX_NAME = 'idx_tech_node_tree';
    IF col_count = 0 THEN
        ALTER TABLE t_tech_node ADD KEY idx_tech_node_tree (tree_id);
    END IF;
END$$
DELIMITER ;

CALL migrate_tech_tree_branch();
DROP PROCEDURE migrate_tech_tree_branch;

-- 供核对：SELECT id,name,color FROM t_tech_tree; SELECT tree_id,COUNT(*) FROM t_tech_node GROUP BY tree_id;
