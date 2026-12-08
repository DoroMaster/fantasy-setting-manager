-- ============================================
-- 文化模块迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < culture_migration.sql
--
-- 规则：
--   1. 文化是独立的社群意识形态模块，不与种族 ID 绑定；种族特性仅描述生理事实。
--   2. 文化价值尺度复用 t_value_axis / t_value_option，但只允许 COMMON 轴。
--   3. 每个文化在一条轴上至多选一个尺度，五项增减合计为 0 由价值观模块保证。
--   4. 本脚本幂等：建表 IF NOT EXISTS，种子 WHERE NOT EXISTS，类型更新可重复执行。
--   5. 同时把旧种族特性类型迁移为 6 类生理类型；用户自建的旧类型按兜底规则归类，建议人工复核。
-- ============================================

USE fantasy_world;

-- 0. 种族特性类型迁移：旧 CULTURE / SOCIETY 不再属于种族层
UPDATE t_race_trait SET type = 'PHYSIOLOGY', name = '长寿',
       description = '寿命远超其他种族，对时间与因果有更深的体悟。' WHERE id = 1;
UPDATE t_race_trait SET type = 'COGNITION', name = '敏锐感官',
       description = '视觉、听觉与嗅觉极佳，擅长察觉环境中的细微变化。' WHERE id = 2;
UPDATE t_race_trait SET type = 'TOLERANCE', name = '坚韧体魄',
       description = '身体坚韧，对创伤、疲劳与恶劣环境有更强耐受力。' WHERE id = 3;
UPDATE t_race_trait SET type = 'ARCANE', name = '炼金天赋',
       description = '对物质转化与配方有天生直觉，崇尚理性与实验。' WHERE id = 4;
UPDATE t_race_trait SET type = 'ENVIRONMENT', name = '夜视',
       description = '能在无光环境中视物，适应洞穴与暗夜。' WHERE id = 5;
UPDATE t_race_trait SET type = 'PHYSIOLOGY', name = '血怒',
       description = '战斗时陷入狂暴，破坏力惊人但难以维持秩序。' WHERE id = 6;
UPDATE t_race_trait SET type = 'ENVIRONMENT', name = '穴居适应',
       description = '生理上适应低光照与狭窄地下空间，并非社群习俗。' WHERE id = 7;
UPDATE t_race_trait SET type = 'ARCANE', name = '法术亲和',
       description = '天生与魔力共鸣，容易掌握奥术与融合之法。' WHERE id = 8;

-- 兜底：任何遗留旧类型都映射到新的合法值，避免枚举校验失败
UPDATE t_race_trait SET type = 'ENVIRONMENT' WHERE type IN ('PHYSICAL', 'APPEARANCE');
UPDATE t_race_trait SET type = 'PHYSIOLOGY' WHERE type IN ('ABILITY', 'CULTURE', 'SOCIETY');
UPDATE t_race_trait SET type = 'ARCANE' WHERE type = 'MAGIC';

