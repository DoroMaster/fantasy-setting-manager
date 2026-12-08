-- ============================================
-- 信仰模块迁移脚本（参考 CK3 宗教系统，在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < faith_migration.sql
--
-- 设计要点：
--   1. 信仰为扁平结构（无父子层级）：每个信仰是一套独立的宗教/教派设定。
--   2. 教义（Tenets）存于全局教义库 t_faith_doctrine，信仰通过 link 表多选关联，
--      按分类组织（婚姻 / 神职 / 战争 / 魔法 / 献祭 / 来世 / 组织 / 戒律）。
--   3. 神祇谱系功能已移除：历史表 t_faith_deity 由 faith_deity_removal_migration.sql 清理，本脚本不再建表。
--   4. 价值观倾向复用 t_value_axis / t_value_option：新增 category=FAITH 的信仰特有轴（faith_id），
--      信仰在各轴上可选一档尺度；阵营把某信仰设为官方信仰时，该特有轴对其开放。
--   5. 阵营的官方信仰存于 t_faction.official_faith_id（至多一个），历史上不存在的列由本脚本幂等补加。
--   6. 本脚本可重复执行：建表 IF NOT EXISTS，加列用 INFORMATION_SCHEMA 判定，
--      种子按唯一键/业务键去重，不会覆盖用户已有数据。
-- ============================================

USE fantasy_world;

