-- ----------------------------------------------------------------------------
-- 派系组织改为三级结构：大类（GOAL / ORGANIZATION / RITUAL / LIFESTYLE）
--   → 可增删改的分组（如生活方式 → 婚姻制度）→ 分组内可增删改的选项（如一夫一妻）。
-- 幂等：建表 / 加列按元数据判定；分组种子按 code 去重；旧选项仅在未归属分组时回填。
-- 建议在 faith_organization_category_migration.sql 之后执行。
-- ----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS t_faith_doctrine_group (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '派系组织分组ID',
    code         VARCHAR(64)  NOT NULL                COMMENT '分组代号（全局唯一）',
    category     VARCHAR(20)  NOT NULL                COMMENT '所属大类：GOAL/ORGANIZATION/RITUAL/LIFESTYLE',
    name         VARCHAR(100) NOT NULL                COMMENT '分组名称，如婚姻制度',
    description  TEXT                                 COMMENT '分组说明',
    sort_order   INT          NOT NULL DEFAULT 0       COMMENT '同类内展示顺序',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faith_doctrine_group_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='派系组织分组（分类与选项之间的一层，可增删改）';

SET @has_group_id = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_doctrine' AND COLUMN_NAME = 'group_id'
);
SET @ddl = IF(@has_group_id = 0,
    'ALTER TABLE t_faith_doctrine ADD COLUMN group_id BIGINT NULL COMMENT ''所属分组ID'' AFTER category',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_group_idx = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_doctrine' AND INDEX_NAME = 'idx_faith_doctrine_group'
);
SET @ddl = IF(@has_group_idx = 0,
    'ALTER TABLE t_faith_doctrine ADD KEY idx_faith_doctrine_group (group_id)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT INTO t_faith_doctrine_group (code, category, name, description, sort_order)
SELECT * FROM (
    SELECT 'WARFARE_RULES' AS code, 'GOAL' AS category, '战争取向' AS name, '信仰对战争的态度与正当性规则。' AS description, 10 AS sort_order
    UNION ALL SELECT 'MAGIC_RULES', 'GOAL', '魔法取向', '信仰对魔法研习与施展的态度。', 20
    UNION ALL SELECT 'CLERGY_RULES', 'ORGANIZATION', '神职制度', '神职人员的来源与宗教权威归属。', 10
    UNION ALL SELECT 'ORG_RULES', 'ORGANIZATION', '组织结构', '信仰组织的集中程度与传承方式。', 20
    UNION ALL SELECT 'SACRIFICE_RULES', 'RITUAL', '献祭制度', '信众以何种方式向神祇表达敬意。', 10
    UNION ALL SELECT 'ASCETIC_RULES', 'RITUAL', '戒律制度', '信众在日常生活中的苦修或节制规范。', 20
    UNION ALL SELECT 'AFTERLIFE_RULES', 'RITUAL', '来世观念', '信众对死后世界与灵魂归宿的理解。', 30
    UNION ALL SELECT 'MARRIAGE_RULES', 'LIFESTYLE', '婚姻制度', '婚姻与结合的制度、禁忌与继承规则。', 10
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_faith_doctrine_group g WHERE g.code = seed.code);

UPDATE t_faith_doctrine d
JOIN t_faith_doctrine_group g
  ON (d.code IN ('HOLY_WAR', 'PACIFISM', 'JUST_WAR') AND g.code = 'WARFARE_RULES')
  OR (d.code IN ('MAGIC_FOSTER', 'MAGIC_TOLERATE', 'MAGIC_BAN') AND g.code = 'MAGIC_RULES')
  OR (d.code IN ('MALE_CLERGY', 'FEMALE_CLERGY', 'ALL_CLERGY', 'THEOCRACY', 'LAY_AUTHORITY') AND g.code = 'CLERGY_RULES')
  OR (d.code IN ('CENTRALIZED', 'DECENTRALIZED', 'MYSTIC_CIRCLE') AND g.code = 'ORG_RULES')
  OR (d.code IN ('BLOOD_SACRIFICE', 'OFFERING', 'NO_SACRIFICE') AND g.code = 'SACRIFICE_RULES')
  OR (d.code IN ('ASCETICISM', 'INDULGENCE', 'MODERATION') AND g.code = 'ASCETIC_RULES')
  OR (d.code IN ('REINCARNATION', 'ETERNAL_JUDGMENT', 'ANCESTOR_WORSHIP') AND g.code = 'AFTERLIFE_RULES')
  OR (d.code IN ('MONOGAMY', 'POLYGAMY', 'FREE_UNION', 'SAME_SEX_UNION') AND g.code = 'MARRIAGE_RULES')
  OR (d.name = '没有来世' AND g.code = 'AFTERLIFE_RULES')
SET d.group_id = g.id,
    d.category = g.category
WHERE d.group_id IS NULL;
