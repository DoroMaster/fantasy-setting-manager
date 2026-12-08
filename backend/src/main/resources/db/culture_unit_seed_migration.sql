-- ============================================
-- 文化特有训练操典与制造图纸种子（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot fantasy_world < culture_unit_seed_migration.sql
--
-- 规则：
--   1. 每条内容以 unlock_type='CULTURE' + unlock_node_id=对应文化ID 作为解锁需求，
--      阵营须引用该文化且态度为「官方」或「认可」时才能使用。
--   2. 按稳定 code 判重，已存在的条目不覆盖，脚本可重复执行。
--   3. 文化按名称匹配；若某文化不存在，则该文化的条目自动跳过。
--   4. 技能 ID 与名称列保持一致，装备类型 / 类别取装备类型树第二级类别。
--   5. 说明解释名称本身的含义与内容，不写结构性元信息。
-- ============================================

USE fantasy_world;

-- 1. 文化特有训练操典
INSERT INTO t_drill
    (code, name, description, era, unlock_type, unlock_node_id,
     weapon_type, armor_type, equip_category_map, skills, skill_ids, equip_slots, tag_ids, sort_order)
SELECT v.code, v.name, v.description, v.era, 'CULTURE', c.id,
       v.weapon_type, v.armor_type, v.equip_category_map, v.skills, v.skill_ids, v.equip_slots, v.tag_ids, v.sort_order
