-- ============================================
-- 角色所属文化迁移脚本（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < character_culture_migration.sql
--
-- 规则：
--   1. 每个角色必须且只能属于一个文化，t_character 增加 culture_id。
--   2. 历史角色统一回填到「城邦契约文化」；若该文化不存在则回填最小文化 ID。
--   3. 回填后列改为 NOT NULL，并建立 culture_id 查询索引。
--   4. 按稳定 code 补入 6 位角色种子，分别绑定不同文化，重复执行不覆盖已有编辑。
-- 脚本链: ... → character_module_migration.sql → character_culture_migration.sql（本脚本）
-- ============================================

USE fantasy_world;

SET @db = 'fantasy_world';

-- 1. 增加 culture_id 列
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character' AND COLUMN_NAME = 'culture_id');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character ADD COLUMN culture_id BIGINT NULL COMMENT ''角色所属文化ID（有且只有一个，来自 t_culture）'' AFTER race_id',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 历史空值回填：优先「城邦契约文化」，否则取当前最小文化 ID
UPDATE t_character
SET culture_id = COALESCE(
    (SELECT id FROM (SELECT id FROM t_culture WHERE name = '城邦契约文化' ORDER BY id LIMIT 1) c1),
    (SELECT MIN(id) FROM (SELECT id FROM t_culture) c2)
)
WHERE culture_id IS NULL;

