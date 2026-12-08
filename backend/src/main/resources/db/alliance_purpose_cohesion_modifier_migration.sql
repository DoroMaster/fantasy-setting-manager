-- ----------------------------------------------------------------------------
-- 联盟目的对非自定义团结度条目的百分比影响迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 每个目的可对六项非自定义团结度条目分别设置百分比增减（-50~50）。
-- 2. 一个联盟采用多个目的时，同一条目上的百分比先相加，再一次性作用于基础分。
-- 3. 首次执行按原硬编码修正折算为同数值百分比（10 点 -> 10%），复跑不覆盖用户编辑。
-- ----------------------------------------------------------------------------

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_alliance_purpose_cohesion_modifier (
    id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    purpose_id        BIGINT      NOT NULL COMMENT '联盟目的ID',
    cohesion_item_code VARCHAR(40) NOT NULL COMMENT '非自定义团结度条目代号',
    percentage        INT         NOT NULL DEFAULT 0 COMMENT '百分比增减，-50~50；多目的先相加',
    created_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_purpose_cohesion_modifier (purpose_id, cohesion_item_code),
    KEY idx_purpose_cohesion_modifier_item (cohesion_item_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='联盟目的对团结度条目的百分比影响';

INSERT INTO t_alliance_purpose_cohesion_modifier (purpose_id, cohesion_item_code, percentage)
SELECT p.id, seed.cohesion_item_code, seed.percentage
FROM (
    SELECT 'TRADE_UNION' AS purpose_code, 'CULTURE' AS cohesion_item_code, 10 AS percentage
    UNION ALL SELECT 'TRADE_UNION', 'SCALE', 10
    UNION ALL SELECT 'SACRED_COVENANT', 'CULTURE', 10
    UNION ALL SELECT 'SACRED_COVENANT', 'FAITH', 20
    UNION ALL SELECT 'RESEARCH_COOP', 'RACE', 10
    UNION ALL SELECT 'RESEARCH_COOP', 'IDEOLOGY', 15
    UNION ALL SELECT 'MILITARY_PACT', 'IDEOLOGY', 10
    UNION ALL SELECT 'MILITARY_PACT', 'DIPLOMACY', 20
    UNION ALL SELECT 'SUPREME_ORDER', 'DIPLOMACY', 10
    UNION ALL SELECT 'SUPREME_ORDER', 'SCALE', 20
) AS seed
JOIN t_alliance_purpose p ON p.code = seed.purpose_code
WHERE NOT EXISTS (
    SELECT 1 FROM t_alliance_purpose_cohesion_modifier m
    WHERE m.purpose_id = p.id AND m.cohesion_item_code = seed.cohesion_item_code
);

-- 核对：
-- SELECT p.code, m.cohesion_item_code, m.percentage
-- FROM t_alliance_purpose_cohesion_modifier m
-- JOIN t_alliance_purpose p ON p.id = m.purpose_id
-- ORDER BY p.sort_order, m.cohesion_item_code;