-- -------------------------------------------
-- 1. 信仰主表（扁平，无 parent_id）
-- -------------------------------------------
CREATE TABLE IF NOT EXISTS t_faith (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '信仰ID',
    code         VARCHAR(64)  NOT NULL                COMMENT '信仰代号（全局唯一）',
    name         VARCHAR(100) NOT NULL                COMMENT '信仰名称，如 星辰秘仪',
    faith_type   VARCHAR(20)  NOT NULL DEFAULT 'POLYTHEISM' COMMENT '信仰类型：MONOTHEISM一神/POLYTHEISM多神/PANTHEISM泛神/ATHEISM无神/AGNOSTICISM不可知/OTHER其他',
    description  TEXT                                 COMMENT '信仰简介与核心叙事',
    origin       VARCHAR(200)                         COMMENT '起源传说',
    region       VARCHAR(200)                         COMMENT '主要流行地区',
    symbol       VARCHAR(200)                         COMMENT '圣徽与象征物',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faith_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信仰表（扁平宗教/教派设定）';

-- -------------------------------------------
-- 2. 全局教义库（CK3 Tenets 风格，供所有信仰引用）
-- -------------------------------------------
CREATE TABLE IF NOT EXISTS t_faith_doctrine (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '教义ID',
    code         VARCHAR(64)  NOT NULL                COMMENT '教义代号（全局唯一）',
    category     VARCHAR(20)  NOT NULL                COMMENT '派系组织分类：GOAL派系目标/ORGANIZATION组织方式/RITUAL礼仪戒律/LIFESTYLE生活方式',
    name         VARCHAR(100) NOT NULL                COMMENT '教义名称',
    description  TEXT                                 COMMENT '教义说明：世界观层的规则描述',
    effects      VARCHAR(300)                         COMMENT '效果与影响：对社会、政治或价值观的解释',
    sort_order   INT          NOT NULL DEFAULT 0       COMMENT '分类内展示顺序',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faith_doctrine_code (code),
    KEY idx_faith_doctrine_category (category, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信仰教义库（全局可配置）';

-- -------------------------------------------
-- 3. 信仰-教义关联（多选，一对多）
-- -------------------------------------------
CREATE TABLE IF NOT EXISTS t_faith_doctrine_link (
    faith_id     BIGINT NOT NULL COMMENT '信仰ID',
    doctrine_id  BIGINT NOT NULL COMMENT '教义ID',
    PRIMARY KEY (faith_id, doctrine_id),
    KEY idx_faith_doctrine_link_doctrine (doctrine_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信仰与教义的多选关联';

-- -------------------------------------------
-- 5. 信仰价值观倾向（复用价值观轴，每轴至多一档）
-- -------------------------------------------
CREATE TABLE IF NOT EXISTS t_faith_value (
    faith_id     BIGINT NOT NULL COMMENT '信仰ID',
    axis_id      BIGINT NOT NULL COMMENT '价值观轴ID',
    option_id    BIGINT NOT NULL COMMENT '选中的尺度ID',
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '选择时间',
    PRIMARY KEY (faith_id, axis_id),
    KEY idx_faith_value_option (option_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信仰在各价值观轴上的尺度选择';

-- -------------------------------------------
-- 6. 给价值观轴补 faith_id 列（FAITH 类别轴使用），并扩展索引
-- -------------------------------------------
SET @col_exists = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_value_axis' AND COLUMN_NAME = 'faith_id'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_value_axis ADD COLUMN faith_id BIGINT NULL COMMENT ''所属信仰ID（仅信仰特有轴使用）'' AFTER culture_id',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_value_axis' AND INDEX_NAME = 'idx_value_axis_faith'
);
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE t_value_axis ADD KEY idx_value_axis_faith (category, faith_id)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- -------------------------------------------
-- 7. 给阵营补 official_faith_id 列（官方信仰，至多一个）
-- -------------------------------------------
SET @col_exists = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faction' AND COLUMN_NAME = 'official_faith_id'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_faction ADD COLUMN official_faith_id BIGINT NULL COMMENT ''官方信仰ID（其信仰特有轴对该阵营开放）''',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faction' AND INDEX_NAME = 'idx_faction_official_faith'
);
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE t_faction ADD KEY idx_faction_official_faith (official_faith_id)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- -------------------------------------------
-- 8. 派系组织库种子（按 code 去重，重复执行不覆盖）
-- -------------------------------------------
INSERT INTO t_faith_doctrine (code, category, name, description, effects, sort_order)
SELECT * FROM (
    -- 派系目标 GOAL
    SELECT 'HOLY_WAR' AS code, 'GOAL' AS category, '圣战' AS name, '对异信仰或不信者发动战争被视为神圣义务。' AS description, '征召与凝聚力强，长期冲突风险高。' AS effects, 10 AS sort_order
    UNION ALL SELECT 'PACIFISM', 'GOAL', '和平主义', '禁止主动发动战争，仅允许自卫。', '社会安定，扩张能力受限。', 20
    UNION ALL SELECT 'JUST_WAR', 'GOAL', '正义战争', '仅在自卫或讨伐邪恶时方可开战。', '战争有明确正当性门槛。', 30
    UNION ALL SELECT 'MAGIC_FOSTER', 'GOAL', '推崇魔法', '视魔法为神圣恩赐，鼓励研习与传承。', '法术人才辈出，也易引发滥用。', 40
    UNION ALL SELECT 'MAGIC_TOLERATE', 'GOAL', '容忍魔法', '魔法可用但不鼓励，需受规范约束。', '保持中间路线。', 50
    UNION ALL SELECT 'MAGIC_BAN', 'GOAL', '禁止魔法', '魔法被视为亵渎，施行者将受惩处。', '压制神秘力量，地下结社可能滋生。', 60
    -- 组织方式 ORGANIZATION
    UNION ALL SELECT 'MALE_CLERGY', 'ORGANIZATION', '男性神职', '神职与宗教权威仅由男性担任。', '强化父系宗教秩序。', 10
    UNION ALL SELECT 'FEMALE_CLERGY', 'ORGANIZATION', '女性神职', '神职与宗教权威仅由女性担任。', '强化母系或女神崇拜传统。', 20
    UNION ALL SELECT 'ALL_CLERGY', 'ORGANIZATION', '男女皆可', '神职不限性别，由天赋与修行决定。', '人才来源更广，教义争议较少。', 30
    UNION ALL SELECT 'THEOCRACY', 'ORGANIZATION', '神权统治', '神职者直接掌握世俗政权，教义即律法。', '宗教权威极高，世俗自治受限。', 40
    UNION ALL SELECT 'LAY_AUTHORITY', 'ORGANIZATION', '俗权主导', '神职受世俗政权管辖，信仰属于个人与社群事务。', '世俗权力稳固，宗教影响力受限。', 50
    UNION ALL SELECT 'CENTRALIZED', 'ORGANIZATION', '集权教会', '统一的教会等级与中央权威，教令通行。', '动员力强，地方差异被压制。', 60
    UNION ALL SELECT 'DECENTRALIZED', 'ORGANIZATION', '分散教派', '各地方社群自治，没有统一权威。', '包容地域差异，难以形成合力。', 70
    UNION ALL SELECT 'MYSTIC_CIRCLE', 'ORGANIZATION', '秘仪结社', '教义由秘密结社世代相传，外人难窥全貌。', '神秘感强，传承易断裂。', 80
    -- 礼仪戒律 RITUAL
    UNION ALL SELECT 'BLOOD_SACRIFICE', 'RITUAL', '血祭', '以牺牲生命换取神恩与庇护。', '仪式震撼、威慑力强，伦理争议极大。', 10
    UNION ALL SELECT 'OFFERING', 'RITUAL', '供奉祭品', '以财物、食物、香火与祈祷表达敬意。', '维系社群仪式，成本温和。', 20
    UNION ALL SELECT 'NO_SACRIFICE', 'RITUAL', '不设献祭', '不承认任何献祭仪式，重内心信仰。', '公益与慈善资源增加。', 30
    UNION ALL SELECT 'ASCETICISM', 'RITUAL', '苦修禁欲', '以清贫、禁欲与严苛戒律修行。', '个人声望高，人口与生产倾向保守。', 40
    UNION ALL SELECT 'INDULGENCE', 'RITUAL', '纵情声色', '感官享受本身被视为神圣的礼物。', '文化繁荣，秩序与储蓄受损。', 50
    UNION ALL SELECT 'MODERATION', 'RITUAL', '中庸节制', '适度节制，不苦修也不放纵。', '社会适应性强。', 60
    UNION ALL SELECT 'REINCARNATION', 'RITUAL', '轮回', '灵魂在死后转生，现世行为决定来世境遇。', '强调因果与修行。', 70
    UNION ALL SELECT 'ETERNAL_JUDGMENT', 'RITUAL', '末日审判', '死后接受最终审判，善恶各得归宿。', '道德约束强，末世论影响政治。', 80
    UNION ALL SELECT 'ANCESTOR_WORSHIP', 'RITUAL', '祖先崇拜', '先祖灵魂继续庇佑或惩戒后人。', '强化家族与血脉纽带。', 90
    -- 生活方式 LIFESTYLE
    UNION ALL SELECT 'MONOGAMY', 'LIFESTYLE', '一夫一妻', '一人终身只与一人缔结婚约，家庭与继承关系清晰。', '继承纠纷少，家族联盟规模受限。', 10
    UNION ALL SELECT 'POLYGAMY', 'LIFESTYLE', '多偶婚制', '允许同时拥有多位配偶，通过婚姻扩张家族与盟约。', '子嗣与盟友更多，继承竞争更激烈。', 20
    UNION ALL SELECT 'FREE_UNION', 'LIFESTYLE', '自由结合', '不强调正式婚约，情感与契约由当事人自行约定。', '社会束缚低，血脉继承较模糊。', 30
    UNION ALL SELECT 'SAME_SEX_UNION', 'LIFESTYLE', '同性结合', '承认同性伴侣的婚姻与继承权。', '包容度高，传统势力可能反对。', 40
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_faith_doctrine WHERE code = seed.code);

-- -------------------------------------------
-- 9. 信仰种子（按 code 去重）
-- -------------------------------------------
INSERT INTO t_faith (code, name, faith_type, description, origin, region, symbol)
SELECT * FROM (
    SELECT 'STAR_RITES' AS code, '星辰秘仪' AS name, 'PANTHEISM' AS faith_type,
        '观测星轨、以占星与秘仪沟通星辰之灵的古老信仰，认为命运写在天穹之上，但可被理解与顺应。' AS description,
        '传说由第一批观星者在无名高原上创立，其星盘被奉为圣物。' AS origin,
        '星辰海岸、精灵社群、观星之城' AS region, '八芒星盘与银色星尘' AS symbol
    UNION ALL SELECT 'FLAME_COVENANT', '赤焰教团', 'MONOTHEISM',
        '崇拜唯一炎神的教团信仰，视火焰为净化与审判之力，教义即律法，以圣战与献祭维系神恩。' AS description,
        '起源于熔火纪元的火山大祭，幸存者将神谕刻于黑曜石典籍。' AS origin,
        '赤焰山脉、火山城邦、熔炉要塞' AS region, '燃烧之环与黑曜石典籍' AS symbol
    UNION ALL SELECT 'WILD_WIND', '荒野逐风', 'POLYTHEISM',
        '草原与游牧部落的泛灵信仰，风、大地与祖灵共同守护人间，重视自由与口传神话。' AS description,
        '没有创教者，随着部落的迁徙口耳相传，仪式随季节轮转。' AS origin,
        '逐风草原、游牧营地、祖灵高地' AS region, '风羽与骨铃' AS symbol
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_faith WHERE code = seed.code);

-- -------------------------------------------
-- 10. 信仰-教义关联种子（INSERT IGNORE 依赖联合主键去重）
-- -------------------------------------------
INSERT IGNORE INTO t_faith_doctrine_link (faith_id, doctrine_id)
SELECT f.id, d.id FROM t_faith f JOIN t_faith_doctrine d
WHERE f.code = 'STAR_RITES'
  AND d.code IN ('ALL_CLERGY', 'OFFERING', 'MYSTIC_CIRCLE', 'MAGIC_FOSTER', 'REINCARNATION', 'MODERATION');

INSERT IGNORE INTO t_faith_doctrine_link (faith_id, doctrine_id)
SELECT f.id, d.id FROM t_faith f JOIN t_faith_doctrine d
WHERE f.code = 'FLAME_COVENANT'
  AND d.code IN ('MALE_CLERGY', 'THEOCRACY', 'HOLY_WAR', 'BLOOD_SACRIFICE', 'ETERNAL_JUDGMENT', 'MONOGAMY', 'CENTRALIZED');

INSERT IGNORE INTO t_faith_doctrine_link (faith_id, doctrine_id)
SELECT f.id, d.id FROM t_faith f JOIN t_faith_doctrine d
WHERE f.code = 'WILD_WIND'
  AND d.code IN ('FEMALE_CLERGY', 'DECENTRALIZED', 'PACIFISM', 'NO_SACRIFICE', 'FREE_UNION', 'ANCESTOR_WORSHIP', 'MAGIC_TOLERATE');

-- -------------------------------------------
-- 12. 两条信仰特有价值观轴 + 各五档尺度（id 段 201 / 2001-2010，避开现有 1-10、101-106、1-530）
-- -------------------------------------------
INSERT INTO t_value_axis (id, code, name, description, category, culture_id, faith_id, left_name, right_name, sort_order)
SELECT * FROM (
    SELECT 201 AS id, 'FAITH_ORTHODOXY' AS code, '正统与异端' AS name,
        '严守教义、排斥异端，还是容纳不同信仰表达。' AS description,
        'FAITH' AS category, NULL AS culture_id, (SELECT id FROM t_faith WHERE code = 'STAR_RITES') AS faith_id,
        '正统' AS left_name, '异端' AS right_name, 201 AS sort_order
    UNION ALL SELECT 202, 'FAITH_ZEAL', '虔信与怀疑',
        '狂热地信奉神谕，还是保持理性的怀疑与审视。' AS description,
        'FAITH', NULL, (SELECT id FROM t_faith WHERE code = 'FLAME_COVENANT'),
        '虔信', '怀疑', 202
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_value_axis WHERE code = seed.code);

INSERT INTO t_value_option (id, axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT * FROM (
    -- 201 正统与异端 V=[0,4,0,-2,-2]
    SELECT 2001 AS id, 201 AS axis_id, 'EXTREME_A' AS code, '护教如城' AS name, '严守教义、排斥一切异端', 0 AS destruction, 4 AS fusion, 0 AS `order`, -2 AS reason, -2 AS nature, 1 AS sort_order
    UNION ALL SELECT 2002, 201, 'MODERATE_A', '守正祛邪', '维护正统、谨慎对待异说', 0, 2, 0, -1, -1, 2
    UNION ALL SELECT 2003, 201, 'NEUTRAL', '兼容并蓄', '在正统与异端之间保持平衡', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 2004, 201, 'MODERATE_B', '求同存异', '容纳不同信仰表达', 0, -2, 0, 1, 1, 4
    UNION ALL SELECT 2005, 201, 'EXTREME_B', '离经叛道', '彻底否定既有教义', 0, -4, 0, 2, 2, 5
    -- 202 虔信与怀疑 V=[2,0,0,-2,0]
    UNION ALL SELECT 2006, 202, 'EXTREME_A', '狂热信奉', '无条件信奉神谕', 2, 0, 0, -2, 0, 1
    UNION ALL SELECT 2007, 202, 'MODERATE_A', '虔诚恪守', '虔诚但不失分寸', 1, 0, 0, -1, 0, 2
    UNION ALL SELECT 2008, 202, 'NEUTRAL', '不即不离', '信仰与怀疑各半', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 2009, 202, 'MODERATE_B', '将信将疑', '保留疑问地相信', -1, 0, 0, 1, 0, 4
    UNION ALL SELECT 2010, 202, 'EXTREME_B', '彻底怀疑', '完全不信神谕', -2, 0, 0, 2, 0, 5
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_value_option WHERE axis_id = seed.axis_id AND code = seed.code);

-- 13. 信仰价值观倾向种子（每轴一档；通用轴也参与阵营档位收窄）
INSERT IGNORE INTO t_faith_value (faith_id, axis_id, option_id)
SELECT (SELECT id FROM t_faith WHERE code = 'STAR_RITES'), 2, 7;   -- 星辰秘仪：属灵 清心寡欲（MODERATE_A）
INSERT IGNORE INTO t_faith_value (faith_id, axis_id, option_id)
SELECT (SELECT id FROM t_faith WHERE code = 'STAR_RITES'), 201, 2002; -- 正统轴 守正祛邪
INSERT IGNORE INTO t_faith_value (faith_id, axis_id, option_id)
SELECT (SELECT id FROM t_faith WHERE code = 'FLAME_COVENANT'), 2, 6;  -- 赤焰教团：属灵 超凡入圣（EXTREME_A）
INSERT IGNORE INTO t_faith_value (faith_id, axis_id, option_id)
SELECT (SELECT id FROM t_faith WHERE code = 'FLAME_COVENANT'), 202, 2006; -- 虔信轴 狂热信奉
INSERT IGNORE INTO t_faith_value (faith_id, axis_id, option_id)
SELECT (SELECT id FROM t_faith WHERE code = 'WILD_WIND'), 2, 9;     -- 荒野逐风：世俗 入乡随俗（MODERATE_B）

-- 14. 自增起点重置（幂等；不影响已插入的显式 ID）
ALTER TABLE t_faith AUTO_INCREMENT = 100;
ALTER TABLE t_faith_doctrine AUTO_INCREMENT = 100;
ALTER TABLE t_value_axis AUTO_INCREMENT = 300;
ALTER TABLE t_value_option AUTO_INCREMENT = 2100;

-- 15. 派系组织分组：大类 → 分组（如生活方式 → 婚姻制度）→ 选项，幂等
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
SET d.group_id = g.id,
    d.category = g.category
WHERE d.group_id IS NULL;

-- 16. 汇总
SELECT 'faith tables ready' AS status,
       (SELECT COUNT(*) FROM t_faith) AS faiths,
       (SELECT COUNT(*) FROM t_faith_doctrine) AS doctrines,
       (SELECT COUNT(*) FROM t_value_axis WHERE category = 'FAITH') AS faith_axes;