-- 3. 回填后收紧为必填
SET @sql = 'ALTER TABLE t_character MODIFY COLUMN culture_id BIGINT NOT NULL COMMENT ''角色所属文化ID（有且只有一个，来自 t_culture）''';
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4. 查询索引
SET @c = (SELECT COUNT(*) FROM information_schema.STATISTICS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character' AND INDEX_NAME = 'idx_character_culture');
SET @sql = IF(@c = 0, 'CREATE INDEX idx_character_culture ON t_character (culture_id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ==================== 补充角色种子 ====================

INSERT INTO t_character
(code, name, title, unit_rank, gender, race_id, culture_id, appearance, value_notes, description,
 faction_ids, identity_ids, trait_ids, career_id, legend_id, perk_ids, ambition_id,
 ambition_level, small_goal_completions, final_goal_completed, career_skills, legend_skills, sort_order)
SELECT * FROM (
    SELECT 'CHAR_LYRIA' AS code, '莉薇娅' AS name, '契约庭书记' AS title, 'ELITE' AS unit_rank, '女' AS gender,
           (SELECT id FROM (SELECT id FROM t_race ORDER BY id LIMIT 1) r) AS race_id,
           (SELECT id FROM (SELECT id FROM t_culture WHERE name = '城邦契约文化' ORDER BY id LIMIT 1) c) AS culture_id,
           '深褐长发束在青灰书记冠下，袖口常带着墨迹与火漆封痕。' AS appearance,
           '["契约先于血统","记录即权力"]' AS value_notes,
           '莉薇娅意为「借契约获得庇护的人」，她是契约庭中负责归档誓言与仲裁记录的书记，以谨慎笔锋把口头承诺变成可追溯的秩序。' AS description,
           '[]' AS faction_ids,
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_SCHOLAR') i1),
                      (SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_COURTIER') i2)) AS identity_ids,
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_SHREWD') t1),
                      (SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_CALM') t2)) AS trait_ids,
           (SELECT id FROM t_character_career WHERE code='CAR_COURTIER') AS career_id,
           NULL AS legend_id, '[]' AS perk_ids,
           (SELECT id FROM t_character_ambition WHERE code='AMB_COURT') AS ambition_id,
           1 AS ambition_level, 0 AS small_goal_completions, 0 AS final_goal_completed,
           '{}' AS career_skills, '{}' AS legend_skills, 20 AS sort_order
    UNION ALL
    SELECT 'CHAR_BROM', '布罗姆', '逐风斥候', 'CHAMPION', '男',
           (SELECT id FROM (SELECT id FROM t_race ORDER BY id LIMIT 1) r),
           (SELECT id FROM (SELECT id FROM t_culture WHERE name = '荒野逐风文化' ORDER BY id LIMIT 1) c),
           '风造成灰的短斗篷，腰间挂着骨制风向管与短弓。',
           '["风比城墙诚实","脚步决定边界"]',
           '布罗姆意为「追随风的人」，他是荒野逐风文化中负责探路与预警的斥候，靠风向、足迹与耐心为商队划出安全通道。',
           '[]',
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_ADVENTURER') i1)),
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_BRAVE') t1),
                      (SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_CARELESS') t2)),
           (SELECT id FROM t_character_career WHERE code='CAR_RANGER'),
           NULL, '[]',
           (SELECT id FROM t_character_ambition WHERE code='AMB_TRUTH'),
           2, 1, 0, '{}', '{}', 30
    UNION ALL
    SELECT 'CHAR_DURIN', '杜林', '深脉执炉者', 'ELITE', '男',
           (SELECT id FROM (SELECT id FROM t_race ORDER BY id LIMIT 1) r),
           (SELECT id FROM (SELECT id FROM t_culture WHERE name = '地底矿脉文化' ORDER BY id LIMIT 1) c),
           '矿灰色的粗布罩衫，前臂有常年被炉火烫出的旧疤。',
           '["石层保存记忆","火候即是法则"]',
           '杜林意为「矿脉深处的守望者」，他是地底矿脉文化中掌管炉温与坑道安全的执炉者，把每一次煅烧视作对祖先技艺的复核。',
           '[]',
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_ARTISAN') i1)),
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_SHREWD') t1)),
           (SELECT id FROM t_character_career WHERE code='CAR_ARTISAN'),
           NULL, '[]',
           (SELECT id FROM t_character_ambition WHERE code='AMB_TRUTH'),
           1, 0, 0, '{}', '{}', 40
    UNION ALL
    SELECT 'CHAR_SEIRA', '塞菈', '星仪守夜人', 'CHAMPION', '女',
           (SELECT id FROM (SELECT id FROM t_race ORDER BY id LIMIT 1) r),
           (SELECT id FROM (SELECT id FROM t_culture WHERE name = '星辰秘仪文化' ORDER BY id LIMIT 1) c),
           '银线绣出星图的深蓝袍服，瞳孔在烛光下像两枚冷星。',
           '["星辰记录命运","秘密需要守夜人"]',
           '塞菈意为「守夜的星辰侍者」，她是星辰秘仪文化中负责校准星仪与解读夜象的守夜人，把天象变化转译为社群可遵循的仪式日程。',
           '[]',
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_PRIEST') i1),
                      (SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_HERMIT') i2)),
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_CALM') t1)),
           (SELECT id FROM t_character_career WHERE code='CAR_PRIEST'),
           NULL, '[]',
           (SELECT id FROM t_character_ambition WHERE code='AMB_GOSPEL'),
           2, 1, 0, '{}', '{}', 50
    UNION ALL
    SELECT 'CHAR_MAERA', '梅拉', '潮汐引航者', 'ELITE', '女',
           (SELECT id FROM (SELECT id FROM t_race ORDER BY id LIMIT 1) r),
           (SELECT id FROM (SELECT id FROM t_culture WHERE name = '沧澜远洋文化' ORDER BY id LIMIT 1) c),
           '海盐漂白的短发，掌心握着刻满潮位的贝壳罗盘。',
           '["潮汐比誓言准时","远方值得往返"]',
           '梅拉意为「海潮引路的人」，她是沧澜远洋文化中负责读潮与引航的领航员，用潮汐表与风向经验把船队带离暗礁。',
           '[]',
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_ADVENTURER') i1)),
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_BRAVE') t1),
                      (SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_GENEROUS') t2)),
           (SELECT id FROM t_character_career WHERE code='CAR_RANGER'),
           NULL, '[]',
           (SELECT id FROM t_character_ambition WHERE code='AMB_DIPLOMACY'),
           2, 1, 0, '{}', '{}', 60
    UNION ALL
    SELECT 'CHAR_KAEL', '凯尔', '炉心铸誓者', 'LEGENDARY', '男',
           (SELECT id FROM (SELECT id FROM t_race ORDER BY id LIMIT 1) r),
           (SELECT id FROM (SELECT id FROM t_culture WHERE name = '焰峰炉火文化' ORDER BY id LIMIT 1) c),
           '赤铜色护臂与熔炉纹身，声音像被风箱压低的火。',
           '["誓言须经烈焰","堡垒先铸于心"]',
           '凯尔意为「以炉火铸造誓言的人」，他是焰峰炉火文化中最年轻的铸誓者，把契约刻进金属，也把城邦的存亡绑在每一次淬火之上。',
           '[]',
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_ARTISAN') i1),
                      (SELECT id FROM (SELECT id FROM t_character_identity WHERE code='ID_KNIGHT') i2)),
           JSON_ARRAY((SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_BRAVE') t1),
                      (SELECT id FROM (SELECT id FROM t_character_trait WHERE code='TR_LOYAL') t2)),
           (SELECT id FROM t_character_career WHERE code='CAR_WARRIOR'),
           NULL, '[]',
           (SELECT id FROM t_character_ambition WHERE code='AMB_UNIFY'),
           3, 2, 0, '{}', '{}', 70
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_character WHERE code = seed.code);

-- 核对
SELECT c.name AS culture, COUNT(*) AS characters
FROM t_character ch
JOIN t_culture c ON c.id = ch.culture_id
GROUP BY c.name
ORDER BY c.name;
