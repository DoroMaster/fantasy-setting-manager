-- ============================================
-- 政体编辑模块迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < polity_migration.sql
-- ============================================

USE fantasy_world;

-- 1. 阵营表增加三个政体节点引用 ID（兼容旧数据：旧数据仅有文本，ID 为 NULL）
ALTER TABLE t_faction
    ADD COLUMN organization_form_id BIGINT NULL COMMENT '引用的组织形态节点ID' AFTER council_system,
    ADD COLUMN power_system_id      BIGINT NULL COMMENT '引用的权力制度节点ID' AFTER organization_form_id,
    ADD COLUMN council_system_id    BIGINT NULL COMMENT '引用的议政制度节点ID' AFTER power_system_id;

-- 2. 政体节点表（三类共用，type 区分；pre_ids 为 JSON 数组，构成 DAG 边）
CREATE TABLE IF NOT EXISTS t_polity_node (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '节点ID',
    type         VARCHAR(32)  NOT NULL                COMMENT '类型：ORGANIZATION_FORM/POWER_SYSTEM/COUNCIL_SYSTEM',
    name         VARCHAR(100) NOT NULL                COMMENT '名称',
    description  TEXT                                 COMMENT '说明',
    pre_ids      VARCHAR(500)                         COMMENT '前置节点ID列表(JSON数组)，形成发展路线',
    -- 社会理念值（该形态所体现的理念倾向，-10~10；负数表示逆向倾向）
    destruction  INT          NOT NULL DEFAULT 0       COMMENT '毁灭（-10~10）',
    fusion       INT          NOT NULL DEFAULT 0       COMMENT '融合（-10~10）',
    `order`      INT          NOT NULL DEFAULT 0       COMMENT '秩序（-10~10）',
    reason       INT          NOT NULL DEFAULT 0       COMMENT '理性（-10~10）',
    nature       INT          NOT NULL DEFAULT 0       COMMENT '自然（-10~10）',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='政体节点表(DAG)';

-- 3. 示例 DAG 数据（含分叉与汇聚，便于观察发展路线）
--    节点 ID 按插入顺序从 1 递增：组织形态 1-7，权力制度 8-13，议政制度 14-20
INSERT INTO t_polity_node (id, type, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
SELECT * FROM (
    -- ---------- 组织形态 (1-7) ----------
    SELECT 1 AS id, 'ORGANIZATION_FORM' AS type, '氏族部落' AS name, '以血缘为纽带的小型共同体，一切始于篝火旁的传说。' AS description, '[]' AS pre_ids, 1 AS destruction, 1 AS fusion, 1 AS `order`, 0 AS reason, 10 AS nature
    UNION ALL SELECT 2, 'ORGANIZATION_FORM', '城邦自治体', '城墙之内，公民们第一次以契约取代血统。', '[1]', 0, 3, 6, 5, 2
    UNION ALL SELECT 3, 'ORGANIZATION_FORM', '教会共同体', '信仰成为粘合剂，教义即律法。', '[1]', 4, 6, 4, 1, 1
    UNION ALL SELECT 4, 'ORGANIZATION_FORM', '封建领邦', '土地被层层分封，誓约构筑起金字塔。', '[1]', 2, 1, 8, 1, 4
    UNION ALL SELECT 5, 'ORGANIZATION_FORM', '城邦联邦', '若干城邦让渡部分主权，结成共同的议会。', '[2]', 0, 4, 9, 8, 2
    UNION ALL SELECT 6, 'ORGANIZATION_FORM', '跨地域行会', '商路编织成网，行会跨越国界互通有无。', '[2,4]', 0, 8, 5, 9, 1
    UNION ALL SELECT 7, 'ORGANIZATION_FORM', '神权帝国', '教会与王权合流，以圣火之名统治万民。', '[3,4]', 7, 5, 8, 1, 0

    -- ---------- 权力制度 (8-13) ----------
    UNION ALL SELECT 8,  'POWER_SYSTEM', '武力统治', '最古老的道理：谁的剑更长，谁说了算。', '[]', 8, 0, 3, 0, 1
    UNION ALL SELECT 9,  'POWER_SYSTEM', '血统世袭', '权力被写进家谱，王冠在摇篮中已注定。', '[]', 2, 1, 7, 1, 5
    UNION ALL SELECT 10, 'POWER_SYSTEM', '神权统治', '统治者自称神在人间的代言人。', '[8]', 6, 6, 6, 1, 0
    UNION ALL SELECT 11, 'POWER_SYSTEM', '选举执政', '公民以选票授予有限的权力与期限。', '[9]', 0, 4, 6, 8, 1
    UNION ALL SELECT 12, 'POWER_SYSTEM', '财阀统治', '金银替代刀剑，董事会成为新的王座。', '[9,11]', 0, 8, 4, 9, 0
    UNION ALL SELECT 13, 'POWER_SYSTEM', '集权帝国', '所有权力汇于一点，效率与压迫同源而生。', '[8,9]', 7, 2, 10, 3, 0

    -- ---------- 议政制度 (14-20) ----------
    UNION ALL SELECT 14, 'COUNCIL_SYSTEM', '部落集会', '篝火旁，每个成年人都有一席之地。', '[]', 1, 2, 2, 1, 9
    UNION ALL SELECT 15, 'COUNCIL_SYSTEM', '长老会议', '阅历似乎天然等同于智慧。', '[14]', 1, 2, 6, 3, 6
    UNION ALL SELECT 16, 'COUNCIL_SYSTEM', '主教团议事', '燃烧圣所的十二主教共议神谕。', '[14]', 7, 6, 5, 1, 0
    UNION ALL SELECT 17, 'COUNCIL_SYSTEM', '元老院', '贵族与资深者组成的保守殿堂。', '[15]', 1, 2, 9, 6, 2
    UNION ALL SELECT 18, 'COUNCIL_SYSTEM', '市民议会', '新兴阶层争取到的发声之席。', '[15,17]', 0, 5, 5, 8, 1
    UNION ALL SELECT 19, 'COUNCIL_SYSTEM', '两院制', '元老院与市民议会彼此制衡。', '[17,18]', 0, 4, 8, 8, 1
    UNION ALL SELECT 20, 'COUNCIL_SYSTEM', '股东大会与仲裁庭', '契约与仲裁构成最后的秩序。', '[16,19]', 0, 8, 5, 10, 0
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_polity_node);

-- 显式指定 ID 后，重置自增计数器，避免后续新增节点与示例 ID 冲突
ALTER TABLE t_polity_node AUTO_INCREMENT = 21;
