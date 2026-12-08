-- ============================================
-- 角色模块迁移脚本（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < character_module_migration.sql
--
-- 模块构成：角色列表、传奇类型、职业、理念特技、身份、特质、野心。
-- 约定：
--   1. 角色位阶复用单位位阶：CORE / ELITE / CHAMPION / LEGENDARY / MYTHIC。
--   2. 角色可属于多个阵营或不属于任何阵营，faction_ids 存 JSON 数组。
--   3. 五项社会理念统一为 destruction 毁灭 / fusion 融合 / order 秩序 /
--      reason 理性 / nature 自然；影响值均为整数，不强制合计为 0。
--   4. 职业与传奇类型各自拥有一棵技能树，节点 effects_* 为每级理念影响，
--      角色保存 career_skills / legend_skills（nodeId -> level 的 JSON 对象）。
--   5. 理念特技按位阶解锁槽位：精英 1、冠军 2、传奇 3、神话 4。
--   6. 野心等级 1~5：默默无闻 / 初露锋芒 / 声名渐起 / 名扬四海 / 无远弗届。
--   7. 所有种子按稳定 code 判重，重复执行不覆盖人工编辑。
-- 脚本链: ... → unit_rank_migration.sql → character_module_migration.sql（本脚本）
-- ============================================

USE fantasy_world;