FROM (
    SELECT 'CULTURE_DRILL_CITY_CONTRACT' AS code, '城邦契约文化' AS culture_name, '契约民兵操典' AS name, '以长矛与契印盾构成的城防民兵框架，强调结阵推进与守约不退。' AS description, 'CITY_STATE' AS era, '["长矛"]' AS weapon_type, '["盾牌"]' AS armor_type, '{"武器":["长矛"],"护甲":["盾牌"]}' AS equip_category_map, '["结阵","坚守"]' AS skills, '[16,10]' AS skill_ids, '["武器","护甲"]' AS equip_slots, '[1,10]' AS tag_ids, 110 AS sort_order
    UNION ALL SELECT 'CULTURE_DRILL_WIND_RIDER', '荒野逐风文化', '逐风游骑操典', '以骑射与侦察为核心的迁徙骑队框架，强调机动追猎与口头传令。', 'TRIBE', '["弓箭"]', '["轻甲"]', '{"武器":["弓箭"],"护甲":["轻甲"]}', '["骑射","侦察"]', '[2,8]', '["武器","护甲"]', '[2,3,5]', 120
    UNION ALL SELECT 'CULTURE_DRILL_MINE_GUILD', '地底矿脉文化', '矿脉工匠操典', '以短剑与工械构成的矿工护卫框架，强调坑道抢修与协同防守。', 'CITY_STATE', '["单手剑"]', '["轻甲"]', '{"武器":["单手剑"],"护甲":["轻甲"],"道具":["工具"]}', '["工程抢修","坚守"]', '[11,10]', '["武器","护甲","道具"]', '[1,7]', 130
    UNION ALL SELECT 'CULTURE_DRILL_STAR_RITE', '星辰秘仪文化', '星仪秘法操典', '以法杖与星辉仪轨构成的隐修施法框架，强调观星占兆与召唤星灵。', 'CITY_STATE', '["法杖"]', '["轻甲"]', '{"武器":["法杖"],"护甲":["轻甲"]}', '["施法","召唤"]', '[6,15]', '["武器","护甲"]', '[4,9]', 140
    UNION ALL SELECT 'CULTURE_DRILL_GUILD_CONTRACT', '行会契约亚文化', '行会账房护卫操典', '以长矛与账柜盾构成的行会护卫框架，强调护送账册与按契守位。', 'CITY_STATE', '["长矛"]', '["盾牌"]', '{"武器":["长矛"],"护甲":["盾牌"]}', '["坚守","号令"]', '[10,12]', '["武器","护甲"]', '[1,10]', 150
    UNION ALL SELECT 'CULTURE_DRILL_WOOD_WHISPER', '暮森木语文化', '木语巡林操典', '以弓箭与林径隐蔽构成的巡林框架，强调循迹侦察与不伤祖林。', 'TRIBE', '["弓箭"]', '["轻甲"]', '{"武器":["弓箭"],"护甲":["轻甲"]}', '["林间隐蔽","侦察"]', '[20,8]', '["武器","护甲"]', '[3,5]', 160
    UNION ALL SELECT 'CULTURE_DRILL_OCEAN_VOYAGE', '沧澜远洋文化', '远洋舟师操典', '以长矛与弓箭构成的远洋舟师框架，强调星象导航与共航号令。', 'CITY_STATE', '["长矛"]', '["轻甲"]', '{"武器":["长矛","弓箭"],"护甲":["轻甲"]}', '["侦察","号令"]', '[8,12]', '["武器","护甲"]', '[1,3,8]', 170
    UNION ALL SELECT 'CULTURE_DRILL_TIDE_PORT', '海疆潮汛文化', '潮汛港卫操典', '以长矛与港门盾构成的港卫框架，强调按潮汛换防与拒潮守埠。', 'CITY_STATE', '["长矛"]', '["盾牌"]', '{"武器":["长矛"],"护甲":["盾牌"]}', '["坚守","招架"]', '[10,4]', '["武器","护甲"]', '[1,10]', 180
    UNION ALL SELECT 'CULTURE_DRILL_FORGE_FIRE', '焰峰炉火文化', '炉火锻工操典', '以战锤与炉边护具构成的锻工战斗框架，强调破甲锤炼与临阵抢修。', 'CITY_STATE', '["单手剑"]', '["重甲"]', '{"武器":["单手剑"],"护甲":["重甲"],"道具":["工具"]}', '["破甲","工程抢修"]', '[13,11]', '["武器","护甲","道具"]', '[1,6,7]', 190
    UNION ALL SELECT 'CULTURE_DRILL_RIDGE_NAV', '翠脊海岭文化', '海岭领航操典', '以弓箭与海岭图具构成的领航框架，强调洋脊辨位与潮汐侦察。', 'CITY_STATE', '["弓箭"]', '["轻甲"]', '{"武器":["弓箭"],"护甲":["轻甲"],"道具":["工具"]}', '["侦察","号令"]', '[8,12]', '["武器","护甲","道具"]', '[3,5,8]', 200
    UNION ALL SELECT 'CULTURE_DRILL_FIELD_CONTRACT', '苍野契约文化', '田契乡勇操典', '以长矛与田契盾构成的乡勇框架，强调田垄结阵与谷仓互济。', 'CITY_STATE', '["长矛"]', '["盾牌"]', '{"武器":["长矛"],"护甲":["盾牌"]}', '["结阵","坚守"]', '[16,10]', '["武器","护甲"]', '[1,10]', 210
    UNION ALL SELECT 'CULTURE_DRILL_DESERT_CARAVAN', '赤沙旱商文化', '驼队护卫操典', '以弓箭与沙行长矛构成的商队护卫框架，强调侧翼骑射与闪避突围。', 'CITY_STATE', '["弓箭"]', '["轻甲"]', '{"武器":["弓箭","长矛"],"护甲":["轻甲"]}', '["骑射","闪避"]', '[2,14]', '["武器","护甲"]', '[2,3,5]', 220
    UNION ALL SELECT 'CULTURE_DRILL_IRON_PEAK', '铁峰山岳文化', '铁峰关卫操典', '以长矛与重盾构成的隘关守卫框架，强调据险坚守与盾墙推进。', 'CITY_STATE', '["长矛"]', '["重甲"]', '{"武器":["长矛"],"护甲":["重甲","盾牌"]}', '["盾墙","坚守"]', '[3,10]', '["武器","护甲"]', '[1,6,10]', 230
    UNION ALL SELECT 'CULTURE_DRILL_SILVER_LAKE', '银湖泽国文化', '泽国舟猎操典', '以弓箭与湖上长矛构成的水乡猎队框架，强调芦苇伏击与舟间协同。', 'TRIBE', '["弓箭"]', '["轻甲"]', '{"武器":["弓箭","长矛"],"护甲":["轻甲"]}', '["侦察","伏击"]', '[8,9]', '["武器","护甲"]', '[3,5,8]', 240
    UNION ALL SELECT 'CULTURE_DRILL_FROST_HUNT', '霜原寒居文化', '霜原雪猎操典', '以猎弓与雪行长矛构成的寒地猎队框架，强调雪地生存与静默伏击。', 'TRIBE', '["弓箭"]', '["轻甲"]', '{"武器":["弓箭","长矛"],"护甲":["轻甲"]}', '["野外生存","伏击"]', '[19,9]', '["武器","护甲"]', '[3,5]', 250
    UNION ALL SELECT 'CULTURE_DRILL_ICE_CROWN', '冰冠雪猎亚文化', '冰冠追猎操典', '以猎弓与雪镜构成的冰冠追猎框架，强调循雪迹侦察与寒季猎场轮守。', 'TRIBE', '["弓箭"]', '["轻甲"]', '{"武器":["弓箭"],"护甲":["轻甲"]}', '["野外生存","侦察"]', '[19,8]', '["武器","护甲"]', '[3,5]', 260
    UNION ALL SELECT 'CULTURE_DRILL_ISLE_VOYAGE', '孤屿远航亚文化', '孤屿帆卫操典', '以长矛与旧帆盾构成的岛航护卫框架，强调星路侦察与孤舟号令。', 'CITY_STATE', '["长矛"]', '["盾牌"]', '{"武器":["长矛","弓箭"],"护甲":["盾牌"]}', '["侦察","号令"]', '[8,12]', '["武器","护甲"]', '[1,3,8]', 270
    UNION ALL SELECT 'CULTURE_DRILL_FROZEN_SOIL', '寒疆冻土亚文化', '冻土守火操典', '以长矛与火塘盾构成的冻土守村框架，强调轮换守火与窖藏坚守。', 'TRIBE', '["长矛"]', '["盾牌"]', '{"武器":["长矛"],"护甲":["盾牌"]}', '["坚守","野外生存"]', '[10,19]', '["武器","护甲"]', '[1,10]', 280
    UNION ALL SELECT 'CULTURE_DRILL_ABYSS_DIVE', '幽渊潜航亚文化', '幽渊潜行操典', '以短剑与潜航具构成的深潜框架，强调暗流侦察与悄声闪避。', 'CITY_STATE', '["单手剑"]', '["轻甲"]', '{"武器":["单手剑"],"护甲":["轻甲"],"道具":["工具"]}', '["侦察","闪避"]', '[8,14]', '["武器","护甲","道具"]', '[5,9]', 290
    UNION ALL SELECT 'CULTURE_DRILL_BAMBOO_RETREAT', '幽篁隐修亚文化', '幽篁静观操典', '以法杖与竹简符构成的林中隐修框架，强调静观侦察与低语施法。', 'CITY_STATE', '["法杖"]', '["轻甲"]', '{"武器":["法杖"],"护甲":["轻甲"]}', '["施法","侦察"]', '[6,8]', '["武器","护甲"]', '[4,5,9]', 300
    UNION ALL SELECT 'CULTURE_DRILL_STAR_TIDE', '星脊观潮亚文化', '星脊观潮操典', '以弓箭与潮时板构成的观潮框架，强调按时令侦察与航期号令。', 'CITY_STATE', '["弓箭"]', '["轻甲"]', '{"武器":["弓箭"],"护甲":["轻甲"],"道具":["工具"]}', '["侦察","号令"]', '[8,12]', '["武器","护甲","道具"]', '[3,5,8]', 310
    UNION ALL SELECT 'CULTURE_DRILL_SUNKEN_NIGHT', '沉星夜航亚文化', '沉星夜航操典', '以长矛与夜航灯构成的夜航框架，强调灯火辨位与静默绕行。', 'CITY_STATE', '["长矛"]', '["轻甲"]', '{"武器":["长矛","弓箭"],"护甲":["轻甲"]}', '["侦察","闪避"]', '[8,14]', '["武器","护甲"]', '[3,5,8]', 320
    UNION ALL SELECT 'CULTURE_DRILL_ASH_CAST', '焦土熔铸亚文化', '焦土熔铸操典', '以战锤与熔铸护具构成的灰原锻工框架，强调黑曜破甲与炉火抢修。', 'CITY_STATE', '["单手剑"]', '["重甲"]', '{"武器":["单手剑"],"护甲":["重甲"],"道具":["工具"]}', '["破甲","工程抢修"]', '[13,11]', '["武器","护甲","道具"]', '[1,6,7]', 330
    UNION ALL SELECT 'CULTURE_DRILL_STONE_CARVE', '玄峰石刻亚文化', '玄峰碑卫操典', '以长矛与碑盾构成的崖壁守卫框架，强调碑誓结阵与石阶坚守。', 'CITY_STATE', '["长矛"]', '["重甲"]', '{"武器":["长矛"],"护甲":["重甲","盾牌"]}', '["结阵","坚守"]', '[16,10]', '["武器","护甲"]', '[1,6,10]', 340
    UNION ALL SELECT 'CULTURE_DRILL_FOREST_TRAIL', '翠林猎径亚文化', '翠林猎径操典', '以弓箭与药草囊构成的林缘猎采框架，强调兽径伏击与取之有度。', 'TRIBE', '["弓箭"]', '["轻甲"]', '{"武器":["弓箭"],"护甲":["轻甲"],"道具":["消耗品"]}', '["林间隐蔽","伏击"]', '[20,9]', '["武器","护甲","道具"]', '[3,5]', 350
    UNION ALL SELECT 'CULTURE_DRILL_GOLDEN_FIELD', '金穗田畴亚文化', '金穗田勇操典', '以长矛与谷仓盾构成的田畴乡勇框架，强调节气轮值与田契结阵。', 'CITY_STATE', '["长矛"]', '["盾牌"]', '{"武器":["长矛"],"护甲":["盾牌"]}', '["结阵","坚守"]', '[16,10]', '["武器","护甲"]', '[1,10]', 360
    UNION ALL SELECT 'CULTURE_DRILL_COPPER_FORGE', '铜丘锻冶亚文化', '铜丘锻冶操典', '以战锤与成色护具构成的矿丘锻冶框架，强调火候把控与招架反击。', 'CITY_STATE', '["单手剑"]', '["重甲"]', '{"武器":["单手剑"],"护甲":["重甲"],"道具":["工具"]}', '["招架","工程抢修"]', '[4,11]', '["武器","护甲","道具"]', '[1,6,7]', 370
    UNION ALL SELECT 'CULTURE_DRILL_SILVER_SALT', '银湾盐港亚文化', '盐港巡卫操典', '以长矛与盐引盾构成的盐港巡卫框架，强调泊位守约与潮汐招架。', 'CITY_STATE', '["长矛"]', '["盾牌"]', '{"武器":["长矛"],"护甲":["盾牌"]}', '["坚守","招架"]', '[10,4]', '["武器","护甲"]', '[1,10]', 380
    UNION ALL SELECT 'CULTURE_DRILL_MIRROR_FISH', '镜湖渔歌亚文化', '镜湖渔歌操典', '以鱼叉长矛与歌册构成的渔村自卫框架，强调水情侦察与共网互济。', 'TRIBE', '["长矛"]', '["轻甲"]', '{"武器":["长矛","弓箭"],"护甲":["轻甲"]}', '["侦察","野外生存"]', '[8,19]', '["武器","护甲"]', '[3,5,8]', 390
    UNION ALL SELECT 'CULTURE_DRILL_RIVER_BARGE', '长河舟楫亚文化', '长河舟队操典', '以长矛与河埠盾构成的河运舟队框架，强调舟队号令与浅滩侦察。', 'CITY_STATE', '["长矛"]', '["盾牌"]', '{"武器":["长矛","弓箭"],"护甲":["盾牌"]}', '["号令","侦察"]', '[12,8]', '["武器","护甲"]', '[1,3,8]', 400
    UNION ALL SELECT 'CULTURE_DRILL_DRAGON_RIDGE_SEA', '龙脊海岭亚文化', '龙脊洋脊操典', '以弓箭与脊线板构成的洋脊航行框架，强调脊线辨位与潮声号令。', 'CITY_STATE', '["弓箭"]', '["轻甲"]', '{"武器":["弓箭"],"护甲":["轻甲"],"道具":["工具"]}', '["侦察","号令"]', '[8,12]', '["武器","护甲","道具"]', '[3,5,8]', 410
    UNION ALL SELECT 'CULTURE_DRILL_DRAGON_PASS', '龙脊隘守亚文化', '龙脊关约操典', '以长矛与关约重盾构成的山口守军框架，强调关在人在与盾墙拒守。', 'CITY_STATE', '["长矛"]', '["重甲"]', '{"武器":["长矛"],"护甲":["重甲","盾牌"]}', '["盾墙","坚守"]', '[3,10]', '["武器","护甲"]', '[1,6,10]', 420
) v
JOIN t_culture c ON c.name = v.culture_name
WHERE NOT EXISTS (SELECT 1 FROM t_drill d WHERE d.code = v.code);

