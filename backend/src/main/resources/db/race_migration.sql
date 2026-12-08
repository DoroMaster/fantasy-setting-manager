-- ============================================
-- 种族模块迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < race_migration.sql
--
-- 规则：
--   1. 种族（t_race）通过 parent_id 表达「主种族 -> 亚种」关系，parent_id 为空表示主种族。
--   2. 种族特性（t_race_trait）平铺五大社会理念增减，取值 -10 ~ 10，不强制合计为 0。
--   3. 种族与特性为多对多（t_race_trait_link）；创建/更新亚种时，其特性必须至少保留一个主种族特性。
--   4. 特性互斥（t_race_trait_exclusive）双向存储：A 互斥 B 时写入 (A,B) 与 (B,A) 两行，同一种族不可同时拥有互斥特性。
--   5. 本脚本幂等：建表 IF NOT EXISTS；种子数据 WHERE NOT EXISTS，可重复执行。
-- ============================================

USE fantasy_world;

-- 1. 种族表
CREATE TABLE IF NOT EXISTS t_race (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '种族ID',
    name         VARCHAR(100) NOT NULL                COMMENT '种族名称',
    description  TEXT                                 COMMENT '种族描述',
    parent_id    BIGINT                DEFAULT NULL    COMMENT '主种族ID（亚种指向主种族），NULL 表示主种族',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_race_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='种族表';

-- 2. 种族特性表
CREATE TABLE IF NOT EXISTS t_race_trait (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '种族特性ID',
    name         VARCHAR(100) NOT NULL                COMMENT '特性名称',
    type         VARCHAR(32)  NOT NULL DEFAULT 'ENVIRONMENT' COMMENT '特性类型：ENVIRONMENT环境适应/TOLERANCE身体耐受/MOTION行动机能/COGNITION认知机能/PHYSIOLOGY生理异能/ARCANE魔力亲和',
    description  TEXT                                 COMMENT '特性描述',
    destruction  INT          NOT NULL DEFAULT 0       COMMENT '产生理念·毁灭（-10~10）',
    fusion       INT          NOT NULL DEFAULT 0       COMMENT '产生理念·融合（-10~10）',
    `order`      INT          NOT NULL DEFAULT 0       COMMENT '产生理念·秩序（SQL保留字，转义）',
    reason       INT          NOT NULL DEFAULT 0       COMMENT '产生理念·理性（-10~10）',
    nature       INT          NOT NULL DEFAULT 0       COMMENT '产生理念·自然（-10~10）',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_race_trait_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='种族特性表';

-- 3. 种族-特性关联表（多对多）
CREATE TABLE IF NOT EXISTS t_race_trait_link (
    race_id    BIGINT NOT NULL COMMENT '种族ID',
    trait_id   BIGINT NOT NULL COMMENT '特性ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '关联时间',
    PRIMARY KEY (race_id, trait_id),
    KEY idx_rtl_trait (trait_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='种族-特性关联表';

-- 4. 特性互斥关联表（双向存储）
CREATE TABLE IF NOT EXISTS t_race_trait_exclusive (
    trait_id            BIGINT NOT NULL COMMENT '特性ID',
    exclusive_trait_id  BIGINT NOT NULL COMMENT '与之互斥的特性ID',
    PRIMARY KEY (trait_id, exclusive_trait_id),
    KEY idx_rte_exclusive (exclusive_trait_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='种族特性互斥关联表（双向）';

-- ============================================
-- 种子数据：8 个特性
-- ============================================
INSERT INTO t_race_trait (id, name, type, description, destruction, fusion, `order`, reason, nature)
SELECT * FROM (
    SELECT 1 AS id, '长寿' AS name, 'PHYSIOLOGY' AS type, '寿命远超其他种族，对时间与因果有更深的体悟。' AS description, 0 AS destruction, 0 AS fusion, 1 AS `order`, 2 AS reason, 2 AS nature
    UNION ALL SELECT 2, '敏锐感官', 'COGNITION', '视觉、听觉与嗅觉极佳，擅长察觉环境中的细微变化。', 0, 0, 0, 1, 2
    UNION ALL SELECT 3, '坚韧体魄', 'TOLERANCE', '身体坚韧，对创伤、疲劳与恶劣环境有更强耐受力。', 1, 0, 3, 0, 0
    UNION ALL SELECT 4, '炼金天赋', 'ARCANE', '对物质转化与配方有天生直觉，崇尚理性与实验。', 0, 0, 0, 3, 0
    UNION ALL SELECT 5, '夜视', 'ENVIRONMENT', '能在无光环境中视物，适应洞穴与暗夜。', 0, 0, 0, 0, 1
    UNION ALL SELECT 6, '血怒', 'PHYSIOLOGY', '战斗时陷入狂暴，破坏力惊人但难以维持秩序。', 3, 0, -1, 0, 1
    UNION ALL SELECT 7, '穴居适应', 'ENVIRONMENT', '生理上适应低光照与狭窄地下空间，并非社群习俗。', 0, 0, 1, 0, 2
    UNION ALL SELECT 8, '法术亲和', 'ARCANE', '天生与魔力共鸣，容易掌握奥术与融合之法。', 0, 2, 0, 2, 0
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_race_trait);

-- 特性互斥（双向）：血怒 ↔ 坚毅意志、血怒 ↔ 法术亲和
INSERT INTO t_race_trait_exclusive (trait_id, exclusive_trait_id)
SELECT * FROM (
    SELECT 6 AS trait_id, 3 AS exclusive_trait_id
    UNION ALL SELECT 3, 6
    UNION ALL SELECT 6, 8
    UNION ALL SELECT 8, 6
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_race_trait_exclusive);

-- ============================================
-- 种子数据：5 个种族（含 2 个亚种）
-- ============================================
INSERT INTO t_race (id, name, description, parent_id)
SELECT * FROM (
    SELECT 1 AS id, '人类' AS name, '适应力极强的年轻种族，善于学习与组织。' AS description, NULL AS parent_id
    UNION ALL SELECT 2, '精灵', '与自然和魔力亲近的古老种族，长寿而敏锐。', NULL
    UNION ALL SELECT 3, '矮人', '坚韧的山地与洞穴居民，以工艺和纪律著称。', NULL
    UNION ALL SELECT 4, '高等精灵', '精灵中精研魔法与理性的一支，保留精灵的长寿、敏锐与法术亲和。', 2
    UNION ALL SELECT 5, '暗精灵', '迁入地底、适应黑暗的精灵分支，保留精灵的长寿。', 2
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_race);

-- 种族-特性关联
INSERT INTO t_race_trait_link (race_id, trait_id)
SELECT * FROM (
    SELECT 1 AS race_id, 3 AS trait_id
    UNION ALL SELECT 1, 4
    UNION ALL SELECT 2, 1
    UNION ALL SELECT 2, 2
    UNION ALL SELECT 2, 8
    UNION ALL SELECT 3, 3
    UNION ALL SELECT 3, 7
    UNION ALL SELECT 4, 1
    UNION ALL SELECT 4, 2
    UNION ALL SELECT 4, 8
    UNION ALL SELECT 5, 1
    UNION ALL SELECT 5, 5
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_race_trait_link);

ALTER TABLE t_race AUTO_INCREMENT = 6;
ALTER TABLE t_race_trait AUTO_INCREMENT = 9;