-- 1. 身份
CREATE TABLE IF NOT EXISTS t_character_identity (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '身份ID',
    code        VARCHAR(64)  NOT NULL                COMMENT '稳定代码',
    name        VARCHAR(100) NOT NULL                COMMENT '身份名称',
    description TEXT                                 COMMENT '说明（解释名称的含义与内容）',
    color       VARCHAR(20)           DEFAULT '#94a3b8' COMMENT '展示色值',
    sort_order  INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_character_identity_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色身份全局库';

-- 2. 特质
CREATE TABLE IF NOT EXISTS t_character_trait (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '特质ID',
    code              VARCHAR(64)  NOT NULL                COMMENT '稳定代码',
    name              VARCHAR(100) NOT NULL                COMMENT '特质名称',
    description       TEXT                                 COMMENT '说明（解释名称的含义与内容）',
    color             VARCHAR(20)           DEFAULT '#94a3b8' COMMENT '展示色值',
    kind              VARCHAR(20)  NOT NULL DEFAULT 'NEUTRAL' COMMENT '倾向：GOOD/BAD/NEUTRAL',
    conflict_ids      TEXT                                 COMMENT '互斥特质ID列表（JSON数组，双向校验）',
    effect_destruction INT         NOT NULL DEFAULT 0      COMMENT '毁灭理念影响',
    effect_fusion      INT         NOT NULL DEFAULT 0      COMMENT '融合理念影响',
    effect_order       INT         NOT NULL DEFAULT 0      COMMENT '秩序理念影响',
    effect_reason      INT         NOT NULL DEFAULT 0      COMMENT '理性理念影响',
    effect_nature      INT         NOT NULL DEFAULT 0      COMMENT '自然理念影响',
    sort_order        INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_character_trait_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色特质全局库';

-- 3. 职业
CREATE TABLE IF NOT EXISTS t_character_career (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '职业ID',
    code        VARCHAR(64)  NOT NULL                COMMENT '稳定代码',
    name        VARCHAR(100) NOT NULL                COMMENT '职业名称',
    description TEXT                                 COMMENT '说明（解释名称的含义与内容）',
    color       VARCHAR(20)           DEFAULT '#3b82f6' COMMENT '展示色值',
    sort_order  INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_character_career_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色职业全局库';

-- 4. 传奇类型
CREATE TABLE IF NOT EXISTS t_character_legend (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '传奇类型ID',
    code              VARCHAR(64)  NOT NULL                COMMENT '稳定代码',
    name              VARCHAR(100) NOT NULL                COMMENT '传奇类型名称',
    description       TEXT                                 COMMENT '说明（解释名称的含义与内容）',
    color             VARCHAR(20)           DEFAULT '#a855f7' COMMENT '展示色值',
    allowed_race_ids  TEXT                                 COMMENT '种族限制ID列表（JSON数组，空表示不限）',
    allowed_career_ids TEXT                                COMMENT '职业限制ID列表（JSON数组，空表示不限）',
    min_destruction   INT                   DEFAULT NULL   COMMENT '毁灭理念下限（NULL不限）',
    min_fusion        INT                   DEFAULT NULL   COMMENT '融合理念下限（NULL不限）',
    min_order         INT                   DEFAULT NULL   COMMENT '秩序理念下限（NULL不限）',
    min_reason        INT                   DEFAULT NULL   COMMENT '理性理念下限（NULL不限）',
    min_nature        INT                   DEFAULT NULL   COMMENT '自然理念下限（NULL不限）',
    sort_order        INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_character_legend_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色传奇类型全局库';

-- 5. 理念特技
CREATE TABLE IF NOT EXISTS t_character_perk (
    id                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '理念特技ID',
    code                VARCHAR(64)  NOT NULL                COMMENT '稳定代码',
    name                VARCHAR(100) NOT NULL                COMMENT '特技名称',
    description         TEXT                                 COMMENT '说明（解释名称的含义与内容）',
    color               VARCHAR(20)           DEFAULT '#d8b45a' COMMENT '展示色值',
    allowed_race_ids    TEXT                                 COMMENT '种族限制ID列表（JSON数组，空表示不限）',
    required_career_ids TEXT                                COMMENT '职业限制ID列表（JSON数组，空表示不限）',
    required_legend_ids TEXT                                COMMENT '传奇类型限制ID列表（JSON数组，空表示不限）',
    min_destruction     INT                   DEFAULT NULL   COMMENT '毁灭理念下限（NULL不限）',
    min_fusion          INT                   DEFAULT NULL   COMMENT '融合理念下限（NULL不限）',
    min_order           INT                   DEFAULT NULL   COMMENT '秩序理念下限（NULL不限）',
    min_reason          INT                   DEFAULT NULL   COMMENT '理性理念下限（NULL不限）',
    min_nature          INT                   DEFAULT NULL   COMMENT '自然理念下限（NULL不限）',
    effect_destruction  INT          NOT NULL DEFAULT 0      COMMENT '毁灭理念影响',
    effect_fusion       INT          NOT NULL DEFAULT 0      COMMENT '融合理念影响',
    effect_order        INT          NOT NULL DEFAULT 0      COMMENT '秩序理念影响',
    effect_reason       INT          NOT NULL DEFAULT 0      COMMENT '理性理念影响',
    effect_nature       INT          NOT NULL DEFAULT 0      COMMENT '自然理念影响',
    sort_order          INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_character_perk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色理念特技全局库';

-- 6. 野心
CREATE TABLE IF NOT EXISTS t_character_ambition (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '野心ID',
    code          VARCHAR(64)  NOT NULL                COMMENT '稳定代码',
    name          VARCHAR(100) NOT NULL                COMMENT '野心名称',
    description   TEXT                                 COMMENT '说明（解释名称的含义与内容）',
    color         VARCHAR(20)           DEFAULT '#e5484d' COMMENT '展示色值',
    small_goals   TEXT                                 COMMENT '小目标列表（JSON数组：[{name,description}]）',
    final_goal    TEXT                                 COMMENT '终极目标（JSON对象：{name,description}）',
    level_effects TEXT                                 COMMENT '五级理念影响（JSON数组，每项含五项理念影响）',
    sort_order    INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_character_ambition_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色野心全局库';

-- 7. 职业 / 传奇技能节点
CREATE TABLE IF NOT EXISTS t_character_skill_node (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '技能节点ID',
    owner_type        VARCHAR(20)  NOT NULL                COMMENT '归属：CAREER职业 / LEGEND传奇类型',
    owner_id          BIGINT       NOT NULL                COMMENT '职业或传奇类型ID',
    code              VARCHAR(64)  NOT NULL                COMMENT '稳定代码',
    name              VARCHAR(100) NOT NULL                COMMENT '节点名称',
    description       TEXT                                 COMMENT '说明（解释名称的含义与内容）',
    pre_ids           TEXT                                 COMMENT '前置节点ID列表（JSON数组，同树内）',
    max_level         INT          NOT NULL DEFAULT 1      COMMENT '最大加点等级（1~5）',
    effect_destruction INT         NOT NULL DEFAULT 0      COMMENT '每级毁灭理念影响',
    effect_fusion      INT         NOT NULL DEFAULT 0      COMMENT '每级融合理念影响',
    effect_order       INT         NOT NULL DEFAULT 0      COMMENT '每级秩序理念影响',
    effect_reason      INT         NOT NULL DEFAULT 0      COMMENT '每级理性理念影响',
    effect_nature      INT         NOT NULL DEFAULT 0      COMMENT '每级自然理念影响',
    sort_order        INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_character_skill_node_code (owner_type, owner_id, code),
    KEY idx_character_skill_owner (owner_type, owner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色职业技能树节点';

-- 8. 角色主表
CREATE TABLE IF NOT EXISTS t_character (
    id                    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    code                  VARCHAR(64)           DEFAULT NULL COMMENT '稳定代码',
    name                  VARCHAR(100) NOT NULL                COMMENT '角色姓名',
    title                 VARCHAR(100)          DEFAULT NULL COMMENT '角色称号',
    unit_rank             VARCHAR(20)  NOT NULL DEFAULT 'CORE' COMMENT '角色位阶，同单位位阶五档',
    gender                VARCHAR(20)           DEFAULT NULL COMMENT '性别',
    race_id               BIGINT                DEFAULT NULL COMMENT '种族ID（来自 t_race）',
    appearance            TEXT                                 COMMENT '外貌描述',
    value_notes           TEXT                                 COMMENT '价值观等补充设定（JSON数组或自由文本）',
    description           TEXT                                 COMMENT '角色说明（解释姓名与称号的含义）',
    faction_ids           TEXT                                 COMMENT '所属阵营ID列表（JSON数组，可为空）',
    identity_ids          TEXT                                 COMMENT '身份ID列表（JSON数组，可多选）',
    trait_ids             TEXT                                 COMMENT '特质ID列表（JSON数组，不设上限）',
    career_id             BIGINT                DEFAULT NULL COMMENT '职业ID（只能选择一个）',
    legend_id             BIGINT                DEFAULT NULL COMMENT '传奇类型ID（位阶达到传奇及以上才可选择）',
    perk_ids              TEXT                                 COMMENT '理念特技ID列表（JSON数组，槽位数按位阶）',
    ambition_id           BIGINT                DEFAULT NULL COMMENT '野心ID（只能选择一个）',
    ambition_level        INT          NOT NULL DEFAULT 1      COMMENT '野心等级：1~5',
    small_goal_completions INT         NOT NULL DEFAULT 0      COMMENT '小目标完成次数（可重复）',
    final_goal_completed  TINYINT(1)   NOT NULL DEFAULT 0      COMMENT '终极目标是否完成',
    career_skills         TEXT                                 COMMENT '职业技能加点（JSON对象：nodeId -> level）',
    legend_skills         TEXT                                 COMMENT '传奇技能加点（JSON对象：nodeId -> level）',
    sort_order            INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_character_code (code),
    KEY idx_character_rank (unit_rank),
    KEY idx_character_career (career_id),
    KEY idx_character_legend (legend_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色列表';

-- ==================== 身份种子 ====================
INSERT INTO t_character_identity (code, name, description, color, sort_order)
SELECT * FROM (
    SELECT 'ID_NOBLE' AS code, '贵族' AS name, '凭血统、封地或功勋居于统治阶层的身份。' AS description, '#d8b45a' AS color, 10 AS sort_order
    UNION ALL SELECT 'ID_COMMONER', '平民', '以劳作与日常生计维系共同体运转的普通成员。', '#94a3b8', 20
    UNION ALL SELECT 'ID_SCHOLAR', '学者', '以记录、推演与传授知识为职责的身份。', '#8b5cf6', 30
    UNION ALL SELECT 'ID_ARTISAN', '工匠', '以手艺制造器物并推动工艺传承的身份。', '#f59e0b', 40
    UNION ALL SELECT 'ID_PRIEST', '祭司', '主持仪式、解释经典并沟通信仰对象的身份。', '#a855f7', 50
    UNION ALL SELECT 'ID_KNIGHT', '骑士', '以武艺与誓约守护领地或信条的身份。', '#3b82f6', 60
    UNION ALL SELECT 'ID_MERCHANT', '商人', '以流通货物与信息连接远方的身份。', '#22c55e', 70
    UNION ALL SELECT 'ID_POET', '诗人', '以歌谣与叙事保存族群记忆的身份。', '#ec4899', 80
    UNION ALL SELECT 'ID_HEALER', '医师', '以诊疗与药物对抗伤病的身份。', '#14b8a6', 90
    UNION ALL SELECT 'ID_ADVENTURER', '冒险者', '以游历、探索与受托任务为生的身份。', '#0ea5e9', 100
    UNION ALL SELECT 'ID_HERMIT', '隐士', '远离公共事务、专注修行或沉思的身份。', '#64748b', 110
    UNION ALL SELECT 'ID_COURTIER', '廷臣', '在宫廷中协调权力、礼制与情报的身份。', '#eab308', 120
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_character_identity WHERE code = seed.code);

-- ==================== 特质种子 ====================
INSERT INTO t_character_trait (code, name, description, color, kind, effect_destruction, effect_fusion, effect_order, effect_reason, effect_nature, sort_order)
SELECT * FROM (
    SELECT 'TR_CALM' AS code, '冷静' AS name, '在压力下仍能保持判断，很少被情绪牵引。' AS description, '#38bdf8' AS color, 'GOOD' AS kind, 0 AS d, 0 AS f, 1 AS o, 2 AS r, 0 AS n, 10 AS sort_order
    UNION ALL SELECT 'TR_RAGE', '狂躁', '情绪炽烈且易被激怒，行动常先于思考。', '#ef4444', 'BAD', 3, 0, -1, -2, 1, 20
    UNION ALL SELECT 'TR_SHREWD', '心思缜密', '善于发现细节与因果，少有疏漏。', '#8b5cf6', 'GOOD', 0, 0, 1, 3, 0, 30
    UNION ALL SELECT 'TR_CARELESS', '粗心大意', '常忽略关键细节，计划容易落空。', '#f97316', 'BAD', 1, 1, -2, -3, 0, 40
    UNION ALL SELECT 'TR_BRAVE', '勇敢', '面对危险时仍能坚持立场与行动。', '#eab308', 'GOOD', 2, 0, 1, 0, 0, 50
    UNION ALL SELECT 'TR_COWARD', '怯懦', '在冲突中倾向退让，难以承受风险。', '#64748b', 'BAD', -2, 1, -1, 0, 0, 60
    UNION ALL SELECT 'TR_GENEROUS', '慷慨', '乐于分享资源与机会，容易赢得追随者。', '#22c55e', 'GOOD', 0, 2, 0, 0, 1, 70
    UNION ALL SELECT 'TR_GREEDY', '贪婪', '倾向独占资源并不断扩大占有欲。', '#b45309', 'BAD', 2, -1, -1, 0, 0, 80
    UNION ALL SELECT 'TR_MERCY', '仁慈', '倾向宽恕与救助，厌恶无谓伤害。', '#14b8a6', 'GOOD', -2, 2, 0, 0, 2, 90
    UNION ALL SELECT 'TR_CRULEL', '残忍', '对痛苦漠然，习惯以强力解决问题。', '#991b1b', 'BAD', 3, -2, 1, 0, -1, 100
    UNION ALL SELECT 'TR_LOYAL', '忠诚', '一旦认定对象便长期守住承诺。', '#3b82f6', 'GOOD', 0, 0, 3, 0, 0, 110
    UNION ALL SELECT 'TR_AMBITIOUS', '野心勃勃', '强烈渴望提升地位、影响力与成就。', '#d946ef', 'NEUTRAL', 2, 0, 1, 1, 0, 120
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_character_trait WHERE code = seed.code);

-- 互斥关系（双向）
UPDATE t_character_trait SET conflict_ids = JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_RAGE') x)) WHERE code='TR_CALM';
UPDATE t_character_trait SET conflict_ids = JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_CALM') x)) WHERE code='TR_RAGE';
UPDATE t_character_trait SET conflict_ids = JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_CARELESS') x)) WHERE code='TR_SHREWD';
UPDATE t_character_trait SET conflict_ids = JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_SHREWD') x)) WHERE code='TR_CARELESS';
UPDATE t_character_trait SET conflict_ids = JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_COWARD') x)) WHERE code='TR_BRAVE';
UPDATE t_character_trait SET conflict_ids = JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_BRAVE') x)) WHERE code='TR_COWARD';
UPDATE t_character_trait SET conflict_ids = JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_GREEDY') x)) WHERE code='TR_GENEROUS';
UPDATE t_character_trait SET conflict_ids = JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_GENEROUS') x)) WHERE code='TR_GREEDY';
UPDATE t_character_trait SET conflict_ids = JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_CRULEL') x)) WHERE code='TR_MERCY';
UPDATE t_character_trait SET conflict_ids = JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_MERCY') x)) WHERE code='TR_CRULEL';

-- ==================== 职业种子 ====================
INSERT INTO t_character_career (code, name, description, color, sort_order)
SELECT * FROM (
    SELECT 'CAR_WARRIOR' AS code, '战士' AS name, '以武艺与体能正面作战的职业，技能偏向毁灭与秩序。' AS description, '#ef4444' AS color, 10 AS sort_order
    UNION ALL SELECT 'CAR_RANGER', '游侠', '在野外追踪、伏击与生存的职业，技能偏向自然与理性。', '#22c55e', 20
    UNION ALL SELECT 'CAR_MAGE', '法师', '以研究与施法操控超自然力量的职业，技能偏向理性与毁灭。', '#8b5cf6', 30
    UNION ALL SELECT 'CAR_PRIEST', '牧师', '以信仰、仪式与神术服务社群的职业，技能偏向融合与秩序。', '#d8b45a', 40
    UNION ALL SELECT 'CAR_ARTISAN', '工匠', '以制造、修复与工程支撑社会的职业，技能偏向理性与自然。', '#f59e0b', 50
    UNION ALL SELECT 'CAR_COURTIER', '廷臣', '在权力中心处理礼仪、谈判与情报的职业，技能偏向秩序与理性。', '#3b82f6', 60
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_character_career WHERE code = seed.code);

-- ==================== 传奇类型种子 ====================
INSERT INTO t_character_legend (code, name, description, color, allowed_race_ids, allowed_career_ids, min_destruction, min_fusion, min_order, min_reason, min_nature, sort_order)
SELECT * FROM (
    SELECT 'LEG_MORTAL' AS code, '凡世领袖' AS name, '凭借人格与功业凝聚追随者的凡世统治者，不依赖血统或神谕。' AS description, '#d8b45a' AS color, '[]' AS races, '[]' AS careers, NULL AS d, NULL AS f, 2 AS o, 1 AS r, NULL AS n, 10 AS sort_order
    UNION ALL SELECT 'LEG_DIVINE', '神选勇者', '被信仰对象拣选、承担神圣使命的战士，须以秩序与理性立身。', '#60a5fa', '[1,2,4]', '[CAR_WARRIOR]', NULL, NULL, 3, 2, NULL, 20
    UNION ALL SELECT 'LEG_DRAGON', '巨龙领主', '与龙血或古龙契约相连的统治者，要求强悍的毁灭倾向与战士根基。', '#a855f7', '[1,7]', '[CAR_WARRIOR]', 4, NULL, NULL, NULL, 1, 30
    UNION ALL SELECT 'LEG_BLOOD', '血裔贵族', '凭古老血脉与世袭封地统治的贵族，须出自廷臣或战士职业。', '#dc2626', '[1,4,7]', '[CAR_COURTIER,CAR_WARRIOR]', NULL, NULL, 3, NULL, NULL, 40
    UNION ALL SELECT 'LEG_REALM', '界域守望者', '跨越旧世界边界、守护界域秩序的终局传奇，要求全面而均衡的理念。', '#14b8a6', '[]', '[]', NULL, NULL, 3, 3, 3, 50
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_character_legend WHERE code = seed.code);

-- 将传奇类型的职业代码限制换算为职业ID（仅空数组时填入）
UPDATE t_character_legend SET allowed_career_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_career WHERE code='CAR_WARRIOR') x)
) WHERE code='LEG_DIVINE' AND allowed_career_ids='[CAR_WARRIOR]';
UPDATE t_character_legend SET allowed_career_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_career WHERE code='CAR_WARRIOR') x)
) WHERE code='LEG_DRAGON' AND allowed_career_ids='[CAR_WARRIOR]';
UPDATE t_character_legend SET allowed_career_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_career WHERE code='CAR_COURTIER') x),
    (SELECT id FROM (SELECT id FROM t_character_career WHERE code='CAR_WARRIOR') y)
) WHERE code='LEG_BLOOD' AND allowed_career_ids='[CAR_COURTIER,CAR_WARRIOR]';

-- ==================== 理念特技种子 ====================
INSERT INTO t_character_perk (code, name, description, color, allowed_race_ids, required_career_ids, required_legend_ids, min_destruction, min_fusion, min_order, min_reason, min_nature, effect_destruction, effect_fusion, effect_order, effect_reason, effect_nature, sort_order)
SELECT * FROM (
    SELECT 'PK_AWE' AS code, '威仪震慑' AS name, '以气场压制反对者，使秩序理念成为统御的支点。' AS description, '#eab308' AS color, '[]' AS races, '[]' AS careers, '[]' AS legends, NULL AS md, NULL AS mf, 3 AS mo, NULL AS mr, NULL AS mn, 0 AS ed, 0 AS ef, 2 AS eo, 0 AS er, 0 AS en, 10 AS sort_order
    UNION ALL SELECT 'PK_PROPHECY', '预言启示', '借异象与梦境指引追随者，强化融合与理性。', '#a855f7', '[]', '[]', '[]', NULL, 2, NULL, 3, NULL, 0, 2, 0, 2, 0, 20
    UNION ALL SELECT 'PK_DRAGONBLOOD', '龙血觉醒', '唤醒体内龙裔血脉，将毁灭与自然化为力量。', '#dc2626', '[1,7]', '[CAR_WARRIOR]', '[]', 3, NULL, NULL, NULL, 1, 2, 0, 0, 0, 2, 30
    UNION ALL SELECT 'PK_DIVINE_OATH', '神圣誓约', '以信仰誓约束缚自身，获得秩序与融合的加持。', '#60a5fa', '[]', '[CAR_PRIEST,CAR_WARRIOR]', '[LEG_DIVINE]', NULL, 3, 3, NULL, NULL, 0, 2, 2, 0, 0, 40
    UNION ALL SELECT 'PK_COURT_SCHEMA', '宫廷权谋', '以礼仪、盟约与情报编织权力网络。', '#3b82f6', '[]', '[CAR_COURTIER]', '[]', NULL, NULL, 3, 3, NULL, 0, 0, 2, 2, 0, 50
    UNION ALL SELECT 'PK_WILD_EMP', '荒野共感', '与土地和生灵建立共鸣，强化自然倾向。', '#22c55e', '[2,3,5]', '[CAR_RANGER]', '[]', NULL, NULL, NULL, NULL, 3, 0, 0, 0, 0, 3, 60
    UNION ALL SELECT 'PK_REALM_GUARD', '界域铭刻', '把界域法则铭刻于自身，三重理念获得提升。', '#14b8a6', '[]', '[]', '[LEG_REALM]', NULL, NULL, 2, 2, 2, 0, 0, 2, 2, 2, 70
    UNION ALL SELECT 'PK_RUTHLESS', '无情决断', '以极端手段清除阻碍，毁灭理念显著上升。', '#991b1b', '[]', '[]', '[]', 3, NULL, NULL, NULL, NULL, 3, 0, -1, 0, 0, 80
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_character_perk WHERE code = seed.code);

-- 特技中的职业 / 传奇代码限制换算为ID
UPDATE t_character_perk SET required_career_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_career WHERE code='CAR_WARRIOR') x)
) WHERE code='PK_DRAGONBLOOD' AND required_career_ids='[CAR_WARRIOR]';
UPDATE t_character_perk SET required_career_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_career WHERE code='CAR_PRIEST') x),
    (SELECT id FROM (SELECT id FROM t_character_career WHERE code='CAR_WARRIOR') y)
) WHERE code='PK_DIVINE_OATH' AND required_career_ids='[CAR_PRIEST,CAR_WARRIOR]';
UPDATE t_character_perk SET required_career_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_career WHERE code='CAR_COURTIER') x)
) WHERE code='PK_COURT_SCHEMA' AND required_career_ids='[CAR_COURTIER]';
UPDATE t_character_perk SET required_career_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_career WHERE code='CAR_RANGER') x)
) WHERE code='PK_WILD_EMP' AND required_career_ids='[CAR_RANGER]';
UPDATE t_character_perk SET required_legend_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_legend WHERE code='LEG_DIVINE') x)
) WHERE code='PK_DIVINE_OATH' AND required_legend_ids='[LEG_DIVINE]';
UPDATE t_character_perk SET required_legend_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_legend WHERE code='LEG_REALM') x)
) WHERE code='PK_REALM_GUARD' AND required_legend_ids='[LEG_REALM]';