-- 2. 文化特有制造图纸
INSERT INTO t_blueprint
    (code, name, type, description, era, unlock_type, unlock_node_id,
     output_name, output_category, energy, material, equip_slots, equip_category_map,
     skills, skill_ids, resources, tag_ids, sort_order)
SELECT v.code, v.name, v.type, v.description, v.era, 'CULTURE', c.id,
       v.output_name, v.output_category, v.energy, v.material, v.equip_slots, v.equip_category_map,
       v.skills, v.skill_ids, v.resources, v.tag_ids, v.sort_order
FROM (
    SELECT 'CULTURE_BP_CITY_CONTRACT' AS code, '城邦契约文化' AS culture_name, '律令盾牌图纸' AS name, 'EQUIPMENT' AS type, '以铁木叠层压制的议事厅盾牌，正面刻有可查验的契约条文。' AS description, 'CITY_STATE' AS era, '律令盾牌' AS output_name, '盾牌' AS output_category, '' AS energy, '' AS material, '[]' AS equip_slots, '{}' AS equip_category_map, '[]' AS skills, '[]' AS skill_ids, '[{"code":"IRON_ORE","name":"铁矿","amount":12},{"code":"TIMBER","name":"木材","amount":6}]' AS resources, '[]' AS tag_ids, 110 AS sort_order
    UNION ALL SELECT 'CULTURE_BP_WIND_RIDER', '荒野逐风文化', '风羽箭簇图纸', 'EQUIPMENT', '以轻木与燧石打磨的追风箭簇，适合骑射途中快速补给。', 'TRIBE', '风羽箭簇', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":10},{"code":"IRON_ORE","name":"铁矿","amount":3}]', '[3]', 120
    UNION ALL SELECT 'CULTURE_BP_MINE_GUILD', '地底矿脉文化', '矿脉镐图纸', 'EQUIPMENT', '以矮人铁锻成的短柄矿镐，既用于开凿也能在坑道中防身。', 'CITY_STATE', '矿脉镐', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"DWARF_IRON","name":"矮人铁","amount":10},{"code":"TIMBER","name":"木材","amount":4}]', '[7]', 130
    UNION ALL SELECT 'CULTURE_BP_STAR_RITE', '星辰秘仪文化', '星仪守卫图纸', 'UNIT', '以水晶为感知核心、秘银为骨架的星仪守卫，可持法杖并按星轨巡夜。', 'CITY_STATE', '星仪守卫', '构装体', '魔力核心', '秘银骨架', '["能源核心","武器"]', '{"能源核心":["魔力核心"],"武器":["法杖"]}', '["施法"]', '[6]', '[{"code":"CRYSTAL","name":"水晶矿","amount":15},{"code":"MITHRIL","name":"秘银矿","amount":10}]', '[4,11]', 140
    UNION ALL SELECT 'CULTURE_BP_GUILD_CONTRACT', '行会契约亚文化', '契印算筹图纸', 'EQUIPMENT', '以金木混制的行会算筹，每枚都对应一条可核验的账目契印。', 'CITY_STATE', '契印算筹', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"GOLD","name":"金矿","amount":6},{"code":"TIMBER","name":"木材","amount":6}]', '[]', 150
    UNION ALL SELECT 'CULTURE_BP_WOOD_WHISPER', '暮森木语文化', '年轮木盾图纸', 'EQUIPMENT', '取百年树心压制而成的巡林木盾，盾面年轮用来记录植树的誓约。', 'TRIBE', '年轮木盾', '盾牌', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":12},{"code":"GLOW_MOSS","name":"荧光苔","amount":4}]', '[]', 160
    UNION ALL SELECT 'CULTURE_BP_OCEAN_VOYAGE', '沧澜远洋文化', '星航罗盘图纸', 'EQUIPMENT', '以珊瑚刻度与晶石指针制成的远洋罗盘，用于在无岸海域辨认星路。', 'CITY_STATE', '星航罗盘', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"CORAL","name":"珊瑚","amount":6},{"code":"GOLD","name":"金矿","amount":6},{"code":"CRYSTAL","name":"水晶矿","amount":2}]', '[8]', 170
    UNION ALL SELECT 'CULTURE_BP_TIDE_PORT', '海疆潮汛文化', '潮信浮标图纸', 'EQUIPMENT', '以木材和珊瑚制成的港道浮标，按潮位升降标示可通行的泊位。', 'CITY_STATE', '潮信浮标', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":10},{"code":"CORAL","name":"珊瑚","amount":5}]', '[8]', 180
    UNION ALL SELECT 'CULTURE_BP_FORGE_FIRE', '焰峰炉火文化', '熔炉傀儡图纸', 'UNIT', '以蒸汽核心驱动、炉铁铸身的锻炉傀儡，能在热场中持续抢修与搬运。', 'INDUSTRIAL', '熔炉傀儡', '构装体', '蒸汽核心', '炉铁躯体', '["能源核心","武器"]', '{"能源核心":["蒸汽核心"],"武器":["单手剑"]}', '["工程抢修"]', '[11]', '[{"code":"IRON_ORE","name":"铁矿","amount":20},{"code":"COAL","name":"煤矿","amount":15}]', '[7,11]', 190
    UNION ALL SELECT 'CULTURE_BP_RIDGE_NAV', '翠脊海岭文化', '洋脊航图图纸', 'EQUIPMENT', '以珊瑚粉与荧光苔绘制的海岭航图，标出洋脊隆起带来的安全航道。', 'CITY_STATE', '洋脊航图', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"CORAL","name":"珊瑚","amount":8},{"code":"GLOW_MOSS","name":"荧光苔","amount":4}]', '[8]', 200
    UNION ALL SELECT 'CULTURE_BP_FIELD_CONTRACT', '苍野契约文化', '谷仓契约简图纸', 'EQUIPMENT', '以木片和金线编成的田契简册，用来记录各户的谷仓份额与互济义务。', 'CITY_STATE', '谷仓契约简', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":10},{"code":"GOLD","name":"金矿","amount":2}]', '[]', 210
    UNION ALL SELECT 'CULTURE_BP_DESERT_CARAVAN', '赤沙旱商文化', '旱商水囊图纸', 'EQUIPMENT', '以盐渍皮革缝制的商道水囊，能在长距离跋涉中减缓水份流失。', 'TRIBE', '旱商水囊', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"SALT","name":"盐","amount":4},{"code":"TIMBER","name":"木材","amount":6}]', '[]', 220
    UNION ALL SELECT 'CULTURE_BP_IRON_PEAK', '铁峰山岳文化', '关隘拒马图纸', 'EQUIPMENT', '以铁包木制成的可拆装拒马，用于迅速封锁山口与关道。', 'CITY_STATE', '关隘拒马', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":14},{"code":"IRON_ORE","name":"铁矿","amount":6}]', '[7]', 230
    UNION ALL SELECT 'CULTURE_BP_SILVER_LAKE', '银湖泽国文化', '镜湖渔筏图纸', 'EQUIPMENT', '以轻木扎制的湖面渔筏，可单人撑行并携带一网渔获。', 'TRIBE', '镜湖渔筏', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":12},{"code":"FISH","name":"鱼获","amount":4}]', '[8]', 240
    UNION ALL SELECT 'CULTURE_BP_FROST_HUNT', '霜原寒居文化', '寒裘猎弓图纸', 'EQUIPMENT', '以冻木与筋角层压而成的寒地猎弓，配皮裘可使弓弦在低温下保持弹性。', 'TRIBE', '寒裘猎弓', '弓箭', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":10},{"code":"IRON_ORE","name":"铁矿","amount":2}]', '[3]', 250
    UNION ALL SELECT 'CULTURE_BP_ICE_CROWN', '冰冠雪猎亚文化', '雪线骨镞图纸', 'EQUIPMENT', '以寒兽骨与鱼胶削成的雪线箭镞，适合在冰原上追踪雪兽。', 'TRIBE', '雪线骨镞', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":6},{"code":"FISH","name":"鱼获","amount":4}]', '[3]', 260
    UNION ALL SELECT 'CULTURE_BP_ISLE_VOYAGE', '孤屿远航亚文化', '旧帆星盘图纸', 'EQUIPMENT', '以旧帆布与铜环制成的简易星盘，供孤屿航者在夜海辨认北方。', 'CITY_STATE', '旧帆星盘', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"CORAL","name":"珊瑚","amount":6},{"code":"GOLD","name":"金矿","amount":4}]', '[8]', 270
    UNION ALL SELECT 'CULTURE_BP_FROZEN_SOIL', '寒疆冻土亚文化', '地窖窖藏图纸', 'EQUIPMENT', '以木石互撑的冻土地窖结构图，说明如何储鱼并轮换守火。', 'TRIBE', '地窖窖藏', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":12},{"code":"FISH","name":"鱼获","amount":6}]', '[]', 280
    UNION ALL SELECT 'CULTURE_BP_ABYSS_DIVE', '幽渊潜航亚文化', '潜航构装图纸', 'UNIT', '以晶石核心供能、深渊晶石壳包裹的潜航构装，可在暗流中安静穿行。', 'CITY_STATE', '潜航构装', '构装体', '晶石核心', '深渊晶石壳', '["能源核心","道具"]', '{"能源核心":["晶石核心"],"道具":["工具"]}', '["侦察","闪避"]', '[8,14]', '[{"code":"ABYSS_CRYSTAL","name":"深渊晶石","amount":12},{"code":"TIMBER","name":"木材","amount":8}]', '[9,11]', 290
    UNION ALL SELECT 'CULTURE_BP_BAMBOO_RETREAT', '幽篁隐修亚文化', '竹简静心符图纸', 'EQUIPMENT', '以竹片和草药汁液制成的静心符，用来在抄经时稳定呼吸与心绪。', 'CITY_STATE', '竹简静心符', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":10},{"code":"HERBS","name":"草药","amount":6}]', '[4]', 300
    UNION ALL SELECT 'CULTURE_BP_STAR_TIDE', '星脊观潮亚文化', '潮时星盘图纸', 'EQUIPMENT', '以水晶刻度和珊瑚指针制成的潮时星盘，把潮时与星位对应起来。', 'CITY_STATE', '潮时星盘', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"CRYSTAL","name":"水晶矿","amount":6},{"code":"CORAL","name":"珊瑚","amount":6}]', '[8]', 310
    UNION ALL SELECT 'CULTURE_BP_SUNKEN_NIGHT', '沉星夜航亚文化', '夜航灯匣图纸', 'EQUIPMENT', '以荧光苔与木匣制成的夜航灯，能在星沉之后标出船队归途。', 'CITY_STATE', '夜航灯匣', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"GLOW_MOSS","name":"荧光苔","amount":8},{"code":"TIMBER","name":"木材","amount":6}]', '[8]', 320
    UNION ALL SELECT 'CULTURE_BP_ASH_CAST', '焦土熔铸亚文化', '黑曜熔炉图纸', 'EQUIPMENT', '以黑曜石砌成的耐酸熔炉，用于焦土火山灰原上的硫磺熔铸。', 'CITY_STATE', '黑曜熔炉', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"OBSIDIAN","name":"黑曜石","amount":10},{"code":"SULFUR","name":"硫磺","amount":8}]', '[7]', 330
    UNION ALL SELECT 'CULTURE_BP_STONE_CARVE', '玄峰石刻亚文化', '誓约石碑图纸', 'EQUIPMENT', '以玄峰黑石凿成的誓约碑，碑面刻痕用来保存谱系与关约。', 'CITY_STATE', '誓约石碑', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"OBSIDIAN","name":"黑曜石","amount":8},{"code":"IRON_ORE","name":"铁矿","amount":6}]', '[]', 340
    UNION ALL SELECT 'CULTURE_BP_FOREST_TRAIL', '翠林猎径亚文化', '药草箭囊图纸', 'EQUIPMENT', '以草药鞣制的猎径箭囊，能标记药草采集点并提醒猎者适可而止。', 'TRIBE', '药草箭囊', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"HERBS","name":"草药","amount":8},{"code":"TIMBER","name":"木材","amount":6}]', '[3]', 350
    UNION ALL SELECT 'CULTURE_BP_GOLDEN_FIELD', '金穗田畴亚文化', '节气田簿图纸', 'EQUIPMENT', '以木浆纸装订的田簿，记录节气、田契与谷仓互济的轮流次序。', 'CITY_STATE', '节气田簿', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":8},{"code":"GOLD","name":"金矿","amount":2}]', '[]', 360
    UNION ALL SELECT 'CULTURE_BP_COPPER_FORGE', '铜丘锻冶亚文化', '成色铜锭图纸', 'EQUIPMENT', '用标准模浇铸的铜锭，成色标记便于师徒间核验锻件来路。', 'CITY_STATE', '成色铜锭', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"IRON_ORE","name":"铁矿","amount":12},{"code":"COAL","name":"煤矿","amount":6}]', '[7]', 370
    UNION ALL SELECT 'CULTURE_BP_SILVER_SALT', '银湾盐港亚文化', '盐引凭牌图纸', 'EQUIPMENT', '以盐渍木片制成的盐引凭牌，记录泊位与盐引的兑换契约。', 'CITY_STATE', '盐引凭牌', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"SALT","name":"盐","amount":8},{"code":"TIMBER","name":"木材","amount":4}]', '[]', 380
    UNION ALL SELECT 'CULTURE_BP_MIRROR_FISH', '镜湖渔歌亚文化', '水情歌册图纸', 'EQUIPMENT', '以渔歌记谱方式编成的水情册，口耳相传即可判断水位与鱼汛。', 'TRIBE', '水情歌册', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":6},{"code":"FISH","name":"鱼获","amount":6}]', '[8]', 390
    UNION ALL SELECT 'CULTURE_BP_RIVER_BARGE', '长河舟楫亚文化', '河埠舟契图纸', 'EQUIPMENT', '以木牌刻录的河埠舟契，写明舟队靠泊次序与让行规则。', 'CITY_STATE', '河埠舟契', '消耗品', '', '', '[]', '{}', '[]', '[]', '[{"code":"TIMBER","name":"木材","amount":8},{"code":"GOLD","name":"金矿","amount":4}]', '[8]', 400
    UNION ALL SELECT 'CULTURE_BP_DRAGON_RIDGE_SEA', '龙脊海岭亚文化', '脊线潮图图纸', 'EQUIPMENT', '以珊瑚线标出洋脊走向、荧光苔标出潮位的海岭航行图。', 'CITY_STATE', '脊线潮图', '工具', '', '', '[]', '{}', '[]', '[]', '[{"code":"CORAL","name":"珊瑚","amount":8},{"code":"GLOW_MOSS","name":"荧光苔","amount":4}]', '[8]', 410
    UNION ALL SELECT 'CULTURE_BP_DRAGON_PASS', '龙脊隘守亚文化', '关约铁牌图纸', 'EQUIPMENT', '以铁片錾刻关约条文的守关令牌，交接关口时凭此核验身份。', 'CITY_STATE', '关约铁牌', '盾牌', '', '', '[]', '{}', '[]', '[]', '[{"code":"IRON_ORE","name":"铁矿","amount":10},{"code":"COAL","name":"煤矿","amount":4}]', '[10]', 420
) v
JOIN t_culture c ON c.name = v.culture_name
WHERE NOT EXISTS (SELECT 1 FROM t_blueprint b WHERE b.code = v.code);
