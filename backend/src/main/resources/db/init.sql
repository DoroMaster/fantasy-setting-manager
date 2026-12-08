-- ============================================
-- 奇幻设定管理器 - 数据库初始化脚本
-- 执行方式: mysql -uroot -proot < init.sql
-- ============================================

CREATE DATABASE IF NOT EXISTS fantasy_world
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_faction (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '阵营ID',
    name              VARCHAR(100) NOT NULL                COMMENT '阵营名称',
    description       TEXT                                 COMMENT '阵营简介',
    -- 政体
    organization_form VARCHAR(500)                         COMMENT '组织形态',
    power_system      VARCHAR(500)                         COMMENT '权力制度',
    council_system    VARCHAR(500)                         COMMENT '议政制度',
    organization_form_id BIGINT                            COMMENT '引用的组织形态节点ID',
    power_system_id      BIGINT                            COMMENT '引用的权力制度节点ID',
    council_system_id    BIGINT                            COMMENT '引用的议政制度节点ID',
    official_culture_id  BIGINT                            COMMENT '官方文化ID（其文化特有价值观轴对该阵营开放）',
    -- 社会发展 · 五大社会理念
    destruction       INT          NOT NULL DEFAULT 0       COMMENT '毁灭',
    fusion            INT          NOT NULL DEFAULT 0       COMMENT '融合',
    `order`           INT          NOT NULL DEFAULT 0       COMMENT '秩序',
    reason            INT          NOT NULL DEFAULT 0       COMMENT '理性',
    nature            INT          NOT NULL DEFAULT 0       COMMENT '自然',
    -- 社会发展度 = 五项之和（由应用层计算，不落库）
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阵营表';

-- 示例阵营（可自由删除修改）
INSERT INTO t_faction (name, description, organization_form, power_system, council_system, destruction, fusion, `order`, reason, nature)
SELECT * FROM (
    SELECT
        '苍穹议会' AS name,
        '以秩序为基石的城邦联合体，坚信章程与理性可以驯服混沌。' AS description,
        '城邦联邦制，各城保留自治权' AS organization_form,
        '选举产生的执政官任期制' AS power_system,
        '元老院与市民议会两院制' AS council_system,
        1 AS destruction, 2 AS fusion, 9 AS `order`, 8 AS reason, 3 AS nature
    UNION ALL SELECT
        '赤焰教团',
        '在毁灭与重生的轮回中寻找真火的狂信者，认为万物必须焚尽方能净化。',
        '等级森严的教会体系',
        '大祭司神权统治',
        '燃烧圣所的十二主教团',
        10, 6, 2, 1, 0
    UNION ALL SELECT
        '森罗同盟',
        '隐于古老森林的德鲁伊与灵兽同盟，主张顺应自然、拒绝造物的傲慢。',
        '松散的氏族与林地公社',
        '长老与自然灵共同裁定',
        '月圆之夜的林间集会',
        2, 3, 1, 4, 10
    UNION ALL SELECT
        '星辉商会',
        '跨越大陆的贸易行会，以契约与计算为信仰，在融合中寻找新的秩序。',
        '跨国行会与股份制商会',
        '董事会与金银投票权',
        '股东大会与仲裁庭',
        0, 8, 5, 9, 2
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_faction);

-- ============================================
-- 政体节点表（三类共用，type 区分；pre_ids 为 JSON 数组，构成 DAG 边）
-- ============================================
CREATE TABLE IF NOT EXISTS t_polity_node (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '节点ID',
    type         VARCHAR(32)  NOT NULL                COMMENT '类型：ORGANIZATION_FORM/POWER_SYSTEM/COUNCIL_SYSTEM',
    name         VARCHAR(100) NOT NULL                COMMENT '名称',
    description  TEXT                                 COMMENT '说明',
    pre_ids      VARCHAR(500)                         COMMENT '前置节点ID列表(JSON数组)，形成发展路线',
    destruction  INT          NOT NULL DEFAULT 0       COMMENT '毁灭',
    fusion       INT          NOT NULL DEFAULT 0       COMMENT '融合',
    `order`      INT          NOT NULL DEFAULT 0       COMMENT '秩序',
    reason       INT          NOT NULL DEFAULT 0       COMMENT '理性',
    nature       INT          NOT NULL DEFAULT 0       COMMENT '自然',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='政体节点表(DAG)';

-- 示例 DAG 数据：组织形态 1-7，权力制度 8-13，议政制度 14-20
INSERT INTO t_polity_node (id, type, name, description, pre_ids, destruction, fusion, `order`, reason, nature)
SELECT * FROM (
    SELECT 1 AS id, 'ORGANIZATION_FORM' AS type, '氏族部落' AS name, '以血缘为纽带的小型共同体。' AS description, '[]' AS pre_ids, 1 AS destruction, 1 AS fusion, 1 AS `order`, 0 AS reason, 10 AS nature
    UNION ALL SELECT 2, 'ORGANIZATION_FORM', '城邦自治体', '城墙之内，公民以契约取代血统。', '[1]', 0, 3, 6, 5, 2
    UNION ALL SELECT 3, 'ORGANIZATION_FORM', '教会共同体', '信仰成为粘合剂，教义即律法。', '[1]', 4, 6, 4, 1, 1
    UNION ALL SELECT 4, 'ORGANIZATION_FORM', '封建领邦', '土地层层分封，誓约构筑金字塔。', '[1]', 2, 1, 8, 1, 4
    UNION ALL SELECT 5, 'ORGANIZATION_FORM', '城邦联邦', '若干城邦让渡部分主权结成议会。', '[2]', 0, 4, 9, 8, 2
    UNION ALL SELECT 6, 'ORGANIZATION_FORM', '跨地域行会', '商路成网，行会跨越国界。', '[2,4]', 0, 8, 5, 9, 1
    UNION ALL SELECT 7, 'ORGANIZATION_FORM', '神权帝国', '教会与王权合流。', '[3,4]', 7, 5, 8, 1, 0
    UNION ALL SELECT 8, 'POWER_SYSTEM', '武力统治', '谁的剑更长，谁说了算。', '[]', 8, 0, 3, 0, 1
    UNION ALL SELECT 9, 'POWER_SYSTEM', '血统世袭', '权力被写进家谱。', '[]', 2, 1, 7, 1, 5
    UNION ALL SELECT 10, 'POWER_SYSTEM', '神权统治', '统治者自称神的代言人。', '[8]', 6, 6, 6, 1, 0
    UNION ALL SELECT 11, 'POWER_SYSTEM', '选举执政', '选票授予有限的权力与期限。', '[9]', 0, 4, 6, 8, 1
    UNION ALL SELECT 12, 'POWER_SYSTEM', '财阀统治', '金银替代刀剑。', '[9,11]', 0, 8, 4, 9, 0
    UNION ALL SELECT 13, 'POWER_SYSTEM', '集权帝国', '所有权力汇于一点。', '[8,9]', 7, 2, 10, 3, 0
    UNION ALL SELECT 14, 'COUNCIL_SYSTEM', '部落集会', '篝火旁人人有席。', '[]', 1, 2, 2, 1, 9
    UNION ALL SELECT 15, 'COUNCIL_SYSTEM', '长老会议', '阅历等同于智慧。', '[14]', 1, 2, 6, 3, 6
    UNION ALL SELECT 16, 'COUNCIL_SYSTEM', '主教团议事', '十二主教共议神谕。', '[14]', 7, 6, 5, 1, 0
    UNION ALL SELECT 17, 'COUNCIL_SYSTEM', '元老院', '贵族与资深者的保守殿堂。', '[15]', 1, 2, 9, 6, 2
    UNION ALL SELECT 18, 'COUNCIL_SYSTEM', '市民议会', '新兴阶层的发声之席。', '[15,17]', 0, 5, 5, 8, 1
    UNION ALL SELECT 19, 'COUNCIL_SYSTEM', '两院制', '元老院与市民议会彼此制衡。', '[17,18]', 0, 4, 8, 8, 1
    UNION ALL SELECT 20, 'COUNCIL_SYSTEM', '股东大会与仲裁庭', '契约与仲裁构成最后秩序。', '[16,19]', 0, 8, 5, 10, 0
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_polity_node);

ALTER TABLE t_polity_node AUTO_INCREMENT = 21;