-- ==================== 野心种子 ====================
INSERT INTO t_character_ambition (code, name, description, color, small_goals, final_goal, level_effects, sort_order)
SELECT * FROM (
    SELECT 'AMB_TERROR' AS code, '散布恐惧' AS name, '以威慑与恐怖统治迫使他人屈服的野心。' AS description, '#dc2626' AS color,
           '[{"name":"立威","description":"以一次公开惩戒确立威名。"},{"name":"围城","description":"迫使一座要塞或城市投降。"},{"name":"传闻","description":"让敌人之间流传自己的恐怖传说。"},{"name":"臣服","description":"使一名强敌公开屈服。"}]' AS small_goals,
           '{"name":"万民噤声","description":"让整片疆域在听到名字时自行俯首。"}' AS final_goal,
           '[{"destruction":1,"fusion":0,"order":0,"reason":0,"nature":0},{"destruction":2,"fusion":0,"order":0,"reason":0,"nature":0},{"destruction":3,"fusion":0,"order":1,"reason":0,"nature":0},{"destruction":4,"fusion":0,"order":1,"reason":0,"nature":0},{"destruction":5,"fusion":0,"order":2,"reason":0,"nature":0}]' AS level_effects, 10 AS sort_order
    UNION ALL SELECT 'AMB_GOSPEL', '传播福音', '把信仰、理念或救赎带给更多人的野心。', '#d8b45a',
           '[{"name":"布道","description":"在一处聚落公开宣讲。"},{"name":"建坛","description":"建立固定的传教场所。"},{"name":"译经","description":"把经典译为当地语言。"},{"name":"皈依","description":"说服一位有影响力的人物加入。"}]',
           '{"name":"万流归宗","description":"让不同族群共同承认同一信仰核心。"}',
           '[{"destruction":0,"fusion":1,"order":0,"reason":0,"nature":0},{"destruction":0,"fusion":2,"order":0,"reason":0,"nature":0},{"destruction":0,"fusion":3,"order":1,"reason":0,"nature":0},{"destruction":0,"fusion":4,"order":1,"reason":1,"nature":0},{"destruction":0,"fusion":5,"order":2,"reason":1,"nature":0}]', 20
    UNION ALL SELECT 'AMB_DIPLOMACY', '外交纵横', '以联盟、条约与威望重塑地区秩序的野心。', '#3b82f6',
           '[{"name":"会盟","description":"促成两方势力和谈。"},{"name":"互市","description":"打通一条贸易通道。"},{"name":"调停","description":"化解一场战争危机。"},{"name":"担保","description":"成为关键盟约的担保人。"}]',
           '{"name":"天下枢机","description":"成为所有重大谈判无法绕过的中心。"}',
           '[{"destruction":0,"fusion":1,"order":1,"reason":0,"nature":0},{"destruction":0,"fusion":1,"order":2,"reason":1,"nature":0},{"destruction":0,"fusion":2,"order":3,"reason":1,"nature":0},{"destruction":0,"fusion":2,"order":4,"reason":2,"nature":0},{"destruction":0,"fusion":3,"order":5,"reason":2,"nature":0}]', 30
    UNION ALL SELECT 'AMB_COURT', '位极人臣', '在宫廷与官僚体系中升至权力顶峰的野心。', '#a855f7',
           '[{"name":"入仕","description":"获得正式官职。"},{"name":"结党","description":"建立稳定的政治同盟。"},{"name":"摄政","description":"代行最高决策权。"},{"name":"封爵","description":"取得世袭高位。"}]',
           '{"name":"一人之下","description":"成为实际掌权者，只保留名义上的君主。"}',
           '[{"destruction":0,"fusion":0,"order":1,"reason":1,"nature":0},{"destruction":0,"fusion":0,"order":2,"reason":1,"nature":0},{"destruction":0,"fusion":0,"order":3,"reason":2,"nature":0},{"destruction":0,"fusion":0,"order":4,"reason":2,"nature":0},{"destruction":0,"fusion":0,"order":5,"reason":3,"nature":0}]', 40
    UNION ALL SELECT 'AMB_UNIFY', '统一疆域', '把分裂的领地整合为单一秩序的野心。', '#f59e0b',
           '[{"name":"通路","description":"打通两片领地之间的道路。"},{"name":"并镇","description":"合并两座相邻城镇。"},{"name":"平叛","description":"镇压一次大规模叛乱。"},{"name":"定边","description":"确立公认边界。"}]',
           '{"name":"四海一统","description":"让所有疆域承认同一个最高权威。"}',
           '[{"destruction":0,"fusion":0,"order":1,"reason":0,"nature":0},{"destruction":1,"fusion":0,"order":2,"reason":0,"nature":0},{"destruction":1,"fusion":0,"order":3,"reason":0,"nature":0},{"destruction":2,"fusion":0,"order":4,"reason":0,"nature":0},{"destruction":2,"fusion":0,"order":5,"reason":1,"nature":0}]', 50
    UNION ALL SELECT 'AMB_TRUTH', '探求真理', '追问世界本质并公开所得知识的野心。', '#14b8a6',
           '[{"name":"求学","description":"系统学习一门失传知识。"},{"name":"实验","description":"完成一次可复现的验证。"},{"name":"著述","description":"写下可被后人继承的著作。"},{"name":"论辩","description":"在公开辩论中守住结论。"}]',
           '{"name":"洞见本源","description":"揭示足以改写世界认知的根本原理。"}',
           '[{"destruction":0,"fusion":0,"order":0,"reason":1,"nature":0},{"destruction":0,"fusion":0,"order":0,"reason":2,"nature":1},{"destruction":0,"fusion":0,"order":1,"reason":3,"nature":1},{"destruction":0,"fusion":0,"order":1,"reason":4,"nature":1},{"destruction":0,"fusion":0,"order":2,"reason":5,"nature":2}]', 60
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_character_ambition WHERE code = seed.code);

