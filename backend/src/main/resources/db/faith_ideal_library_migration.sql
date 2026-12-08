-- ============================================
-- 信仰理念库迁移：全局理念库 + 经典与理念的多对多关联
-- 执行方式: mysql -uroot -proot < faith_ideal_library_migration.sql
--
-- 前置：先执行 faith_migration.sql、faith_advanced_migration.sql 与
--       faith_classic_library_migration.sql。
--
-- 设计要点：
--   1. t_faith_ideal 为全局理念库，按类型（神学 / 宇宙 / 伦理 / 社会 / 生死 /
--      奥秘 / 仪轨 / 战争 / 知识 / 自然 / 其他）分组，可被多部经典共同引用。
--   2. t_faith_classic_ideal 记录经典所包含的理念及展示顺序；
--      一部经典可包含多个理念，一个理念也可出现在多部经典中。
--   3. 信仰经典在全局库中共享，因此分支信仰与母信仰自然共享经典所含理念。
--   4. 本脚本幂等：建表 IF NOT EXISTS，种子按业务键去重，不覆盖已有数据。
-- ============================================

USE fantasy_world;

-- -------------------------------------------
-- 1. 全局信仰理念库
-- -------------------------------------------
CREATE TABLE IF NOT EXISTS t_faith_ideal (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '理念ID',
    code         VARCHAR(64)  NOT NULL                COMMENT '理念代号（全局唯一）',
    category     VARCHAR(20)  NOT NULL DEFAULT 'OTHER' COMMENT '类型：THEOLOGY神学/COSMOLOGY宇宙/ETHICS伦理/SOCIETY社会/LIFE生死/MAGIC奥秘/RITUAL仪轨/WAR战争/KNOWLEDGE知识/NATURE自然/OTHER其他',
    name         VARCHAR(100) NOT NULL                COMMENT '理念名称',
    description  TEXT                                 COMMENT '理念说明：信仰如何解释这一主题',
    effects      VARCHAR(300)                         COMMENT '影响与表现：该理念在信条、仪式或社会中的体现',
    sort_order   INT          NOT NULL DEFAULT 0       COMMENT '类型内展示顺序',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faith_ideal_code (code),
    KEY idx_faith_ideal_category (category, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信仰理念库（全局可配置，按类型分组）';

-- -------------------------------------------
-- 2. 经典与理念的多对多关联
-- -------------------------------------------
CREATE TABLE IF NOT EXISTS t_faith_classic_ideal (
    id          BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    classic_id  BIGINT NOT NULL COMMENT '经典库ID',
    ideal_id    BIGINT NOT NULL COMMENT '理念库ID',
    sort_order  INT    NOT NULL DEFAULT 0 COMMENT '该经典内展示顺序',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faith_classic_ideal (classic_id, ideal_id),
    KEY idx_faith_classic_ideal_ideal (ideal_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信仰经典包含的理念（多对多）';

-- -------------------------------------------
-- 3. 理念库种子（按 code 去重，重复执行不覆盖用户修改）
-- -------------------------------------------
INSERT INTO t_faith_ideal (code, category, name, description, effects, sort_order)
SELECT * FROM (
    -- 神学 THEOLOGY
    SELECT 'DIVINE_ESSENCE' AS code, 'THEOLOGY' AS category, '神性本源' AS name,
        '至高存在超越形体，却以光、火或言语向凡世显现自身。' AS description, '强调神的超越性，神迹与圣物具有崇高地位。' AS effects, 1 AS sort_order
    UNION ALL SELECT 'CREATOR_DEITY', 'THEOLOGY', '创世主宰', '世界由唯一神从混沌中创造，秩序来自其意志。', '宇宙有明确目的，挑战造物秩序被视为亵渎。', 2
    UNION ALL SELECT 'DIVINE_JUSTICE', 'THEOLOGY', '神圣公正', '神明以公义审视众生，赏罚必依其行为。', '强化伦理约束与审判仪式，信徒重视悔罪。', 3
    UNION ALL SELECT 'COVENANT_FAITH', 'THEOLOGY', '神约契约', '神与选民立约，守约者得庇佑，背约者受诅。', '契约、誓词与盟约文书在信仰中具神圣效力。', 4
    UNION ALL SELECT 'DIVINE_PRESENCE', 'THEOLOGY', '神临于世', '神明并非遥不可及，而是存在于圣火、圣像与信众之中。', '崇拜强调在场感，圣所与圣物成为信仰中心。', 5
    -- 宇宙 COSMOLOGY
    UNION ALL SELECT 'STAR_DESTINY', 'COSMOLOGY', '星辰命运', '星轨书写众生命运，读懂天穹便能顺势而行。', '占星与观星仪式盛行，重大决策择吉日而动。', 1
    UNION ALL SELECT 'COSMIC_CYCLE', 'COSMOLOGY', '宇宙循环', '世界在诞生、繁荣、毁灭与重生之间永恒轮转。', '末世与新生叙事并存，信徒对灾变有周期预期。', 2
    UNION ALL SELECT 'CELESTIAL_ORDER', 'COSMOLOGY', '天穹秩序', '星辰运行有严格秩序，人间制度应映照天界。', '等级与礼制被赋予宇宙论依据。', 3
    UNION ALL SELECT 'WORLD_AXIS', 'COSMOLOGY', '世界轴心', '圣地是沟通天、地与幽界的轴心，空间的中心即神圣。', '朝圣、圣山与圣城成为信仰地理的核心。', 4
    -- 伦理 ETHICS
    UNION ALL SELECT 'GOOD_EVIL_DUAL', 'ETHICS', '善恶二元', '善与恶是两种真实力量，人生是两者之间的抉择。', '道德叙事强烈，驱邪与净化仪式常见。', 1
    UNION ALL SELECT 'DUTY_OBEDIENCE', 'ETHICS', '义务与顺从', '履行对神、长辈与社群的义务高于个人愿望。', '社会秩序稳定，个人异议空间被压缩。', 2
    UNION ALL SELECT 'COMPASSION', 'ETHICS', '慈悲为怀', '同情弱者、施舍与宽恕是信仰的核心德行。', '慈善与医疗事业发达，宽恕仪式受到重视。', 3
    UNION ALL SELECT 'HONOR_OATH', 'ETHICS', '荣誉与誓言', '誓言不可背弃，荣誉是灵魂价值的体现。', '契约精神与决斗、殉誓等习俗并存。', 4
    UNION ALL SELECT 'FREE_WILL', 'ETHICS', '自由意志', '命运只提供可能，选择本身才是灵魂的试炼。', '鼓励思辨与个人修行，宿命论色彩较弱。', 5
    -- 社会 SOCIETY
    UNION ALL SELECT 'DIVINE_RIGHT', 'SOCIETY', '君权神授', '统治者的权力来自神的授予，反抗君主即反抗神意。', '王权与教权相互支撑，叛乱被宗教性地污名化。', 1
    UNION ALL SELECT 'SACRED_KINGSHIP', 'SOCIETY', '神圣王权', '君主兼具祭司身份，是社群与神明之间的中介。', '加冕礼与国家祭祀极为隆重。', 2
    UNION ALL SELECT 'FAITH_EQUALITY', 'SOCIETY', '信仰平等', '所有信徒在神前平等，出身不决定灵性高低。', '削弱血统特权，促进教内流动与传教。', 3
    UNION ALL SELECT 'CLERICAL_RULE', 'SOCIETY', '教士治世', '通晓经文者应当治理世俗事务，律法源于教义。', '神权政治色彩浓厚，教育与司法由教团掌握。', 4
    UNION ALL SELECT 'COMMUNAL_RITE', 'SOCIETY', '社群共祭', '信仰以集体仪式维系，个人修行不能替代社群。', '节庆与共餐强化凝聚力，异端被视为分裂者。', 5
    -- 生死 LIFE
    UNION ALL SELECT 'AFTERLIFE_JUDGMENT', 'LIFE', '死后审判', '灵魂在死后接受审判，行为决定其最终归宿。', '临终仪式与遗嘱神圣化，善恶报应观念深入社会。', 1
    UNION ALL SELECT 'KARMA_REBIRTH', 'LIFE', '轮回业报', '今生的行为决定来世的境遇，生死只是漫长修行的一环。', '信徒重视因果与积德，对死亡恐惧较弱。', 2
    UNION ALL SELECT 'ANCESTOR_BLESSING', 'LIFE', '祖灵庇佑', '先祖之灵仍在守护或惩戒后代，家族延续具有神圣意义。', '祭祖、家谱与继承制度受到信仰强化。', 3
    UNION ALL SELECT 'SACRED_LIFE', 'LIFE', '生命神圣', '生命由神赐予，任何无故伤害都是对神的冒犯。', '禁止随意杀戮与血祭，医疗与抚育被视为善行。', 4
    UNION ALL SELECT 'SOUL_JOURNEY', 'LIFE', '灵魂旅程', '死亡是一段通往彼岸的旅程，需要指引与陪伴。', '陪葬品、引路祷词与送灵仪式十分常见。', 5
    -- 奥秘 MAGIC
    UNION ALL SELECT 'ARCANE_GIFT', 'MAGIC', '奥术恩赐', '魔法是神或灵给予少数人的恩赐，须用于守护与治愈。', '法术被视为圣职的一部分，滥用者会被逐出教团。', 1
    UNION ALL SELECT 'FORBIDDEN_LORE', 'MAGIC', '禁忌秘识', '某些知识不可窥探，强行求知会带来灾祸。', '设有禁书目录与秘密层级，知识本身成为权力。', 2
    UNION ALL SELECT 'RUNE_GLYPH', 'MAGIC', '符文咒印', '神圣文字承载着力量，书写与诵读即是施展。', '符文护符、经文抄本与铭文圣物广泛流传。', 3
    UNION ALL SELECT 'MAGIC_TABOO', 'MAGIC', '魔法禁忌', '死灵、变形与心灵操控等法术被视为亵渎。', '设立审查与惩戒机制，地下结社可能滋生。', 4
    UNION ALL SELECT 'PROPHECY', 'MAGIC', '预言启示', '神谕与梦境揭示未来的片段，但只有受训者可解读。', '先知与解梦者拥有崇高地位，政治决策常参考预言。', 5
    -- 仪轨 RITUAL
    UNION ALL SELECT 'FIRE_PURIFICATION', 'RITUAL', '火焰净化', '火焰焚尽污秽，是洗礼与审判的神圣媒介。', '圣火不熄，净化礼与火刑审判并存。', 1
    UNION ALL SELECT 'BLOOD_OFFERING', 'RITUAL', '血祭献牲', '以生命之城换取名福，是最隆重也最危险的祭仪。', '仪式震撼而威严，伦理争议与外部恐惧并存。', 2
    UNION ALL SELECT 'SEASONAL_FESTIVAL', 'RITUAL', '季轮庆典', '仪式随四季轮转，播种与收获都有相应的祭礼。', '历法与节庆由宗教主导，农耕节奏被神圣化。', 3
    UNION ALL SELECT 'PILGRIMAGE', 'RITUAL', '朝圣巡礼', '前往圣地的旅程本身就是修行，苦难可洗涤罪孽。', '朝圣路线带动商贸与城镇，圣所收益丰厚。', 4
    UNION ALL SELECT 'SACRED_CHANT', 'RITUAL', '圣咏祷词', '固定经文与唱诵能唤起神圣临在，声音是献祭的一种。', '礼仪音乐与诵经传统高度发展。', 5
    -- 战争 WAR
    UNION ALL SELECT 'HOLY_CRUSADE', 'WAR', '神圣远征', '为信仰而战是最高尚的牺牲，战死者直达彼岸。', '征召容易、士气高昂，长期冲突风险极高。', 1
    UNION ALL SELECT 'JUST_DEFENSE', 'WAR', '正义自卫', '只有抵御侵略或保护信众时，武力才是正当的。', '战争有明确道德门槛，雇佣兵与掠夺受到约束。', 2
    UNION ALL SELECT 'WAR_PEACE_VOW', 'WAR', '和平誓约', '神要求信徒彼此和睦，争端应交由仲裁而非刀剑。', '内部冲突低，但对外防御依赖盟约与外交。', 3
    UNION ALL SELECT 'MARTYRDOM', 'WAR', '殉道荣光', '为信仰受难是最纯粹的见证，殉道者被视为圣者。', '受难叙事凝聚社群，也可能鼓励激进牺牲。', 4
    -- 知识 KNOWLEDGE
    UNION ALL SELECT 'SACRED_TEXT', 'KNOWLEDGE', '圣典权威', '启示被记录为经文，凡不能由经文印证的知识皆可疑。', '抄经、注释与经院辩论构成学术核心。', 1
    UNION ALL SELECT 'DREAM_REVELATION', 'KNOWLEDGE', '梦境启示', '神在梦中低语，睡梦比清醒更接近真理。', '解梦与占卜习俗盛行，梦境记录被奉为文献。', 2
    UNION ALL SELECT 'SECRET_INITIATION', 'KNOWLEDGE', '秘密传承', '深奥教义只传给通过考验者，公开反而会亵渎真理。', '形成层级分明的秘仪结社，传承易因变故中断。', 3
    UNION ALL SELECT 'ORACLE_WISDOM', 'KNOWLEDGE', '神谕智慧', '神谕高于人智，遇事应求问于圣所。', '神谕影响政治与法律，解释权集中于祭司。', 4
    UNION ALL SELECT 'FORBIDDEN_INDEX', 'KNOWLEDGE', '禁书戒律', '某些著作记载有害真理，阅读需特许或永久封存。', '书刊审查与秘藏制度严格，禁书反而引发好奇。', 5
    -- 自然 NATURE
    UNION ALL SELECT 'SPIRIT_OF_LAND', 'NATURE', '大地之灵', '山川河岳皆有灵性，土地本身即是神圣的守护者。', '地界祭祀与风水式选址影响聚落布局。', 1
    UNION ALL SELECT 'WIND_ANCESTOR', 'NATURE', '风与祖灵', '风带来祖灵的低语，自然现象是祖先的讯息。', '游牧与航海社群尤其重视风向与自然征兆。', 2
    UNION ALL SELECT 'SACRED_GROVE', 'NATURE', '圣林崇拜', '古老树木与森林是神灵居所，砍伐需经仪式许可。', '林地受到保护，木材利用受宗教规约限制。', 3
    UNION ALL SELECT 'HARMONY_NATURE', 'NATURE', '天人合一', '人应顺应自然节律而非征服自然，平衡是最高美德。', '节制开发、崇尚简约，过度扩张被视为失衡。', 4
    -- 其他 OTHER
    UNION ALL SELECT 'SYMBOLIC_MEANING', 'OTHER', '圣徽象征', '符号承载教义精华，凝视图腾即是默想神性。', '圣徽、纹章与建筑装饰形成统一的象征体系。', 1
    UNION ALL SELECT 'RELIC_WORSHIP', 'OTHER', '圣物崇拜', '圣者遗物与神器保有神圣力量，可供祈愿与疗愈。', '圣物巡展与朝拜带来财富，也引发伪造与争夺。', 2
    UNION ALL SELECT 'MYSTERY_CULT', 'OTHER', '玄秘崇拜', '真理不可言说，只能通过仪式与隐喻体验。', '神秘感强，教义解释权掌握在少数人手中。', 3
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_faith_ideal WHERE code = seed.code);

-- -------------------------------------------
-- 4. 经典理念关联种子：按经典名称匹配，仅补充尚未建立的关系
-- -------------------------------------------
INSERT INTO t_faith_classic_ideal (classic_id, ideal_id, sort_order)
SELECT c.id, i.id, s.sort_order
FROM (
    SELECT '星轨秘典' AS title, 'STAR_DESTINY' AS code, 1 AS sort_order
    UNION ALL SELECT '星轨秘典', 'CELESTIAL_ORDER', 2
    UNION ALL SELECT '星轨秘典', 'COSMIC_CYCLE', 3
    UNION ALL SELECT '星轨秘典', 'ORACLE_WISDOM', 4
    UNION ALL SELECT '八芒星盘图说', 'CELESTIAL_ORDER', 1
    UNION ALL SELECT '八芒星盘图说', 'SYMBOLIC_MEANING', 2
    UNION ALL SELECT '八芒星盘图说', 'STAR_DESTINY', 3
    UNION ALL SELECT '织梦者启示录', 'DREAM_REVELATION', 1
    UNION ALL SELECT '织梦者启示录', 'PROPHECY', 2
    UNION ALL SELECT '织梦者启示录', 'FREE_WILL', 3
    UNION ALL SELECT '夜巡仪轨', 'SACRED_CHANT', 1
    UNION ALL SELECT '夜巡仪轨', 'SACRED_LIFE', 2
    UNION ALL SELECT '星尘年表', 'COSMIC_CYCLE', 1
    UNION ALL SELECT '星尘年表', 'WORLD_AXIS', 2
    UNION ALL SELECT '黑曜石圣约', 'COVENANT_FAITH', 1
    UNION ALL SELECT '黑曜石圣约', 'DIVINE_JUSTICE', 2
    UNION ALL SELECT '黑曜石圣约', 'DIVINE_ESSENCE', 3
    UNION ALL SELECT '熔火律典', 'CLERICAL_RULE', 1
    UNION ALL SELECT '熔火律典', 'DUTY_OBEDIENCE', 2
    UNION ALL SELECT '熔火律典', 'DIVINE_RIGHT', 3
    UNION ALL SELECT '净化之焰仪轨', 'FIRE_PURIFICATION', 1
    UNION ALL SELECT '净化之焰仪轨', 'GOOD_EVIL_DUAL', 2
    UNION ALL SELECT '熔心神谕录', 'ORACLE_WISDOM', 1
    UNION ALL SELECT '熔心神谕录', 'PROPHECY', 2
    UNION ALL SELECT '熔心神谕录', 'DIVINE_PRESENCE', 3
    UNION ALL SELECT '末日审判书', 'AFTERLIFE_JUDGMENT', 1
    UNION ALL SELECT '末日审判书', 'DIVINE_JUSTICE', 2
    UNION ALL SELECT '末日审判书', 'MARTYRDOM', 3
    UNION ALL SELECT '风羽口传集', 'WIND_ANCESTOR', 1
    UNION ALL SELECT '风羽口传集', 'WAR_PEACE_VOW', 2
    UNION ALL SELECT '风羽口传集', 'FREE_WILL', 3
    UNION ALL SELECT '祖灵谱系颂', 'ANCESTOR_BLESSING', 1
    UNION ALL SELECT '祖灵谱系颂', 'SOUL_JOURNEY', 2
    UNION ALL SELECT '季轮祭仪', 'SEASONAL_FESTIVAL', 1
    UNION ALL SELECT '季轮祭仪', 'HARMONY_NATURE', 2
    UNION ALL SELECT '骨铃箴言', 'COMPASSION', 1
    UNION ALL SELECT '骨铃箴言', 'HONOR_OATH', 2
    UNION ALL SELECT '大地之灵颂歌', 'SPIRIT_OF_LAND', 1
    UNION ALL SELECT '大地之灵颂歌', 'SACRED_GROVE', 2
    UNION ALL SELECT '诸神谱系考', 'CREATOR_DEITY', 1
    UNION ALL SELECT '诸神谱系考', 'DIVINE_ESSENCE', 2
    UNION ALL SELECT '圣徽象征释义', 'SYMBOLIC_MEANING', 1
    UNION ALL SELECT '圣徽象征释义', 'RELIC_WORSHIP', 2
    UNION ALL SELECT '秘仪禁书目录', 'FORBIDDEN_INDEX', 1
    UNION ALL SELECT '秘仪禁书目录', 'SECRET_INITIATION', 2
    UNION ALL SELECT '秘仪禁书目录', 'FORBIDDEN_LORE', 3
) s
JOIN t_faith_classic c ON c.title = s.title
JOIN t_faith_ideal i ON i.code = s.code
WHERE NOT EXISTS (
    SELECT 1 FROM t_faith_classic_ideal l
    WHERE l.classic_id = c.id AND l.ideal_id = i.id
);

-- -------------------------------------------
-- 5. 汇总
-- -------------------------------------------
SELECT 'faith ideal library ready' AS status,
       (SELECT COUNT(*) FROM t_faith_ideal) AS ideals,
       (SELECT COUNT(*) FROM t_faith_classic_ideal) AS classic_ideal_links;
