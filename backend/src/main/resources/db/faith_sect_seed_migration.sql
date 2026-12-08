-- ----------------------------------------------------------------------------
-- 派系示例数据迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 为现有三个信仰各补充 3 个立场不同的派系：学院派 / 隐秘派 / 武装派等。
-- 2. 每个派系独立配置基础信息、认可经典（按经典标题引用全局库）、
--    派系组织（按选项 code 引用）与价值观档位（按轴 code + 档位 code 引用）。
-- 3. 已存在的 code 不会重复插入；关联表按 (sect_id, 目标ID) 判重，
--    重复执行不会覆盖用户此后的独立编辑。
-- ----------------------------------------------------------------------------

DROP PROCEDURE IF EXISTS migrate_faith_sect_seed;
DELIMITER $$
CREATE PROCEDURE migrate_faith_sect_seed()
BEGIN
    DROP TEMPORARY TABLE IF EXISTS tmp_sect_seed;
    CREATE TEMPORARY TABLE tmp_sect_seed (
        sect_code VARCHAR(64) NOT NULL PRIMARY KEY,
        faith_code VARCHAR(64) NOT NULL,
        name VARCHAR(100) NOT NULL,
        description TEXT,
        origin VARCHAR(200),
        region VARCHAR(200),
        symbol VARCHAR(200),
        sort_order INT NOT NULL DEFAULT 1
    ) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
    INSERT INTO tmp_sect_seed (sect_code, faith_code, name, description, origin, region, symbol, sort_order) VALUES
    ('SECT_STAR_RITES_SCHOLARS', 'STAR_RITES',
     '星算师团',
     '以浑天仪与算筹解读星轨的学院派，主张命运可推算而不可篡改，轻视秘仪与梦境启示。',
     '观星之城学院区的历法改革运动，由三代星算师共同奠定。',
     '观星之城学院区、星算塔、历法司', '铜制浑天仪与银算筹', 1),
    ('SECT_STAR_RITES_NIGHTWATCH', 'STAR_RITES',
     '夜巡秘会',
     '夜巡者结社演化出的隐秘支派，认为星图只在黑夜显现，借梦境与禁书窥探未被记录的命运。',
     '源自观星之城密档馆的夜巡值房，后吸纳织梦者遗脉。',
     '密档馆、夜巡街区、地下观星室', '黑曜星盘与夜行斗篷', 2),
    ('SECT_STAR_RITES_OATHKEEPERS', 'STAR_RITES',
     '星辉守誓者',
     '将星盘预言用于守护社群的武装教派，纪律严明，视护教为对星辰的第一义务。',
     '星辰海岸要塞的守军在星陨之战后立誓结社。',
     '星辰海岸要塞、卫戍区、边境哨塔', '银盾与七芒星徽', 3),
    ('SECT_FLAME_COVENANT_ASCETICS', 'FLAME_COVENANT',
     '熔心苦修会',
     '主张火焰先净化自身再审判他人，摒弃血祭与权位，以静修和克制守护圣焰。',
     '熔炉要塞静修院的一群祭司从律典中读出苦修之路。',
     '熔炉要塞静修院、火山高塔、灰烬旷野', '无焰灯芯与黑石念珠', 1),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'FLAME_COVENANT',
     '灰烬审判庭',
     '以成文律典治世的审判派，强调程序与证据，对狂热与私刑同样警惕。',
     '火山城邦审判庭将历代神谕汇编为可援引的律条。',
     '火山城邦审判庭、律法档案馆、熔炉要塞', '灰烬天平与铁律卷轴', 2),
    ('SECT_FLAME_COVENANT_REVELATION', 'FLAME_COVENANT',
     '燃焰启示派',
     '末世论的激进支派，相信审判已临近，以幻象、献祭与巡礼迎接焚尽后的新世界。',
     '火山裂隙前的先知群体据此前赴后继地巡礼。',
     '火山裂隙营地、末日巡礼道、裂隙圣所', '燃烧荆冠与裂焰旗', 3),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'WILD_WIND',
     '祖灵守颂者',
     '专司祖灵谱系与口传颂歌的氏族长老集团，重视血统、誓约与长辈权威。',
     '祖灵高地的守颂人将散落的谱系颂编为氏族共诵之词。',
     '祖灵高地、氏族长屋、祖坟祭台', '骨铃与祖灵图腾柱', 1),
    ('SECT_WILD_WIND_HUNTERS', 'WILD_WIND',
     '逐风游猎团',
     '以游猎和劫掠为荣的草原战团，奉风为最快的神灵，崇尚速度与战利品。',
     '逐风草原的猎队在不同季节结盟又解散，逐渐形成自己的祭仪。',
     '逐风草原、游牧营地、季节性猎场', '风羽长矛与狼牙项链', 2),
    ('SECT_WILD_WIND_SEASONAL', 'WILD_WIND',
     '季轮祭司团',
     '追随四季轮转的祭司团体，主张与大地之灵和谐共处，节制欲望、不争一时。',
     '河谷部落的祭司依季轮祭仪划分四时职责，世代相承。',
     '季轮祭坛、河谷营地、迁徙驿站', '四色轮环与青草花冠', 3);

    INSERT INTO t_faith_sect (faith_id, code, name, description, origin, region, symbol, sort_order)
    SELECT f.id, s.sect_code, s.name, s.description, s.origin, s.region, s.symbol, s.sort_order
    FROM tmp_sect_seed s
    JOIN t_faith f ON f.code = s.faith_code
    WHERE NOT EXISTS (SELECT 1 FROM t_faith_sect existing WHERE existing.code = s.sect_code);

    -- 认可经典：按全局经典库标题引用，同一经典可被多派系认可
    DROP TEMPORARY TABLE IF EXISTS tmp_sect_seed_classic;
    CREATE TEMPORARY TABLE tmp_sect_seed_classic (
        sect_code VARCHAR(64) NOT NULL,
        classic_title VARCHAR(200) NOT NULL,
        sort_order INT NOT NULL
    ) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
    INSERT INTO tmp_sect_seed_classic (sect_code, classic_title, sort_order) VALUES
    ('SECT_STAR_RITES_SCHOLARS', '星轨秘典', 1),
    ('SECT_STAR_RITES_SCHOLARS', '八芒星盘图说', 2),
    ('SECT_STAR_RITES_SCHOLARS', '星尘年表', 3),
    ('SECT_STAR_RITES_SCHOLARS', '诸神谱系考', 4),
    ('SECT_STAR_RITES_NIGHTWATCH', '夜巡仪轨', 1),
    ('SECT_STAR_RITES_NIGHTWATCH', '织梦者启示录', 2),
    ('SECT_STAR_RITES_NIGHTWATCH', '秘仪禁书目录', 3),
    ('SECT_STAR_RITES_NIGHTWATCH', '诸神谱系考', 4),
    ('SECT_STAR_RITES_OATHKEEPERS', '星轨秘典', 1),
    ('SECT_STAR_RITES_OATHKEEPERS', '星尘年表', 2),
    ('SECT_STAR_RITES_OATHKEEPERS', '圣徽象征释义', 3),
    ('SECT_FLAME_COVENANT_ASCETICS', '黑曜石圣约', 1),
    ('SECT_FLAME_COVENANT_ASCETICS', '净化之焰仪轨', 2),
    ('SECT_FLAME_COVENANT_ASCETICS', '熔心神谕录', 3),
    ('SECT_FLAME_COVENANT_ASH_COURT', '熔火律典', 1),
    ('SECT_FLAME_COVENANT_ASH_COURT', '黑曜石圣约', 2),
    ('SECT_FLAME_COVENANT_ASH_COURT', '末日审判书', 3),
    ('SECT_FLAME_COVENANT_ASH_COURT', '圣徽象征释义', 4),
    ('SECT_FLAME_COVENANT_REVELATION', '末日审判书', 1),
    ('SECT_FLAME_COVENANT_REVELATION', '熔心神谕录', 2),
    ('SECT_FLAME_COVENANT_REVELATION', '净化之焰仪轨', 3),
    ('SECT_FLAME_COVENANT_REVELATION', '秘仪禁书目录', 4),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', '祖灵谱系颂', 1),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', '风羽口传集', 2),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', '骨铃箴言', 3),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', '大地之灵颂歌', 4),
    ('SECT_WILD_WIND_HUNTERS', '风羽口传集', 1),
    ('SECT_WILD_WIND_HUNTERS', '骨铃箴言', 2),
    ('SECT_WILD_WIND_HUNTERS', '季轮祭仪', 3),
    ('SECT_WILD_WIND_SEASONAL', '季轮祭仪', 1),
    ('SECT_WILD_WIND_SEASONAL', '大地之灵颂歌', 2),
    ('SECT_WILD_WIND_SEASONAL', '风羽口传集', 3);

    INSERT INTO t_faith_sect_classic_link (sect_id, classic_id, sort_order)
    SELECT sec.id, c.id, sc.sort_order
    FROM tmp_sect_seed_classic sc
    JOIN t_faith_sect sec ON sec.code = sc.sect_code
    JOIN t_faith_classic c ON c.title = sc.classic_title
    WHERE NOT EXISTS (
        SELECT 1 FROM t_faith_sect_classic_link existing
        WHERE existing.sect_id = sec.id AND existing.classic_id = c.id
    );

    -- 派系组织：按选项 code 引用全局库（四大类各取符合立场的条目）
    DROP TEMPORARY TABLE IF EXISTS tmp_sect_seed_doctrine;
    CREATE TEMPORARY TABLE tmp_sect_seed_doctrine (
        sect_code VARCHAR(64) NOT NULL,
        doctrine_code VARCHAR(64) NOT NULL
    ) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
    INSERT INTO tmp_sect_seed_doctrine (sect_code, doctrine_code) VALUES
    ('SECT_STAR_RITES_SCHOLARS', 'JUST_WAR'),
    ('SECT_STAR_RITES_SCHOLARS', 'MAGIC_FOSTER'),
    ('SECT_STAR_RITES_SCHOLARS', 'ALL_CLERGY'),
    ('SECT_STAR_RITES_SCHOLARS', 'DECENTRALIZED'),
    ('SECT_STAR_RITES_SCHOLARS', 'OFFERING'),
    ('SECT_STAR_RITES_SCHOLARS', 'MODERATION'),
    ('SECT_STAR_RITES_SCHOLARS', 'REINCARNATION'),
    ('SECT_STAR_RITES_SCHOLARS', 'MONOGAMY'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'PACIFISM'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'MAGIC_FOSTER'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'FEMALE_CLERGY'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'MYSTIC_CIRCLE'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'NO_SACRIFICE'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'INDULGENCE'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'REINCARNATION'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'FREE_UNION'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'JUST_WAR'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'MAGIC_TOLERATE'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'MALE_CLERGY'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'CENTRALIZED'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'OFFERING'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'ASCETICISM'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'ETERNAL_JUDGMENT'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'MONOGAMY'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'PACIFISM'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'MAGIC_BAN'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'ALL_CLERGY'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'DECENTRALIZED'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'NO_SACRIFICE'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'ASCETICISM'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'ETERNAL_JUDGMENT'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'MONOGAMY'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'JUST_WAR'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'MAGIC_TOLERATE'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'MALE_CLERGY'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'CENTRALIZED'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'OFFERING'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'MODERATION'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'ETERNAL_JUDGMENT'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'MONOGAMY'),
    ('SECT_FLAME_COVENANT_REVELATION', 'HOLY_WAR'),
    ('SECT_FLAME_COVENANT_REVELATION', 'MAGIC_FOSTER'),
    ('SECT_FLAME_COVENANT_REVELATION', 'FEMALE_CLERGY'),
    ('SECT_FLAME_COVENANT_REVELATION', 'MYSTIC_CIRCLE'),
    ('SECT_FLAME_COVENANT_REVELATION', 'BLOOD_SACRIFICE'),
    ('SECT_FLAME_COVENANT_REVELATION', 'INDULGENCE'),
    ('SECT_FLAME_COVENANT_REVELATION', 'ETERNAL_JUDGMENT'),
    ('SECT_FLAME_COVENANT_REVELATION', 'FREE_UNION'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'JUST_WAR'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'MAGIC_TOLERATE'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'MALE_CLERGY'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'DECENTRALIZED'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'OFFERING'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'MODERATION'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'ANCESTOR_WORSHIP'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'MONOGAMY'),
    ('SECT_WILD_WIND_HUNTERS', 'HOLY_WAR'),
    ('SECT_WILD_WIND_HUNTERS', 'MAGIC_TOLERATE'),
    ('SECT_WILD_WIND_HUNTERS', 'ALL_CLERGY'),
    ('SECT_WILD_WIND_HUNTERS', 'DECENTRALIZED'),
    ('SECT_WILD_WIND_HUNTERS', 'BLOOD_SACRIFICE'),
    ('SECT_WILD_WIND_HUNTERS', 'INDULGENCE'),
    ('SECT_WILD_WIND_HUNTERS', 'TENET_EB621AD22F15'),
    ('SECT_WILD_WIND_HUNTERS', 'POLYGAMY'),
    ('SECT_WILD_WIND_SEASONAL', 'PACIFISM'),
    ('SECT_WILD_WIND_SEASONAL', 'MAGIC_FOSTER'),
    ('SECT_WILD_WIND_SEASONAL', 'FEMALE_CLERGY'),
    ('SECT_WILD_WIND_SEASONAL', 'DECENTRALIZED'),
    ('SECT_WILD_WIND_SEASONAL', 'NO_SACRIFICE'),
    ('SECT_WILD_WIND_SEASONAL', 'ASCETICISM'),
    ('SECT_WILD_WIND_SEASONAL', 'REINCARNATION'),
    ('SECT_WILD_WIND_SEASONAL', 'FREE_UNION');

    INSERT INTO t_faith_doctrine_link (sect_id, faith_id, doctrine_id)
    SELECT sec.id, sec.faith_id, d.id
    FROM tmp_sect_seed_doctrine sd
    JOIN t_faith_sect sec ON sec.code = sd.sect_code
    JOIN t_faith_doctrine d ON d.code = sd.doctrine_code
    WHERE NOT EXISTS (
        SELECT 1 FROM t_faith_doctrine_link existing
        WHERE existing.sect_id = sec.id AND existing.doctrine_id = d.id
    );

    -- 价值观：通用轴 + 所属信仰特有轴
    DROP TEMPORARY TABLE IF EXISTS tmp_sect_seed_value;
    CREATE TEMPORARY TABLE tmp_sect_seed_value (
        sect_code VARCHAR(64) NOT NULL,
        axis_code VARCHAR(64) NOT NULL,
        option_code VARCHAR(32) NOT NULL
    ) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
    INSERT INTO tmp_sect_seed_value (sect_code, axis_code, option_code) VALUES
    ('SECT_STAR_RITES_SCHOLARS', 'TEACHING_INSPIRATION', 'EXTREME_A'),
    ('SECT_STAR_RITES_SCHOLARS', 'INNOVATION_TRADITION', 'MODERATE_A'),
    ('SECT_STAR_RITES_SCHOLARS', 'SPIRITUAL_SECULAR', 'NEUTRAL'),
    ('SECT_STAR_RITES_SCHOLARS', 'FAITH_ORTHODOXY', 'MODERATE_B'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'TEACHING_INSPIRATION', 'EXTREME_B'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'SPIRITUAL_SECULAR', 'EXTREME_A'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'RESTRAINT_FREEDOM', 'MODERATE_B'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'FAITH_ORTHODOXY', 'EXTREME_B'),
    ('SECT_STAR_RITES_NIGHTWATCH', 'MONISTIC_PLURALISTIC', 'MODERATE_B'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'OFFENSE_DEFENSE', 'MODERATE_A'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'RESTRAINT_FREEDOM', 'MODERATE_A'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'MORAL_LAW', 'MODERATE_B'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'FAITH_ORTHODOXY', 'EXTREME_A'),
    ('SECT_STAR_RITES_OATHKEEPERS', 'SPIRITUAL_SECULAR', 'MODERATE_A'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'SPIRITUAL_SECULAR', 'EXTREME_A'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'FAITH_ZEAL', 'MODERATE_A'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'RESTRAINT_FREEDOM', 'EXTREME_A'),
    ('SECT_FLAME_COVENANT_ASCETICS', 'MORAL_LAW', 'MODERATE_A'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'MORAL_LAW', 'EXTREME_B'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'RESTRAINT_FREEDOM', 'EXTREME_A'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'FAITH_ZEAL', 'MODERATE_B'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'OFFENSE_DEFENSE', 'MODERATE_B'),
    ('SECT_FLAME_COVENANT_ASH_COURT', 'TEACHING_INSPIRATION', 'MODERATE_A'),
    ('SECT_FLAME_COVENANT_REVELATION', 'FAITH_ZEAL', 'EXTREME_A'),
    ('SECT_FLAME_COVENANT_REVELATION', 'OFFENSE_DEFENSE', 'EXTREME_A'),
    ('SECT_FLAME_COVENANT_REVELATION', 'AMITY_BELLIGERENCE', 'EXTREME_B'),
    ('SECT_FLAME_COVENANT_REVELATION', 'RESTRAINT_FREEDOM', 'EXTREME_B'),
    ('SECT_FLAME_COVENANT_REVELATION', 'TEACHING_INSPIRATION', 'EXTREME_B'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'INDIVIDUAL_COLLECTIVE', 'MODERATE_B'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'INNOVATION_TRADITION', 'EXTREME_B'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'MORAL_LAW', 'MODERATE_A'),
    ('SECT_WILD_WIND_ANCESTOR_KEEPERS', 'TEACHING_INSPIRATION', 'MODERATE_A'),
    ('SECT_WILD_WIND_HUNTERS', 'OFFENSE_DEFENSE', 'EXTREME_A'),
    ('SECT_WILD_WIND_HUNTERS', 'AMITY_BELLIGERENCE', 'MODERATE_B'),
    ('SECT_WILD_WIND_HUNTERS', 'RESTRAINT_FREEDOM', 'EXTREME_B'),
    ('SECT_WILD_WIND_HUNTERS', 'INDIVIDUAL_COLLECTIVE', 'MODERATE_A'),
    ('SECT_WILD_WIND_HUNTERS', 'INNOVATION_TRADITION', 'MODERATE_B'),
    ('SECT_WILD_WIND_SEASONAL', 'SPIRITUAL_SECULAR', 'MODERATE_A'),
    ('SECT_WILD_WIND_SEASONAL', 'INNOVATION_TRADITION', 'NEUTRAL'),
    ('SECT_WILD_WIND_SEASONAL', 'MONISTIC_PLURALISTIC', 'MODERATE_B'),
    ('SECT_WILD_WIND_SEASONAL', 'AMITY_BELLIGERENCE', 'EXTREME_A'),
    ('SECT_WILD_WIND_SEASONAL', 'QUALITY_QUANTITY', 'NEUTRAL');

    INSERT INTO t_faith_value (sect_id, faith_id, axis_id, option_id)
    SELECT sec.id, sec.faith_id, a.id, o.id
    FROM tmp_sect_seed_value sv
    JOIN t_faith_sect sec ON sec.code = sv.sect_code
    JOIN t_value_axis a ON a.code = sv.axis_code
    JOIN t_value_option o ON o.axis_id = a.id AND o.code = sv.option_code
    WHERE NOT EXISTS (
        SELECT 1 FROM t_faith_value existing
        WHERE existing.sect_id = sec.id AND existing.axis_id = a.id
    );

    DROP TEMPORARY TABLE IF EXISTS tmp_sect_seed;
    DROP TEMPORARY TABLE IF EXISTS tmp_sect_seed_classic;
    DROP TEMPORARY TABLE IF EXISTS tmp_sect_seed_doctrine;
    DROP TEMPORARY TABLE IF EXISTS tmp_sect_seed_value;
END$$
DELIMITER ;

CALL migrate_faith_sect_seed();
DROP PROCEDURE migrate_faith_sect_seed;

-- 供核对：SELECT f.name, COUNT(*) FROM t_faith_sect s JOIN t_faith f ON f.id = s.faith_id GROUP BY f.id;