-- ==================== 职业技能树种子 ====================
INSERT INTO t_character_skill_node (owner_type, owner_id, code, name, description, pre_ids, max_level, effect_destruction, effect_fusion, effect_order, effect_reason, effect_nature, sort_order)
SELECT 'CAREER', c.id, s.code, s.name, s.description, '[]', s.max_level, s.d, s.f, s.o, s.r, s.n, s.sort_order
FROM t_character_career c
JOIN (
    SELECT 'CAR_WARRIOR' AS career_code, 'WAR_BASIC' AS code, '武艺根基' AS name, '系统掌握格挡、步伐与发力，奠定战士的战斗基础。' AS description, 3 AS max_level, 1 AS d, 0 AS f, 1 AS o, 0 AS r, 0 AS n, 10 AS sort_order
    UNION ALL SELECT 'CAR_WARRIOR', 'WAR_FRONT', '钢铁防线', '以盾阵与纪律稳住战线，强化秩序倾向。', 2, 0, 0, 2, 0, 0, 20
    UNION ALL SELECT 'CAR_WARRIOR', 'WAR_BERSERK', '狂战之怒', '以伤换伤的进攻方式，显著提高毁灭倾向。', 2, 3, 0, -1, 0, 0, 30
    UNION ALL SELECT 'CAR_RANGER', 'RAN_TRACK', '追踪术', '辨认足迹、风向与痕迹的野外基本功。', 3, 0, 0, 0, 1, 2, 10
    UNION ALL SELECT 'CAR_RANGER', 'RAN_AMBUSH', '伏击布置', '利用地形隐蔽并安排突袭路线。', 2, 1, 0, 0, 1, 1, 20
    UNION ALL SELECT 'CAR_RANGER', 'RAN_WILD', '荒野共栖', '与当地生态建立互信，强化自然理念。', 2, 0, 0, 0, 0, 3, 30
    UNION ALL SELECT 'CAR_MAGE', 'MAGE_THEORY', '法术原理', '理解法术结构与能量来源的基础课程。', 3, 0, 0, 0, 3, 0, 10
    UNION ALL SELECT 'CAR_MAGE', 'MAGE_FIRE', '烈焰塑形', '把魔力塑造成毁灭性的火焰形态。', 2, 3, 0, 0, 1, -1, 20
    UNION ALL SELECT 'CAR_MAGE', 'MAGE_WARD', '秘法护盾', '以推演与计算构建稳定防御。', 2, 0, 0, 1, 2, 0, 30
    UNION ALL SELECT 'CAR_PRIEST', 'PRI_RITE', '礼仪基础', '掌握祭仪、祝祷与经典诵读。', 3, 0, 2, 1, 0, 0, 10
    UNION ALL SELECT 'CAR_PRIEST', 'PRI_HEAL', '治愈祷言', '以神术缓解伤病并安抚信众。', 2, 0, 2, 0, 0, 1, 20
    UNION ALL SELECT 'CAR_PRIEST', 'PRI_JUDGE', '神裁之火', '以信仰名义裁决异端与亵渎。', 2, 2, 0, 1, 0, 0, 30
    UNION ALL SELECT 'CAR_ARTISAN', 'ART_TOOL', '工具运用', '熟悉材料、量具与基础工序。', 3, 0, 0, 1, 2, 1, 10
    UNION ALL SELECT 'CAR_ARTISAN', 'ART_FORGE', '锻造精研', '提升金属加工与淬火水平。', 2, 1, 0, 1, 1, 0, 20
    UNION ALL SELECT 'CAR_ARTISAN', 'ART_ENGINE', '机关构造', '把结构知识转化为可运转的机械。', 2, 0, 0, 0, 3, 0, 30
    UNION ALL SELECT 'CAR_COURTIER', 'COUR_ETIQUETTE', '宫廷礼仪', '掌握礼制、称谓与座次等宫廷规则。', 3, 0, 0, 3, 1, 0, 10
    UNION ALL SELECT 'CAR_COURTIER', 'COUR_NEGOTIATE', '谈判斡旋', '在冲突中争取对己方有利的条款。', 2, 0, 1, 2, 2, 0, 20
    UNION ALL SELECT 'CAR_COURTIER', 'COUR_INTRIGUE', '暗流操作', '以情报与盟约影响权力走向。', 2, 1, 0, 1, 2, 0, 30
) s ON s.career_code = c.code
WHERE NOT EXISTS (
    SELECT 1 FROM t_character_skill_node n
    WHERE n.owner_type='CAREER' AND n.owner_id=c.id AND n.code=s.code
);

