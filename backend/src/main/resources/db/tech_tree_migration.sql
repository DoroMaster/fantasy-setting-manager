-- ============================================
-- 科技树模块迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < tech_tree_migration.sql
-- ============================================

USE fantasy_world;

-- 1. 科技节点表：pre_ids 构成 DAG；五项产出合计恒为 2 点；
--    min_*/max_* 为阵营有效理念的选择限制，NULL 表示不限。
CREATE TABLE IF NOT EXISTS t_tech_node (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '科技节点ID',
    name            VARCHAR(100) NOT NULL                COMMENT '科技名称',
    description     TEXT                                 COMMENT '科技说明',
    pre_ids         VARCHAR(500)                         COMMENT '前置科技ID列表(JSON数组)，构成DAG边',
    destruction     INT          NOT NULL DEFAULT 0       COMMENT '产出·毁灭',
    fusion          INT          NOT NULL DEFAULT 0       COMMENT '产出·融合',
    `order`         INT          NOT NULL DEFAULT 0       COMMENT '产出·秩序',
    reason          INT          NOT NULL DEFAULT 0       COMMENT '产出·理性',
    nature          INT          NOT NULL DEFAULT 0       COMMENT '产出·自然',
    min_destruction INT                   DEFAULT NULL    COMMENT '选择限制·毁灭下限',
    max_destruction INT                   DEFAULT NULL    COMMENT '选择限制·毁灭上限',
    min_fusion      INT                   DEFAULT NULL    COMMENT '选择限制·融合下限',
    max_fusion      INT                   DEFAULT NULL    COMMENT '选择限制·融合上限',
    min_order       INT                   DEFAULT NULL    COMMENT '选择限制·秩序下限',
    max_order       INT                   DEFAULT NULL    COMMENT '选择限制·秩序上限',
    min_reason      INT                   DEFAULT NULL    COMMENT '选择限制·理性下限',
    max_reason      INT                   DEFAULT NULL    COMMENT '选择限制·理性上限',
    min_nature      INT                   DEFAULT NULL    COMMENT '选择限制·自然下限',
    max_nature      INT                   DEFAULT NULL    COMMENT '选择限制·自然上限',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科技树节点表(DAG)';

-- 2. 阵营-科技关联表
CREATE TABLE IF NOT EXISTS t_faction_tech (
    faction_id BIGINT NOT NULL COMMENT '阵营ID',
    tech_id    BIGINT NOT NULL COMMENT '科技ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '研发时间',
    PRIMARY KEY (faction_id, tech_id),
    KEY idx_tech (tech_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阵营已研发科技关联表';

-- 3. 示例科技树（16 个节点，含分叉、汇聚与上下限限制）
--    每项产出的五项数值之和恒为 2；限制基于阵营「基础理念 + 已研发科技加成」。
INSERT INTO t_tech_node (
    id, name, description, pre_ids,
    destruction, fusion, `order`, reason, nature,
    min_destruction, max_destruction, min_fusion, max_fusion,
    min_order, max_order, min_reason, max_reason, min_nature, max_nature
)
SELECT * FROM (
    -- 第一层：起源技艺
    SELECT 1 AS id, '火种采集' AS name, '学会保存与传递火种，族群第一次不再畏惧黑夜。' AS description, '[]' AS pre_ids,
           0 AS destruction, 0 AS fusion, 0 AS `order`, 0 AS reason, 2 AS nature,
           NULL AS min_destruction, NULL AS max_destruction, NULL AS min_fusion, NULL AS max_fusion,
           NULL AS min_order, NULL AS max_order, NULL AS min_reason, NULL AS max_reason, NULL AS min_nature, NULL AS max_nature
    UNION ALL SELECT 2, '石制工具', '打磨石器，劳动的效率开始超越血肉的极限。', '[]', 0, 0, 0, 1, 1,
           NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT 3, '血祭仪式', '以献祭取悦不可名状者，毁灭被奉为神圣。', '[]', 2, 0, 0, 0, 0,
           2, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT 4, '图腾崇拜', '将自然灵刻上图腾，万物开始有了代言人。', '[]', 0, 1, 0, 0, 1,
           NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 3, NULL

    -- 第二层：生存技艺
    UNION ALL SELECT 5, '灌溉农业', '沟渠将河流驯服，定居从此有了根基。', '[1]', 0, 0, 0, 0, 2,
           NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 5, NULL
    UNION ALL SELECT 6, '冶炼术', '矿石在烈焰中屈服，金属成为新的骨骼。', '[2]', 0, 0, 0, 2, 0,
           NULL, NULL, NULL, NULL, NULL, NULL, 3, NULL, NULL, NULL
    UNION ALL SELECT 7, '战吼军礼', '战歌与鼓点把散兵铸成一支军队。', '[3]', 2, 0, 0, 0, 0,
           6, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT 8, '口传史诗', '吟游诗人口中的传说，让分散的部落共享同一段记忆。', '[4]', 0, 2, 0, 0, 0,
           NULL, NULL, 3, NULL, NULL, NULL, NULL, NULL, NULL, NULL

    -- 第三层：文明技艺（汇聚）
    UNION ALL SELECT 9, '城邦规划', '街道、水渠与城墙被画进同一张图纸。', '[5,6]', 0, 0, 2, 0, 0,
           NULL, NULL, NULL, NULL, 2, NULL, 5, NULL, NULL, NULL
    UNION ALL SELECT 10, '军团编制', '纪律与方阵让毁灭成为可计算的艺术；过度亲近自然会削弱这种冷酷。', '[7,6]', 1, 0, 1, 0, 0,
           8, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 5
    UNION ALL SELECT 11, '神秘学', '符号与仪轨被系统化，秘密成为可以传承的知识。', '[8,6]', 0, 1, 0, 1, 0,
           NULL, NULL, 5, NULL, NULL, NULL, 5, NULL, NULL, NULL
    UNION ALL SELECT 12, '德鲁伊结社', '守护者们在林地深处立誓，自然的意志终于有了组织。', '[5,4]', 0, 0, 0, 0, 2,
           NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 9, NULL

    -- 第四层：高阶技艺
    UNION ALL SELECT 13, '成文法典', '规则被刻在石板上，秩序不再取决于统治者的心情。', '[9]', 0, 0, 2, 0, 0,
           NULL, NULL, NULL, NULL, 6, NULL, 8, NULL, NULL, NULL
    UNION ALL SELECT 14, '攻城机械', '巨木与齿轮构成的怪物撕开城墙；它需要极端的毁灭倾向与对自然的冷漠。', '[10,11]', 1, 0, 0, 1, 0,
           10, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 5
    UNION ALL SELECT 15, '炼金术', '在坩埚中调和万物，融合与理性共同点亮真理。', '[11,12]', 0, 1, 1, 0, 0,
           NULL, NULL, 8, NULL, NULL, NULL, 9, NULL, NULL, NULL

    -- 第五层：传奇技艺
    UNION ALL SELECT 16, '生态魔法', '让整片森林随意志生长，唯有自然浸润极深者才能触及。', '[12]', 0, 0, 0, 0, 2,
           NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 12, NULL
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_tech_node);

ALTER TABLE t_tech_node AUTO_INCREMENT = 17;
