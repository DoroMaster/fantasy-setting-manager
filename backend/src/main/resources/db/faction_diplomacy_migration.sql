-- ----------------------------------------------------------------------------
-- 阵营外交迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 外交姿态 t_diplomacy_stance：阵营全局配置，factor 为评价倍率（100 = ×1.0）。
-- 2. 外交态度 t_diplomacy_attitude：阵营对目标阵营的态度，作为影响表的纵轴；
--    weight 为影响倍率（100 = ×1.0，可为负，用于强权欺凌 / 公开敌对）。
-- 3. 外交影响 t_diplomacy_impact：固定触发条件，作为影响表的横轴，不开放增删改；
--    含「对方社会发展度高于我方 / 低于我方」两项互斥的实力对比影响。
-- 4. 外交影响表 t_diplomacy_matrix：每个「姿态 × 态度 × 影响」一个数值单元格；
--    默认值为 ROUND(影响基础值 × 态度倍率 × 姿态倍率)，可在界面中单独覆盖。
-- 5. 阵营外交关系 t_faction_diplomacy：单向记录（我方 -> 对方），建立关系时
--    同时写入正反两条，因此「一方建立，双方都有」；评价、态度按方向各自独立。
-- 6. t_faction.diplomacy_stance_id 为阵营采用的姿态；历史阵营默认为「和平共处」。
-- 7. 外交互动 t_diplomacy_action：可配置的外交行为（宣称友谊、派遣使者、外交羞辱等），
--    对目标阵营产生固定评价增减，不受姿态 / 态度倍率影响。
-- 8. t_faction_diplomacy_action：单方面互动记录（我方 -> 对方），可撤销；
--    增减值取发起时互动表的快照，合计并入外交评价，最终截断到 -100~100。
-- 9. 外交互动表 t_diplomacy_action_matrix：每个「姿态 × 态度 × 互动」一个数值单元格；
--    默认值为 ROUND(互动基础值 × 态度倍率 × 姿态倍率)，可在界面中单独覆盖。
-- ----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS t_diplomacy_stance (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(40)  NOT NULL                COMMENT '姿态代号，唯一',
    name        VARCHAR(50)  NOT NULL                COMMENT '姿态名称',
    description TEXT                                COMMENT '说明：解释这项姿态的含义与内容',
    color       VARCHAR(20)                         COMMENT '展示色值',
    factor      INT          NOT NULL DEFAULT 100    COMMENT '评价倍率百分比，100 表示按影响原值结算',
    sort_order  INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_diplomacy_stance_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外交姿态库（影响表分页维度）';

CREATE TABLE IF NOT EXISTS t_diplomacy_attitude (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(40)  NOT NULL                COMMENT '态度代号，唯一',
    name        VARCHAR(50)  NOT NULL                COMMENT '态度名称',
    description TEXT                                COMMENT '说明：解释这项态度的含义与内容',
    color       VARCHAR(20)                         COMMENT '展示色值',
    weight      INT          NOT NULL DEFAULT 100    COMMENT '外交影响倍率百分比，可为负',
    sort_order  INT          NOT NULL DEFAULT 0      COMMENT '影响表行顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_diplomacy_attitude_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外交态度库（影响表纵轴，可增删改）';

CREATE TABLE IF NOT EXISTS t_diplomacy_impact (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(60)  NOT NULL                COMMENT '触发条件代号，唯一',
    name        VARCHAR(50)  NOT NULL                COMMENT '影响名称',
    description TEXT                                COMMENT '说明：解释这项影响为何发生及其含义',
    base_value  INT          NOT NULL DEFAULT 0      COMMENT '默认评价增减，-100~100',
    kind        VARCHAR(10)  NOT NULL DEFAULT 'POSITIVE' COMMENT 'POSITIVE 正向 / NEGATIVE 负向，仅作展示',
    sort_order  INT          NOT NULL DEFAULT 0      COMMENT '影响表列顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_diplomacy_impact_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外交影响（固定触发条件，影响表横轴）';

CREATE TABLE IF NOT EXISTS t_diplomacy_matrix (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    stance_id   BIGINT   NOT NULL COMMENT '外交姿态ID',
    attitude_id BIGINT   NOT NULL COMMENT '外交态度ID',
    impact_id   BIGINT   NOT NULL COMMENT '外交影响ID',
    value       INT      NOT NULL DEFAULT 0 COMMENT '评价增减值，-100~100',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_diplomacy_matrix (stance_id, attitude_id, impact_id),
    KEY idx_diplomacy_matrix_stance (stance_id, attitude_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外交影响表：姿态×态度×影响的评价增减值';

CREATE TABLE IF NOT EXISTS t_faction_diplomacy (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    faction_id        BIGINT       NOT NULL COMMENT '本方阵营ID',
    target_faction_id BIGINT       NOT NULL COMMENT '对方阵营ID',
    attitude_id       BIGINT                 COMMENT '本方对对方的外交态度ID',
    evaluation        INT          NOT NULL DEFAULT 0 COMMENT '本方对对方的外交评价，-100~100',
    note              VARCHAR(500)           COMMENT '关系备注',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faction_diplomacy (faction_id, target_faction_id),
    KEY idx_faction_diplomacy_target (target_faction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='阵营外交关系（单向记录，建立时正反向成对写入）';

CREATE TABLE IF NOT EXISTS t_diplomacy_action (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(60)  NOT NULL                COMMENT '互动代号，唯一',
    name        VARCHAR(50)  NOT NULL                COMMENT '互动名称',
    description TEXT                                COMMENT '说明：解释这项互动的含义与内容',
    value       INT          NOT NULL DEFAULT 0      COMMENT '产生的外交评价增减，-100~100',
    kind        VARCHAR(10)  NOT NULL DEFAULT 'POSITIVE' COMMENT 'POSITIVE 正向 / NEGATIVE 负向，仅作展示',
    color       VARCHAR(20)                         COMMENT '展示色值',
    sort_order  INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_diplomacy_action_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外交互动库（宣称友谊、派遣使者等）';

CREATE TABLE IF NOT EXISTS t_faction_diplomacy_action (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    faction_id        BIGINT       NOT NULL COMMENT '发起方阵营ID',
    target_faction_id BIGINT       NOT NULL COMMENT '目标阵营ID',
    action_id         BIGINT       NOT NULL COMMENT '外交互动ID',
    value             INT          NOT NULL DEFAULT 0 COMMENT '发起时快照的评价增减值',
    note              VARCHAR(500)           COMMENT '互动备注',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发起时间',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_faction_diplomacy_action_pair (faction_id, target_faction_id),
    KEY idx_faction_diplomacy_action_target (target_faction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='阵营外交互动记录（单向，可撤销）';

CREATE TABLE IF NOT EXISTS t_diplomacy_action_matrix (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    stance_id   BIGINT   NOT NULL COMMENT '外交姿态ID',
    attitude_id BIGINT   NOT NULL COMMENT '外交态度ID',
    action_id   BIGINT   NOT NULL COMMENT '外交互动ID',
    value       INT      NOT NULL DEFAULT 0 COMMENT '评价增减值，-100~100',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_diplomacy_action_matrix (stance_id, attitude_id, action_id),
    KEY idx_diplomacy_action_matrix_stance (stance_id, attitude_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外交互动表：姿态×态度×互动的评价增减值';

-- 阵营补外交姿态列（幂等加列）
SET @col_count = (SELECT COUNT(*) FROM information_schema.COLUMNS
                  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faction'
                    AND COLUMN_NAME = 'diplomacy_stance_id');
SET @ddl = IF(@col_count = 0,
    'ALTER TABLE t_faction ADD COLUMN diplomacy_stance_id BIGINT NULL COMMENT ''采用的外交姿态ID'' AFTER official_culture_id',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ----------------------------------------------------------------------------
-- 种子：外交姿态
-- ----------------------------------------------------------------------------
INSERT INTO t_diplomacy_stance (code, name, description, color, factor, sort_order)
SELECT * FROM (
    SELECT 'PEACEFUL' AS code, '和平共处' AS name, '以互不侵犯与共存为基调，外交影响按原值结算。' AS description, '#5fb3a1' AS color, 100 AS factor, 1 AS sort_order
    UNION ALL SELECT 'HEGEMONIC', '霸权主义', '以自身霸权秩序为准绳，对所有影响都更加敏感。', '#c0603e', 120, 2
    UNION ALL SELECT 'EXPANSIONIST', '扩张主义', '以扩张为目标，对评价变化反应强烈。', '#d07a32', 115, 3
    UNION ALL SELECT 'ISOLATIONIST', '孤立主义', '尽量置身事外，外部影响大幅衰减。', '#7b86a8', 30, 4
    UNION ALL SELECT 'BULLY', '恃强凌弱', '以实力差距看待外交，正负影响同时放大。', '#b04b4b', 110, 5
    UNION ALL SELECT 'TRADE', '贸易至上', '以经贸利益为先，意识形态影响适度收敛。', '#c9a24a', 80, 6
    UNION ALL SELECT 'COOPERATIVE', '乐于合作', '主动寻找共同点，正向影响略有放大。', '#4f9bc4', 110, 7
    UNION ALL SELECT 'PURIFY', '涤净宇内', '以净化世界为使命，异端与信仰冲突影响极重。', '#8c5bb5', 140, 8
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_diplomacy_stance s WHERE s.code = seed.code);

-- ----------------------------------------------------------------------------
-- 种子：外交态度（影响表纵轴）
-- ----------------------------------------------------------------------------
INSERT INTO t_diplomacy_attitude (code, name, description, color, weight, sort_order)
SELECT * FROM (
    SELECT 'ALLIANCE' AS code, '稳固同盟' AS name, '把对方视作可靠的伙伴，影响按较高权重计入。' AS description, '#4f9bc4' AS color, 120 AS weight, 1 AS sort_order
    UNION ALL SELECT 'COOPERATIVE', '友好合作', '愿意在共同利益上协作，影响按原权重计入。', '#5fb3a1', 100, 2
    UNION ALL SELECT 'INDIFFERENT', '漠不关心', '对对方没有明确倾向，仅少量影响计入。', '#7b86a8', 20, 3
    UNION ALL SELECT 'WARY', '谨慎提防', '保持距离并防备风险，影响基本不计入。', '#c9a24a', 0, 4
    UNION ALL SELECT 'BULLYING', '强权欺凌', '以压制与胁迫为手段，正向影响被反转、负向影响被削弱。', '#c0603e', -60, 5
    UNION ALL SELECT 'HOSTILE', '公开敌对', '将对方视为对手，正向影响被反转并全额计入。', '#b04b4b', -100, 6
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_diplomacy_attitude a WHERE a.code = seed.code);

-- ----------------------------------------------------------------------------
-- 种子：外交影响（固定触发条件，影响表横轴）
-- ----------------------------------------------------------------------------
INSERT INTO t_diplomacy_impact (code, name, description, base_value, kind, sort_order)
SELECT * FROM (
    SELECT 'SAME_TOP_IDEOLOGY' AS code, '相同最高社会理念' AS name, '双方五项有效理念中的最高项相同，价值观共鸣带来正向评价。' AS description, 12 AS base_value, 'POSITIVE' AS kind, 1 AS sort_order
    UNION ALL SELECT 'RELATIVE_TOP_IDEOLOGY', '相对最高社会理念优势', '我方最高社会理念的数值高于对方最高项，形成理念上的相对优势。', 8, 'POSITIVE', 2
    UNION ALL SELECT 'SAME_MAIN_CULTURE', '相同主流文化', '双方按占比推导出的主流文化相同。', 10, 'POSITIVE', 3
    UNION ALL SELECT 'SAME_OFFICIAL_CULTURE', '相同官方文化', '双方至少有一种被列为官方文化的文化相同。', 8, 'POSITIVE', 4
    UNION ALL SELECT 'SAME_MAIN_FAITH', '相同主流信仰', '双方按派系占比推导出的主流派系属于同一信仰。', 10, 'POSITIVE', 5
    UNION ALL SELECT 'SAME_STATE_FAITH', '相同国教', '双方国教派系相同，宗教认同带来正向评价。', 12, 'POSITIVE', 6
    UNION ALL SELECT 'STATE_FAITH_HERESY', '对方国教被我方国教宣布为异端', '我方国教派系已把对方国教派系标记为异端，严重损害评价。', -35, 'NEGATIVE', 7
    UNION ALL SELECT 'FAITH_SUPPRESSED', '我方信仰遭对方压制', '我方信仰在对方阵营被列为反对或清除，引发强烈负面评价。', -25, 'NEGATIVE', 8
    UNION ALL SELECT 'TARGET_SOCIAL_DEVELOPMENT_HIGHER', '对方社会发展度高于我方', '对方五项有效理念合计高于我方，形成实力压力，默认降低评价。', -8, 'NEGATIVE', 9
    UNION ALL SELECT 'TARGET_SOCIAL_DEVELOPMENT_LOWER', '对方社会发展度低于我方', '对方五项有效理念合计低于我方，形成实力优势，默认提高评价。', 8, 'POSITIVE', 10
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_diplomacy_impact i WHERE i.code = seed.code);

-- ----------------------------------------------------------------------------
-- 种子：外交影响表默认值，已有单元格不覆盖（用户编辑优先）
-- ----------------------------------------------------------------------------
INSERT INTO t_diplomacy_matrix (stance_id, attitude_id, impact_id, value)
SELECT s.id, a.id, i.id,
       GREATEST(-100, LEAST(100, ROUND(i.base_value * a.weight / 100.0 * s.factor / 100.0)))
FROM t_diplomacy_stance s
CROSS JOIN t_diplomacy_attitude a
CROSS JOIN t_diplomacy_impact i
WHERE NOT EXISTS (
    SELECT 1 FROM t_diplomacy_matrix m
    WHERE m.stance_id = s.id AND m.attitude_id = a.id AND m.impact_id = i.id
);

-- ----------------------------------------------------------------------------
-- 种子：外交互动
-- ----------------------------------------------------------------------------
INSERT INTO t_diplomacy_action (code, name, description, value, kind, color, sort_order)
SELECT * FROM (
    SELECT 'DECLARE_FRIENDSHIP' AS code, '宣称友谊' AS name, '公开承认双方友好关系，明显提升对方评价。' AS description, 12 AS value, 'POSITIVE' AS kind, '#5fb3a1' AS color, 1 AS sort_order
    UNION ALL SELECT 'DECLARE_RIVALRY', '宣称宿敌', '公开把双方定义为宿敌，严重损害对方评价。', -18, 'NEGATIVE', '#c0603e', 2
    UNION ALL SELECT 'GUARANTEE_INDEPENDENCE', '保障独立', '承诺保障对方独立，带来稳定的正向评价。', 10, 'POSITIVE', '#4f9bc4', 3
    UNION ALL SELECT 'SEND_ENVOY', '派遣使者', '派出使者沟通，小幅改善对方评价，可反复进行。', 6, 'POSITIVE', '#c9a24a', 4
    UNION ALL SELECT 'DIPLOMATIC_INSULT', '外交羞辱', '以公开羞辱伤害对方尊严，大幅降低评价。', -20, 'NEGATIVE', '#b04b4b', 5
    UNION ALL SELECT 'IMPROVE_RELATIONS', '改善关系', '主动修复双边关系，稳定提升评价。', 15, 'POSITIVE', '#5fb3a1', 6
    UNION ALL SELECT 'DAMAGE_RELATIONS', '损害关系', '主动制造摩擦，稳定降低评价。', -15, 'NEGATIVE', '#c0603e', 7
    UNION ALL SELECT 'TRADE_AGREEMENT', '签订贸易协定', '以互利贸易增进往来，带来正向评价。', 8, 'POSITIVE', '#4f9bc4', 8
    UNION ALL SELECT 'CULTURAL_EXCHANGE', '文化交流', '互派学者与艺人，增进彼此好感。', 7, 'POSITIVE', '#8c5bb5', 9
    UNION ALL SELECT 'RELIGIOUS_CONDEMNATION', '宗教谴责', '公开谴责对方信仰实践，引发强烈负面评价。', -16, 'NEGATIVE', '#b04b4b', 10
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_diplomacy_action a WHERE a.code = seed.code);

-- ----------------------------------------------------------------------------
-- 种子：外交互动表默认值，已有单元格不覆盖（用户编辑优先）
-- ----------------------------------------------------------------------------
INSERT INTO t_diplomacy_action_matrix (stance_id, attitude_id, action_id, value)
SELECT s.id, a.id, act.id,
       GREATEST(-100, LEAST(100, ROUND(act.value * a.weight / 100.0 * s.factor / 100.0)))
FROM t_diplomacy_stance s
CROSS JOIN t_diplomacy_attitude a
CROSS JOIN t_diplomacy_action act
WHERE NOT EXISTS (
    SELECT 1 FROM t_diplomacy_action_matrix m
    WHERE m.stance_id = s.id AND m.attitude_id = a.id AND m.action_id = act.id
);

-- 历史阵营默认采用「和平共处」
UPDATE t_faction f
JOIN t_diplomacy_stance s ON s.code = 'PEACEFUL'
SET f.diplomacy_stance_id = s.id
WHERE f.diplomacy_stance_id IS NULL;

-- 供核对：
-- SELECT s.name, a.name, i.name, m.value FROM t_diplomacy_matrix m
-- JOIN t_diplomacy_stance s ON s.id = m.stance_id
-- JOIN t_diplomacy_attitude a ON a.id = m.attitude_id
-- JOIN t_diplomacy_impact i ON i.id = m.impact_id
-- ORDER BY s.sort_order, a.sort_order, i.sort_order;