-- ==================== 传奇技能树种子 ====================
INSERT INTO t_character_skill_node (owner_type, owner_id, code, name, description, pre_ids, max_level, effect_destruction, effect_fusion, effect_order, effect_reason, effect_nature, sort_order)
SELECT 'LEGEND', l.id, s.code, s.name, s.description, '[]', s.max_level, s.d, s.f, s.o, s.r, s.n, s.sort_order
FROM t_character_legend l
JOIN (
    SELECT 'LEG_MORTAL' AS legend_code, 'MORTAL_MANDATE' AS code, '民望授权' AS name, '以公共授权确立统治正当性。' AS description, 3 AS max_level, 0 AS d, 1 AS f, 2 AS o, 1 AS r, 0 AS n, 10 AS sort_order
    UNION ALL SELECT 'LEG_MORTAL', 'MORTAL_LEGACY', '凡世功业', '以长期政绩把个人声望沉淀为制度遗产。', 2, 0, 0, 3, 1, 0, 20
    UNION ALL SELECT 'LEG_MORTAL', 'MORTAL_UNITE', '共治同盟', '把不同群体纳入同一治理框架。', 2, 0, 2, 2, 1, 0, 30
    UNION ALL SELECT 'LEG_DIVINE', 'DIVINE_CALL', '神谕感召', '把神圣使命转化为追随者的信念。', 3, 0, 3, 2, 0, 0, 10
    UNION ALL SELECT 'LEG_DIVINE', 'DIVINE_SMITE', '圣裁打击', '以神术惩戒亵渎与敌人。', 2, 2, 0, 2, 0, 0, 20
    UNION ALL SELECT 'LEG_DIVINE', 'DIVINE_MERCY', '神恩庇护', '以治愈与保护彰显信仰的正面力量。', 2, 0, 2, 1, 0, 1, 30
    UNION ALL SELECT 'LEG_DRAGON', 'DRAGON_BLOOD', '古龙之血', '唤醒血脉中的龙类力量。', 3, 3, 0, 0, 0, 1, 10
    UNION ALL SELECT 'LEG_DRAGON', 'DRAGON_WING', '龙翼翱翔', '以翼膜与龙威支配天空。', 2, 2, 0, 1, 0, 1, 20
    UNION ALL SELECT 'LEG_DRAGON', 'DRAGON_HOARD', '龙巢珍藏', '以财富与传说巩固领主地位。', 2, 1, 0, 2, 1, 0, 30
    UNION ALL SELECT 'LEG_BLOOD', 'BLOOD_LINE', '血脉谱系', '梳理并强化世袭血统的合法性。', 3, 0, 0, 3, 1, 0, 10
    UNION ALL SELECT 'LEG_BLOOD', 'BLOOD_OATH', '封臣誓约', '以誓约把贵族与封臣绑定为利益共同体。', 2, 0, 0, 3, 0, 0, 20
    UNION ALL SELECT 'LEG_BLOOD', 'BLOOD_RITUAL', '血祭仪典', '以古老仪式维持家族的神秘权威。', 2, 2, 0, 1, 0, 0, 30
    UNION ALL SELECT 'LEG_REALM', 'REALM_WARD', '界域屏障', '以法则加固世界边界。', 3, 0, 0, 3, 2, 2, 10
    UNION ALL SELECT 'LEG_REALM', 'REALM_SIGHT', '界域洞察', '看见跨界而来的威胁与机会。', 2, 0, 0, 1, 3, 1, 20
    UNION ALL SELECT 'LEG_REALM', 'REALM_BRIDGE', '界域桥梁', '在秩序不崩坏的前提下连接两端世界。', 2, 0, 2, 2, 2, 2, 30
) s ON s.legend_code = l.code
WHERE NOT EXISTS (
    SELECT 1 FROM t_character_skill_node n
    WHERE n.owner_type='LEGEND' AND n.owner_id=l.id AND n.code=s.code
);

