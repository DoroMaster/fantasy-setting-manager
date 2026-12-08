-- ----------------------------------------------------------------------------
-- 社会理念科技组迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 删除「基础科技」标签卡下原有的 16 个旧节点，并清理阵营研发引用与前置边。
--    只按旧节点名称判重，用户之后新增到基础科技的节点不会被误删。
-- 2. 新建 20 张科技标签卡：五项单一理念各 2 组，十种两两组合各 1 组。
-- 3. 每组生成一棵深度为 4 的 DAG：1 → 2 → 3 → 4 共 10 个节点，
--    高层节点可同时依赖上一层与跨层节点；产出恒为 2 点，且全部同卡、无环。
-- 4. 已存在的标签卡不重建；已有节点的标签卡不会再生成节点，避免覆盖用户编辑。
-- 5. 本脚本生成的通用占位名节点由 tech_tree_ideology_branch_migration.sql 原地升级为具体科技名与主干/分支结构。
-- 前置：tech_tree_migration.sql、tech_tree_branch_migration.sql。
-- ----------------------------------------------------------------------------

USE fantasy_world;

DROP TEMPORARY TABLE IF EXISTS tmp_ideology_tech_group;
CREATE TEMPORARY TABLE tmp_ideology_tech_group (
    sort_order  INT NOT NULL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    color       VARCHAR(32) NOT NULL,
    e1          VARCHAR(20) NOT NULL,
    e2          VARCHAR(20) NULL
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- name 为标签卡短名，节点名亦使用该短名，不再带社会理念前缀。
INSERT INTO tmp_ideology_tech_group (sort_order, name, description, color, e1, e2) VALUES
(3,  '征伐', '毁灭理念科技组：征伐路线，四层 DAG，产出专注毁灭。', '#e5484d', 'DESTRUCTION', NULL),
(4,  '熔铸', '毁灭理念科技组：熔铸路线，四层 DAG，产出专注毁灭。', '#e5484d', 'DESTRUCTION', NULL),
(5,  '融汇', '融合理念科技组：融汇路线，四层 DAG，产出专注融合。', '#000000', 'FUSION', NULL),
(6,  '同化', '融合理念科技组：同化路线，四层 DAG，产出专注融合。', '#000000', 'FUSION', NULL),
(7,  '律令', '秩序理念科技组：律令路线，四层 DAG，产出专注秩序。', '#ffffff', 'ORDER', NULL),
(8,  '营造', '秩序理念科技组：营造路线，四层 DAG，产出专注秩序。', '#ffffff', 'ORDER', NULL),
(9,  '研析', '理性理念科技组：研析路线，四层 DAG，产出专注理性。', '#3b82f6', 'REASON', NULL),
(10, '机巧', '理性理念科技组：机巧路线，四层 DAG，产出专注理性。', '#3b82f6', 'REASON', NULL),
(11, '农事', '自然理念科技组：农事路线，四层 DAG，产出专注自然。', '#22c55e', 'NATURE', NULL),
(12, '医术', '自然理念科技组：医术路线，四层 DAG，产出专注自然。', '#22c55e', 'NATURE', NULL),
(13, '狂热', '毁灭与融合组合科技组：四层 DAG，节点产出在两种理念间均分。', '#e5484d', 'DESTRUCTION', 'FUSION'),
(14, '礼法', '融合与秩序组合科技组：四层 DAG，节点产出在两种理念间均分。', '#000000', 'FUSION', 'ORDER'),
(15, '清明', '秩序与理性组合科技组：四层 DAG，节点产出在两种理念间均分。', '#ffffff', 'ORDER', 'REASON'),
(16, '和谐', '理性与自然组合科技组：四层 DAG，节点产出在两种理念间均分。', '#3b82f6', 'REASON', 'NATURE'),
(17, '野性', '自然与毁灭组合科技组：四层 DAG，节点产出在两种理念间均分。', '#22c55e', 'NATURE', 'DESTRUCTION'),
(18, '铁律', '毁灭与秩序组合科技组：四层 DAG，节点产出在两种理念间均分。', '#e5484d', 'DESTRUCTION', 'ORDER'),
(19, '会通', '融合与理性组合科技组：四层 DAG，节点产出在两种理念间均分。', '#000000', 'FUSION', 'REASON'),
(20, '循常', '秩序与自然组合科技组：四层 DAG，节点产出在两种理念间均分。', '#ffffff', 'ORDER', 'NATURE'),
(21, '锐断', '理性与毁灭组合科技组：四层 DAG，节点产出在两种理念间均分。', '#3b82f6', 'REASON', 'DESTRUCTION'),
(22, '共生', '自然与融合组合科技组：四层 DAG，节点产出在两种理念间均分。', '#22c55e', 'NATURE', 'FUSION');

-- 1. 清理基础科技的旧节点（只按历史名称匹配） ---------------------------------
DROP TEMPORARY TABLE IF EXISTS tmp_legacy_tech_id;
CREATE TEMPORARY TABLE tmp_legacy_tech_id (id BIGINT NOT NULL PRIMARY KEY)
    DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
INSERT INTO tmp_legacy_tech_id (id)
SELECT id FROM t_tech_node
WHERE name IN ('火种采集','石制工具','血祭仪式','图腾崇拜','灌溉农业','冶炼术','战吼军礼','口传史诗',
               '城邦规划','军团编制','神秘学','德鲁伊结社','成文法典','攻城机械','炼金术','生态魔法');

DELETE ft FROM t_faction_tech ft
JOIN tmp_legacy_tech_id d ON d.id = ft.tech_id;

UPDATE t_tech_node n
JOIN tmp_legacy_tech_id d
  ON FIND_IN_SET(d.id, REPLACE(REPLACE(COALESCE(n.pre_ids, '[]'), '[', ''), ']', '')) > 0
SET n.pre_ids = '[]';

DELETE n FROM t_tech_node n
JOIN tmp_legacy_tech_id d ON d.id = n.id;

-- 2. 新建 20 张科技标签卡 ------------------------------------------------------
INSERT INTO t_tech_tree (name, description, color, sort_order)
SELECT s.name, s.description, s.color, s.sort_order
FROM tmp_ideology_tech_group s
WHERE NOT EXISTS (SELECT 1 FROM t_tech_tree t WHERE t.name = s.name);

-- 3. 为每张卡生成深度 4 的 DAG -------------------------------------------------
DROP TEMPORARY TABLE IF EXISTS tmp_ideology_node_map;
CREATE TEMPORARY TABLE tmp_ideology_node_map (
    tree_name VARCHAR(100) NOT NULL,
    node_key  VARCHAR(20) NOT NULL,
    node_id   BIGINT NOT NULL,
    PRIMARY KEY (tree_name, node_key)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

DROP PROCEDURE IF EXISTS seed_ideology_tech_trees;
DELIMITER $$
CREATE PROCEDURE seed_ideology_tech_trees()
BEGIN
    DECLARE done INT DEFAULT 0;
    DECLARE v_name VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
    DECLARE v_desc TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
    DECLARE v_color VARCHAR(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
    DECLARE v_sort INT;
    DECLARE v_e1 VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
    DECLARE v_e2 VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
    DECLARE v_tree BIGINT;
    DECLARE v_node BIGINT;
    DECLARE v_pre1 BIGINT;
    DECLARE v_pre2 BIGINT;
    DECLARE v_pre VARCHAR(500);
    DECLARE v_d INT DEFAULT 0;
    DECLARE v_f INT DEFAULT 0;
    DECLARE v_o INT DEFAULT 0;
    DECLARE v_r INT DEFAULT 0;
    DECLARE v_n INT DEFAULT 0;
    DECLARE v_count INT;
    DECLARE cur CURSOR FOR
        SELECT name, description, color, sort_order, e1, e2
        FROM tmp_ideology_tech_group ORDER BY sort_order;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = 1;

    OPEN cur;
    read_loop: LOOP
        FETCH cur INTO v_name, v_desc, v_color, v_sort, v_e1, v_e2;
        IF done = 1 THEN LEAVE read_loop; END IF;

        SELECT id INTO v_tree FROM t_tech_tree WHERE name = v_name;
        SELECT COUNT(*) INTO v_count FROM t_tech_node WHERE tree_id = v_tree;
        IF v_count = 0 THEN
            DELETE FROM tmp_ideology_node_map;

            SET v_d = 0; SET v_f = 0; SET v_o = 0; SET v_r = 0; SET v_n = 0;
            IF v_e1 = 'DESTRUCTION' THEN SET v_d = 1; ELSEIF v_e1 = 'FUSION' THEN SET v_f = 1;
            ELSEIF v_e1 = 'ORDER' THEN SET v_o = 1; ELSEIF v_e1 = 'REASON' THEN SET v_r = 1;
            ELSEIF v_e1 = 'NATURE' THEN SET v_n = 1; END IF;
            IF v_e2 IS NULL THEN
                IF v_e1 = 'DESTRUCTION' THEN SET v_d = v_d + 1; ELSEIF v_e1 = 'FUSION' THEN SET v_f = v_f + 1;
                ELSEIF v_e1 = 'ORDER' THEN SET v_o = v_o + 1; ELSEIF v_e1 = 'REASON' THEN SET v_r = v_r + 1;
                ELSEIF v_e1 = 'NATURE' THEN SET v_n = v_n + 1; END IF;
            ELSE
                IF v_e2 = 'DESTRUCTION' THEN SET v_d = v_d + 1; ELSEIF v_e2 = 'FUSION' THEN SET v_f = v_f + 1;
                ELSEIF v_e2 = 'ORDER' THEN SET v_o = v_o + 1; ELSEIF v_e2 = 'REASON' THEN SET v_r = v_r + 1;
                ELSEIF v_e2 = 'NATURE' THEN SET v_n = v_n + 1; END IF;
            END IF;

            -- 第 1 层：根节点
            INSERT INTO t_tech_node (tree_id, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
            VALUES (v_tree, '启蒙', '第一层：基础认知。', '[]', v_d, v_f, v_o, v_r, v_n);
            INSERT INTO tmp_ideology_node_map (tree_name, node_key, node_id) VALUES (v_name, 'L1-1', LAST_INSERT_ID());

            -- 第 2 层：两个分支
            SET v_pre1 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L1-1');
            SET v_pre = CONCAT('[', v_pre1, ']');
            INSERT INTO t_tech_node (tree_id, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
            VALUES (v_tree, '研习', '第二层：研习路径。', v_pre, v_d, v_f, v_o, v_r, v_n);
            INSERT INTO tmp_ideology_node_map (tree_name, node_key, node_id) VALUES (v_name, 'L2-1', LAST_INSERT_ID());
            INSERT INTO t_tech_node (tree_id, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
            VALUES (v_tree, '实践', '第二层：实践路径。', v_pre, v_d, v_f, v_o, v_r, v_n);
            INSERT INTO tmp_ideology_node_map (tree_name, node_key, node_id) VALUES (v_name, 'L2-2', LAST_INSERT_ID());

            -- 第 3 层：三个节点，第三个节点汇合两条分支
            SET v_pre1 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L2-1');
            SET v_pre2 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L2-2');
            INSERT INTO t_tech_node (tree_id, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
            VALUES (v_tree, '专精一', '第三层：研习专精。', CONCAT('[', v_pre1, ']'), v_d, v_f, v_o, v_r, v_n);
            INSERT INTO tmp_ideology_node_map (tree_name, node_key, node_id) VALUES (v_name, 'L3-1', LAST_INSERT_ID());
            INSERT INTO t_tech_node (tree_id, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
            VALUES (v_tree, '专精二', '第三层：实践专精。', CONCAT('[', v_pre2, ']'), v_d, v_f, v_o, v_r, v_n);
            INSERT INTO tmp_ideology_node_map (tree_name, node_key, node_id) VALUES (v_name, 'L3-2', LAST_INSERT_ID());
            INSERT INTO t_tech_node (tree_id, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
            VALUES (v_tree, '专精三', '第三层：双径汇流。', CONCAT('[', v_pre1, ',', v_pre2, ']'), v_d, v_f, v_o, v_r, v_n);
            INSERT INTO tmp_ideology_node_map (tree_name, node_key, node_id) VALUES (v_name, 'L3-3', LAST_INSERT_ID());

            -- 第 4 层：四个节点，各依赖一个第三层节点与一个第二层节点
            SET v_pre1 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L3-1');
            SET v_pre2 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L2-1');
            INSERT INTO t_tech_node (tree_id, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
            VALUES (v_tree, '精通一', '第四层：研习精通。', CONCAT('[', v_pre1, ',', v_pre2, ']'), v_d, v_f, v_o, v_r, v_n);
            INSERT INTO tmp_ideology_node_map (tree_name, node_key, node_id) VALUES (v_name, 'L4-1', LAST_INSERT_ID());

            SET v_pre1 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L3-2');
            SET v_pre2 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L2-2');
            INSERT INTO t_tech_node (tree_id, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
            VALUES (v_tree, '精通二', '第四层：实践精通。', CONCAT('[', v_pre1, ',', v_pre2, ']'), v_d, v_f, v_o, v_r, v_n);
            INSERT INTO tmp_ideology_node_map (tree_name, node_key, node_id) VALUES (v_name, 'L4-2', LAST_INSERT_ID());

            SET v_pre1 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L3-3');
            SET v_pre2 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L2-1');
            INSERT INTO t_tech_node (tree_id, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
            VALUES (v_tree, '精通三', '第四层：汇流精通。', CONCAT('[', v_pre1, ',', v_pre2, ']'), v_d, v_f, v_o, v_r, v_n);
            INSERT INTO tmp_ideology_node_map (tree_name, node_key, node_id) VALUES (v_name, 'L4-3', LAST_INSERT_ID());

            SET v_pre1 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L3-3');
            SET v_pre2 = (SELECT node_id FROM tmp_ideology_node_map WHERE tree_name = v_name AND node_key = 'L2-2');
            INSERT INTO t_tech_node (tree_id, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
            VALUES (v_tree, '精通四', '第四层：双径精通。', CONCAT('[', v_pre1, ',', v_pre2, ']'), v_d, v_f, v_o, v_r, v_n);
            INSERT INTO tmp_ideology_node_map (tree_name, node_key, node_id) VALUES (v_name, 'L4-4', LAST_INSERT_ID());
        END IF;
    END LOOP;
    CLOSE cur;
END$$
DELIMITER ;

CALL seed_ideology_tech_trees();
DROP PROCEDURE IF EXISTS seed_ideology_tech_trees;

-- 供核对：
-- SELECT t.name, COUNT(n.id) FROM t_tech_tree t LEFT JOIN t_tech_node n ON n.tree_id=t.id GROUP BY t.id;
-- SELECT COUNT(*) FROM t_tech_node;
