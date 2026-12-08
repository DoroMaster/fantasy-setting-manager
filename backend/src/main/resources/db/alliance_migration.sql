-- ----------------------------------------------------------------------------
-- 阵营联盟迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 联盟由单个阵营发起、多个阵营共同加入；一个阵营不能加入目的重复的联盟。
-- 2. 目的固定五种：军事同盟 / 商贸联合 / 神圣契约 / 研究合作 / 至高秩序。
-- 3. 团结度按成员文化、信仰、种族、理念差异、外交互信与规模计算，
--    自定义条目追加增减；1~5 级，成员按当前等级读取目的库中可编辑的五项理念加成。
-- 4. 联盟理念从 2 级起可配置，每升 1 级多 1 个，最多 4 个，每个理念 5 级文字效果；
--    理念可限定适用联盟目的，只有采用对应目的的联盟才能设置，空数组表示不限目的。
-- 5. 联盟规则为纯文字条目。
-- ----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS t_alliance (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code              VARCHAR(40)  NOT NULL                COMMENT '联盟代号，唯一',
    name              VARCHAR(80)  NOT NULL                COMMENT '联盟名称',
    description       TEXT                                COMMENT '说明：解释这个联盟的性质与内容',
    founder_faction_id BIGINT      NOT NULL                COMMENT '发起阵营ID',
    purpose_ids       TEXT         NOT NULL                COMMENT '联盟目的代号 JSON 数组',
    cohesion          INT          NOT NULL DEFAULT 0      COMMENT '团结度 0~100',
    level             TINYINT      NOT NULL DEFAULT 1      COMMENT '联盟等级 1~5',
    color             VARCHAR(20)                         COMMENT '展示色值',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_alliance_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='阵营联盟';

CREATE TABLE IF NOT EXISTS t_alliance_member (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    alliance_id BIGINT   NOT NULL COMMENT '联盟ID',
    faction_id  BIGINT   NOT NULL COMMENT '阵营ID',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_alliance_member (alliance_id, faction_id),
    KEY idx_alliance_member_faction (faction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='阵营联盟成员';

CREATE TABLE IF NOT EXISTS t_alliance_purpose (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(40) NOT NULL COMMENT '目的代号，唯一',
    name        VARCHAR(50) NOT NULL COMMENT '目的名称',
    description TEXT                 COMMENT '说明：解释这项目的的含义与内容',
    ideology    VARCHAR(20) NOT NULL COMMENT '对应的五项社会理念键：DESTRUCTION/FUSION/ORDER/REASON/NATURE',
    level_effects TEXT      NULL     COMMENT '按团结度等级 1~5 产生的五项社会理念加成 JSON 数组，可自由编辑',
    sort_order  INT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_alliance_purpose_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='联盟目的库（固定五种）';

CREATE TABLE IF NOT EXISTS t_alliance_cohesion_item (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(40) NOT NULL COMMENT '条目代号，唯一',
    name        VARCHAR(50) NOT NULL COMMENT '条目名称',
    description TEXT                 COMMENT '说明：解释这个团结度条目的含义与内容',
    base_value  INT         NOT NULL DEFAULT 0 COMMENT '条目基础值，特有规则的计算起点',
    rule_config TEXT                 COMMENT '该条目特有计算规则 JSON',
    sort_order  INT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_alliance_cohesion_item_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='联盟团结度条目库（固定六项）';

CREATE TABLE IF NOT EXISTS t_alliance_ideology (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(40) NOT NULL COMMENT '理念代号，唯一',
    name        VARCHAR(60) NOT NULL COMMENT '理念名称',
    description TEXT                 COMMENT '说明：解释这项联盟理念的含义与内容',
    purpose_codes TEXT       NOT NULL                COMMENT '适用联盟目的代号 JSON 数组，空数组表示不限目的',
    effects     TEXT        NOT NULL                COMMENT '五级效果文字 JSON 数组',
    sort_order  INT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_alliance_ideology_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='联盟理念库（成员可获得的利益）';

CREATE TABLE IF NOT EXISTS t_alliance_ideology_selection (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    alliance_id BIGINT   NOT NULL COMMENT '联盟ID',
    ideology_id BIGINT   NOT NULL COMMENT '联盟理念ID',
    level       TINYINT  NOT NULL DEFAULT 1 COMMENT '理念等级 1~5',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_alliance_ideology_selection (alliance_id, ideology_id),
    KEY idx_alliance_ideology_selection_alliance (alliance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='联盟已设置的理念与等级';

CREATE TABLE IF NOT EXISTS t_alliance_cohesion_factor (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    alliance_id BIGINT       NOT NULL COMMENT '联盟ID',
    name        VARCHAR(60)  NOT NULL COMMENT '条目名称',
    description TEXT                  COMMENT '说明：解释这个自定义条目为何影响团结度',
    value       INT          NOT NULL DEFAULT 0 COMMENT '团结度增减，-50~50',
    sort_order  INT          NOT NULL DEFAULT 0 COMMENT '展示顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_alliance_cohesion_factor_alliance (alliance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='联盟自定义团结度条目';

CREATE TABLE IF NOT EXISTS t_alliance_rule (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    alliance_id BIGINT       NOT NULL COMMENT '联盟ID',
    content     VARCHAR(500) NOT NULL COMMENT '联盟规则文字条目',
    sort_order  INT          NOT NULL DEFAULT 0 COMMENT '展示顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_alliance_rule_alliance (alliance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='联盟规则（文字条目）';

-- ----------------------------------------------------------------------------
-- 种子：联盟目的
-- ----------------------------------------------------------------------------
INSERT INTO t_alliance_purpose (code, name, description, ideology, sort_order)
SELECT * FROM (
    SELECT 'MILITARY_PACT' AS code, '军事同盟' AS name, '成员共同承担防务与战争义务，提升毁灭倾向。' AS description, 'DESTRUCTION' AS ideology, 1 AS sort_order
    UNION ALL SELECT 'TRADE_UNION', '商贸联合', '成员互通市场与资源，提升自然倾向。', 'NATURE', 2
    UNION ALL SELECT 'SACRED_COVENANT', '神圣契约', '成员以共同信仰或神圣誓约结盟，提升融合倾向。', 'FUSION', 3
    UNION ALL SELECT 'RESEARCH_COOP', '研究合作', '成员共享学者与研究成果，提升理性倾向。', 'REASON', 4
    UNION ALL SELECT 'SUPREME_ORDER', '至高秩序', '成员以统一法则与等级秩序维系联盟，提升秩序倾向。', 'ORDER', 5
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_alliance_purpose p WHERE p.code = seed.code);

-- ----------------------------------------------------------------------------
-- 种子：团结度条目（基础值与特有规则可由联盟页「团结度管理」继续编辑）
-- ----------------------------------------------------------------------------
SET @default_cohesion_rule = JSON_OBJECT(
    'extraCulturePenalty', 15, 'subcultureFactorPercent', 50,
    'extraSectPenalty', 15, 'heresyPenalty', 20,
    'extraRacePenalty', 15, 'subraceFactorPercent', 50,
    'sameTopIdeologyBonus', 5, 'differentTopIdeologyPenalty', 5,
    'attitudeImpacts', JSON_OBJECT('ALLIANCE', 10, 'COOPERATIVE', 6, 'INDIFFERENT', 0, 'WARY', -3, 'BULLYING', -8, 'HOSTILE', -12),
    'eraPenalties', JSON_OBJECT('TRIBE', 5, 'CITY_STATE', 8, 'EMPIRE', 12, 'INDUSTRIAL', 15, 'REALM', 20)
);
INSERT INTO t_alliance_cohesion_item (code, name, description, base_value, rule_config, sort_order)
SELECT * FROM (
    SELECT 'CULTURE' AS code, '文化一致性' AS name,
           '成员主流文化的一致性；每多一种文化降低，亚文化按配置比例计入。' AS description,
           30 AS base_value, CAST(@default_cohesion_rule AS CHAR) AS rule_config, 1 AS sort_order
    UNION ALL SELECT 'FAITH', '信仰一致性',
           '成员主流信仰派系的一致性；每多一个派系降低，宣布异端额外降低。',
           30, CAST(@default_cohesion_rule AS CHAR), 2
    UNION ALL SELECT 'RACE', '种族一致性',
           '成员主体种族的一致性；每多一个种族降低，亚种按配置比例计入。',
           30, CAST(@default_cohesion_rule AS CHAR), 3
    UNION ALL SELECT 'IDEOLOGY', '理念相近度',
           '成员最高社会理念的相近程度；最高理念相同提升，不同则降低。',
           35, CAST(@default_cohesion_rule AS CHAR), 4
    UNION ALL SELECT 'DIPLOMACY', '外交互信',
           '成员之间互相采取的外交态度带来的信任基础；不同态度按配置增减。',
           30, CAST(@default_cohesion_rule AS CHAR), 5
    UNION ALL SELECT 'SCALE', '规模可控度',
           '联盟成员规模的可控程度；每多一个成员按其时代降低。',
           50, CAST(@default_cohesion_rule AS CHAR), 6
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_alliance_cohesion_item i WHERE i.code = seed.code);

-- ----------------------------------------------------------------------------
-- 种子：联盟理念（五级效果仅作文字说明）
-- ----------------------------------------------------------------------------
INSERT INTO t_alliance_ideology (code, name, description, purpose_codes, effects, sort_order)
SELECT * FROM (
    SELECT 'TARIFF_REDUCTION' AS code, '关税减免' AS name, '成员之间降低或取消关税，促进商贸往来。' AS description,
           '["TRADE_UNION"]' AS purpose_codes,
           '["Lv1：边贸关税降低 10%。","Lv2：主要商品关税降低 20%。","Lv3：联盟内部互免大部分关税。","Lv4：建立共同关税同盟。","Lv5：联盟内部完全自由流通。"]' AS effects, 1 AS sort_order
    UNION ALL SELECT 'SCHOLAR_RESIDENCE', '学者居留', '成员学者可在其他联盟阵营长期居留与研究。',
           '["RESEARCH_COOP"]',
           '["Lv1：互认短期访问签证。","Lv2：提供一年居留许可。","Lv3：设立联合研究院。","Lv4：学者可长期定居并任教。","Lv5：建立跨阵营学术共同体。"]', 2
    UNION ALL SELECT 'CLERICAL_PRIVILEGE', '神职优待', '成员神职人员在联盟内获得通行与礼拜特权。',
           '["SACRED_COVENANT"]',
           '["Lv1：朝圣通行便利。","Lv2：神职人员免税。","Lv3：互认圣职身份。","Lv4：可在盟友领地主持仪式。","Lv5：建立共同宗教法庭。"]', 3
    UNION ALL SELECT 'JOINT_MANEUVER', '联合军演', '成员定期举行联合军事演习，提升协同作战能力。',
           '["MILITARY_PACT"]',
           '["Lv1：观察员互派。","Lv2：年度联合演习。","Lv3：共享军演场地。","Lv4：统一指挥通讯标准。","Lv5：形成常设联合司令部。"]', 4
    UNION ALL SELECT 'RESOURCE_SHARING', '资源共享', '成员共享战略资源与运输通道。',
           '["TRADE_UNION","MILITARY_PACT","RESEARCH_COOP"]',
           '["Lv1：共享资源清单。","Lv2：优先采购权。","Lv3：建立联合仓储。","Lv4：互通战略储备。","Lv5：统一资源调度体系。"]', 5
    UNION ALL SELECT 'STANDARDIZED_LAW', '法制统一', '成员逐步统一商法、刑法与争端裁决流程。',
           '["SUPREME_ORDER","TRADE_UNION"]',
           '["Lv1：互认商业契约。","Lv2：设立仲裁专员。","Lv3：统一商法范本。","Lv4：建立共同仲裁庭。","Lv5：形成联盟统一法典。"]', 6
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_alliance_ideology i WHERE i.code = seed.code);

-- 供核对：
-- SELECT * FROM t_alliance_purpose ORDER BY sort_order;
-- SELECT * FROM t_alliance_cohesion_item ORDER BY sort_order;
-- SELECT * FROM t_alliance_ideology ORDER BY sort_order;