-- 技能前置：第二、第三层节点依赖前一层节点
UPDATE t_character_skill_node n
JOIN t_character_skill_node p
  ON p.owner_type = n.owner_type AND p.owner_id = n.owner_id AND p.sort_order = n.sort_order - 10
SET n.pre_ids = JSON_ARRAY(p.id)
WHERE n.sort_order IN (20,30);

-- ==================== 示例角色 ====================
INSERT INTO t_character (code, name, title, unit_rank, gender, race_id, appearance, value_notes, description, faction_ids, identity_ids, trait_ids, career_id, legend_id, perk_ids, ambition_id, ambition_level, small_goal_completions, final_goal_completed, career_skills, legend_skills, sort_order)
SELECT 'CHAR_ALWIN', '阿尔文', '苍穹之盾', 'LEGENDARY', '男', 1,
       '银灰短发，眼神沉静，常穿带有苍穹议会纹章的轻甲。',
       '["秩序高于混乱","知识应当共享"]',
       '以冷静判断与坚定誓约维系边疆秩序的凡世领袖，名字因一次成功的停战斡旋而被广为传颂。',
       '[1]', '[ID_KNIGHT,ID_COURTIER]', '[TR_CALM,TR_LOYAL]',
       (SELECT id FROM t_character_career WHERE code='CAR_WARRIOR'),
       (SELECT id FROM t_character_legend WHERE code='LEG_MORTAL'),
       '[]',
       (SELECT id FROM t_character_ambition WHERE code='AMB_DIPLOMACY'),
       2, 1, 0,
       '{}', '{}', 10
WHERE NOT EXISTS (SELECT 1 FROM t_character WHERE code='CHAR_ALWIN');

-- 示例角色的身份与特质按代码换算为ID
UPDATE t_character
SET identity_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_KNIGHT') a),
    (SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_COURTIER') b)
),
trait_ids = JSON_ARRAY(
    (SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_CALM') c),
    (SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_LOYAL') d)
)
WHERE code='CHAR_ALWIN' AND identity_ids='[ID_KNIGHT,ID_COURTIER]';

-- 核对
SELECT 'identity' AS kind, COUNT(*) AS total FROM t_character_identity
UNION ALL SELECT 'trait', COUNT(*) FROM t_character_trait
UNION ALL SELECT 'career', COUNT(*) FROM t_character_career
UNION ALL SELECT 'legend', COUNT(*) FROM t_character_legend
UNION ALL SELECT 'perk', COUNT(*) FROM t_character_perk
UNION ALL SELECT 'ambition', COUNT(*) FROM t_character_ambition
UNION ALL SELECT 'skill_node', COUNT(*) FROM t_character_skill_node
UNION ALL SELECT 'character', COUNT(*) FROM t_character;