-- 1. 文化主表
CREATE TABLE IF NOT EXISTS t_culture (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文化ID',
    name            VARCHAR(100) NOT NULL                COMMENT '文化名称',
    description     TEXT                                 COMMENT '简介',
    community_scale VARCHAR(50)           DEFAULT NULL   COMMENT '载体规模：村落/城邦/帝国/教团/游牧部族',
    creed           TEXT                                 COMMENT '核心信条',
    origin          VARCHAR(200)          DEFAULT NULL   COMMENT '发源地',
    region          VARCHAR(200)          DEFAULT NULL   COMMENT '流传地域',
    carrier         VARCHAR(200)          DEFAULT NULL   COMMENT '主要载体',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文化表（社群意识形态，独立于种族）';

-- 2. 文化-价值观选择（一条轴至多选一个尺度）
CREATE TABLE IF NOT EXISTS t_culture_value (
    culture_id BIGINT NOT NULL COMMENT '文化ID',
    axis_id    BIGINT NOT NULL COMMENT '价值观轴ID',
    option_id  BIGINT NOT NULL COMMENT '选中的尺度ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '选择时间',
    PRIMARY KEY (culture_id, axis_id),
    KEY idx_culture_value_option (option_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文化价值观选择关联表';

-- 3. 文化-习俗制度
CREATE TABLE IF NOT EXISTS t_culture_custom (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '习俗ID',
    culture_id  BIGINT       NOT NULL                COMMENT '文化ID',
    category    VARCHAR(50)  NOT NULL                COMMENT '类别：礼仪/婚俗/丧葬/节庆/膳食/服饰',
    title       VARCHAR(100) NOT NULL                COMMENT '条目标题',
    content     TEXT                                 COMMENT '条目内容',
    sort_order  INT          NOT NULL DEFAULT 0       COMMENT '展示顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_culture_custom_culture (culture_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文化习俗制度表';

-- 4. 文化-引用关系（阵营引用该文化）
CREATE TABLE IF NOT EXISTS t_culture_reference (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '引用ID',
    culture_id      BIGINT       NOT NULL                COMMENT '文化ID',
    faction_id      BIGINT       NOT NULL                COMMENT '阵营ID',
    reference_level VARCHAR(20)  NOT NULL DEFAULT 'PARTIAL' COMMENT '派生规模：MAIN主流（占比+层级推导）/PARTIAL其他，不再由用户设置',
    ratio           INT          NOT NULL DEFAULT 0 COMMENT '文化占比（0~100），同一阵营合计必须为100',
    attitude        VARCHAR(20)  NOT NULL DEFAULT 'RECOGNIZED' COMMENT '阵营态度：OFFICIAL官方/RECOGNIZED认可/TOLERATED容忍/OPPOSED反对',
    note            TEXT                                 COMMENT '说明',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_culture_ref (culture_id, faction_id),
    KEY idx_culture_ref_faction (faction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文化引用关系表';

-- 5. 三套文化专用通用价值轴（与原有 10 条轴并列，均对文化开放）
INSERT INTO t_value_axis (id, code, name, description, category, faction_id, left_name, right_name, sort_order)
SELECT * FROM (
    SELECT 101 AS id, 'CULTURE_CONTRACT_BOND' AS code, '契约与情义' AS name,
           '重视明文约定与可预期权利，还是重视人情、关系与具体情境。' AS description,
           'COMMON' AS category, NULL AS faction_id, '契约' AS left_name, '情义' AS right_name, 11 AS sort_order
    UNION ALL SELECT 102, 'CULTURE_OPEN_EXCLUSIVE', '开放与排外',
           '欢迎外来者与新思想，还是维护共同体边界与传统。', 'COMMON', NULL, '开放', '排外', 12
    UNION ALL SELECT 103, 'CULTURE_MARTIAL_LEARNING', '尚武与崇文',
           '以武力与荣誉为核心，还是以学问与典章为核心。', 'COMMON', NULL, '尚武', '崇文', 13
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_value_axis WHERE code = 'CULTURE_CONTRACT_BOND');

-- 5.1 契约与情义：五档五项之和均为 0
INSERT INTO t_value_option (id, axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT * FROM (
    SELECT 501 AS id, 101 AS axis_id, 'EXTREME_A' AS code, '锱铢必较' AS name, '极端偏重契约，凡事计较条文得失。' AS description, 0 AS destruction, 0 AS fusion, 3 AS `order`, 2 AS reason, -5 AS nature, 1 AS sort_order
    UNION ALL SELECT 502, 101, 'MODERATE_A', '言必有据', '行事有凭有据，但不失分寸。', 0, 0, 2, 1, -3, 2
    UNION ALL SELECT 503, 101, 'NEUTRAL', '恩威并施', '契约与人情各得其所。', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 504, 101, 'MODERATE_B', '通情达理', '按情理调整约定，兼顾双方处境。', 0, -2, 0, 0, 2, 4
    UNION ALL SELECT 505, 101, 'EXTREME_B', '徇情枉法', '为私人情义牺牲公共规则。', 0, -4, -2, 0, 6, 5
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_value_option WHERE axis_id = 101);

-- 5.2 开放与排外
INSERT INTO t_value_option (id, axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT * FROM (
    SELECT 506 AS id, 102 AS axis_id, 'EXTREME_A' AS code, '兼容并包' AS name, '极度接纳外来者与多元思想。' AS description, 0 AS destruction, -3 AS fusion, -1 AS `order`, 2 AS reason, 2 AS nature, 1 AS sort_order
    UNION ALL SELECT 507, 102, 'MODERATE_A', '来者不拒', '欢迎外来者但仍保留自身核心。', 0, -2, 0, 1, 1, 2
    UNION ALL SELECT 508, 102, 'NEUTRAL', '不即不离', '开放与边界保持平衡。', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 509, 102, 'MODERATE_B', '闭门塞窦', '有限接触外界，优先保护共同体。', 0, 2, 2, -2, -2, 4
    UNION ALL SELECT 510, 102, 'EXTREME_B', '固步自封', '彻底拒绝外来影响与变革。', 0, 4, 3, -3, -4, 5
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_value_option WHERE axis_id = 102);

-- 5.3 尚武与崇文
INSERT INTO t_value_option (id, axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT * FROM (
    SELECT 511 AS id, 103 AS axis_id, 'EXTREME_A' AS code, '穷兵黩武' AS name, '极度崇尚武力与征服。' AS description, 6 AS destruction, 0 AS fusion, 2 AS `order`, -4 AS reason, -4 AS nature, 1 AS sort_order
    UNION ALL SELECT 512, 103, 'MODERATE_A', '投笔从戎', '必要时以武力维护共同体的荣誉。', 3, 0, 1, -2, -2, 2
    UNION ALL SELECT 513, 103, 'NEUTRAL', '文武兼备', '武力与文教并重。', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 514, 103, 'MODERATE_B', '崇文抑武', '以典章教化为主，谨慎使用武力。', -3, 0, 2, 4, -3, 4
    UNION ALL SELECT 515, 103, 'EXTREME_B', '手无缚鸡', '极端轻视武力，社群几乎不设防。', -4, 0, 1, 5, -2, 5
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_value_option WHERE axis_id = 103);

ALTER TABLE t_value_axis AUTO_INCREMENT = 104;
ALTER TABLE t_value_option AUTO_INCREMENT = 516;

-- 6. 种子文化
INSERT INTO t_culture (id, name, description, community_scale, creed, origin, region, carrier)
SELECT * FROM (
    SELECT 1 AS id, '城邦契约文化' AS name,
           '以成文律法、契约精神与公共议事为纽带，强调承诺、秩序与可预期的权利边界。' AS description,
           '城邦 / 城市群' AS community_scale,
           '秩序源于共识，自由止于他人权利之前。' AS creed,
           '中央平原' AS origin, '白银山脉南麓' AS region, '城邦 / 行会 / 市政议会' AS carrier
    UNION ALL SELECT 2, '荒野逐风文化', '迁徙、荣誉与口头史诗维系部落认同，崇尚行动与互助。',
           '游牧部族', '风会带走脚印，誓言不会。', '北境荒原', '边境草原', '氏族 / 商队 / 歌者'
    UNION ALL SELECT 3, '地底矿脉文化', '以工匠行会与矿脉誓约组织地下社群，重视技艺传承与互助。',
           '地下聚居地', '矿脉是共同的祖先，技艺是共同的血脉。', '幽深矿脉', '地下洞穴网络', '行会 / 矿场 / 家族'
    UNION ALL SELECT 4, '星辰秘仪文化', '观星、隐修与秘仪传承构成精神秩序，强调克制与洞察。',
           '隐修结社', '星辰不发言，却记下一切。', '观星塔', '高山与古堡', '秘仪团 / 观星者 / 隐修院'
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_culture);
ALTER TABLE t_culture AUTO_INCREMENT = 5;

-- 7. 种子文化价值观选择
INSERT INTO t_culture_value (culture_id, axis_id, option_id)
SELECT * FROM (
    SELECT 1 AS culture_id, 101 AS axis_id, 502 AS option_id
    UNION ALL SELECT 1, 102, 508
    UNION ALL SELECT 1, 103, 514
    UNION ALL SELECT 2, 103, 511
    UNION ALL SELECT 3, 101, 504
    UNION ALL SELECT 4, 102, 509
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_culture_value);

-- 8. 种子习俗制度
INSERT INTO t_culture_custom (culture_id, category, title, content, sort_order)
SELECT * FROM (
    SELECT 1 AS culture_id, '礼仪' AS category, '举手为誓' AS title, '以握手上举、掌心向光表示缔约；背手而立表示保留异议。' AS content, 1 AS sort_order
    UNION ALL SELECT 1, '婚俗', '双重见证', '婚约须经双方行会与市政书记官共同见证，见证人承担连带责任。', 2
    UNION ALL SELECT 1, '丧葬', '白石铭牌', '以白石铭牌记录逝者契约与债务，铭牌入城邦档案馆。', 3
    UNION ALL SELECT 1, '节庆', '重申之日', '春分重宣法典，市民可当众提出修订案。', 4
    UNION ALL SELECT 1, '膳食', '共食面包与盐', '共食象征互信；拒绝共食被视为拒绝契约。', 5
    UNION ALL SELECT 1, '服饰', '纹章色带', '纹章色带标示行会与契约等级，不得混用他行会纹样。', 6
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_culture_custom WHERE culture_id = 1);

-- 9. 种子引用关系（只引用确实存在的阵营）
INSERT INTO t_culture_reference (culture_id, faction_id, reference_level, note)
SELECT 1, f.id, 'MAIN', '城邦律法与议事程序直接源自该文化。'
FROM t_faction f
WHERE f.id = 1
  AND NOT EXISTS (SELECT 1 FROM t_culture_reference WHERE culture_id = 1 AND faction_id = f.id);
