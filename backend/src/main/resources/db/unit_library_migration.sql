-- ============================================
-- 全局单位库（单位列表）迁移脚本
-- 执行方式: mysql -uroot -proot < unit_library_migration.sql
--
-- 规则：
--   1. 新增 t_unit 全局单位模板表：集中定义所有单位（三类）的基础属性与加入需求。
--   2. 单位需求：era 时代下限 + req_tech_ids 科技需求 + req_race_ids 种族需求（JSON数组）。
--      阵营单位库从单位列表导入时，须满足三项需求；导入后形成独立的阵营单位记录。
--   3. t_faction_unit 增加 source_unit_id 列，记录由哪个全局单位导入（NULL 表示非导入）。
--   4. 脚本幂等：表/列按 information_schema 判断；种子按 name 判重，不覆盖后续编辑。
-- ============================================

USE fantasy_world;

SET @db = 'fantasy_world';

-- 1. 全局单位库 t_unit
CREATE TABLE IF NOT EXISTS t_unit (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '单位ID',
    code           VARCHAR(64)           DEFAULT NULL COMMENT '稳定代码',
    name           VARCHAR(100) NOT NULL                COMMENT '单位名称',
    type           VARCHAR(20)  NOT NULL DEFAULT 'NATIVE' COMMENT '单位类型：DRILL操典/CRAFTED制造/NATIVE原生',
    description    TEXT                                 COMMENT '单位说明（解释名称内容）',
    era            VARCHAR(20)  NOT NULL DEFAULT 'TRIBE' COMMENT '时代需求：阵营时代须不低于该值',
    req_tech_ids   VARCHAR(500)          DEFAULT NULL COMMENT '所需科技ID列表（JSON数组，空表示不限）',
    req_race_ids   VARCHAR(500)          DEFAULT NULL COMMENT '所需种族ID列表（JSON数组，空表示不限）',
    skills         VARCHAR(1000)         DEFAULT NULL COMMENT '固有技能（JSON字符串数组）',
    abilities      TEXT                                 COMMENT '特有能力',
    model          VARCHAR(100)          DEFAULT NULL COMMENT '型号',
    energy         VARCHAR(100)          DEFAULT NULL COMMENT '能源',
    material       VARCHAR(100)          DEFAULT NULL COMMENT '主要材料',
    sort_order     INT          NOT NULL DEFAULT 0      COMMENT '排序',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_unit_code (code),
    KEY idx_unit_type (type),
    KEY idx_unit_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全局单位库（单位列表）';

-- 2. t_faction_unit.source_unit_id（幂等加列）
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='t_faction_unit' AND COLUMN_NAME='source_unit_id');
SET @sql = IF(@c=0, 'ALTER TABLE t_faction_unit ADD COLUMN source_unit_id BIGINT NULL COMMENT ''来源全局单位ID（从单位列表导入）'' AFTER blueprint_id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. 单位种子（按 name 判重，重复执行不覆盖人工编辑）
INSERT INTO t_unit (code, name, type, description, era, req_tech_ids, req_race_ids, skills, abilities, model, energy, material, sort_order)
SELECT * FROM (
    SELECT 'UNIT_SCOUT' AS code, '部落斥候' AS name, 'NATIVE' AS type,
           '由部落中善于追踪的族人担任，依靠敏锐感官在边境巡弋，是阵营最早的眼睛。' AS description,
           'TRIBE' AS era, NULL AS req_tech_ids, NULL AS req_race_ids,
           '["追踪","隐匿"]' AS skills, '野外生存' AS abilities, NULL AS model, NULL AS energy, NULL AS material, 10 AS sort_order
    UNION ALL SELECT 'UNIT_SPEARMAN', '长矛兵', 'DRILL',
           '以长柄武器与轻型护甲构成的步兵，列阵推进、以拒马迟滞敌方冲锋。',
           'CITY_STATE', NULL, '[1]', '["列阵","拒马"]', NULL, NULL, NULL, NULL, 20
    UNION ALL SELECT 'UNIT_ARCHER', '精灵弓手', 'NATIVE',
           '精灵族擅射者在林间机动射击，凭借敏锐视力与轻盈步伐压制敌军。',
           'CITY_STATE', NULL, '[2,4,5]', '["齐射","游走"]', '林间隐蔽', NULL, NULL, NULL, 30
    UNION ALL SELECT 'UNIT_HEAVY', '重装步兵', 'DRILL',
           '披挂重甲、持剑盾结阵的正规步兵，依托盾墙在正面战场稳住阵线。',
           'EMPIRE', '[29]', NULL, '["盾墙","坚守"]', NULL, NULL, NULL, NULL, 40
    UNION ALL SELECT 'UNIT_MUSKET', '火枪兵', 'DRILL',
           '装备火器与轻甲的近代步兵，以规范化齐射形成持续火力。',
           'INDUSTRIAL', '[92]', NULL, '["齐射","装填"]', NULL, NULL, NULL, NULL, 50
    UNION ALL SELECT 'UNIT_GOLEM', '魔偶', 'CRAFTED',
           '以奥术核心驱动、秘银铸造的构装体，可承担持久作战与要塞守卫。',
           'INDUSTRIAL', '[102]', NULL, '["自律行动","元素冲击"]', NULL, '标准型', '奥术核心', '秘银躯体', 60
    UNION ALL SELECT 'UNIT_STEAM_MECH', '蒸汽机甲', 'CRAFTED',
           '以蒸汽核心驱动、钢铁铸造的重型机甲，靠装甲防护突破防线。',
           'INDUSTRIAL', '[42]', NULL, '["蒸汽冲锋","装甲防护"]', NULL, '攻城型', '蒸汽核心', '钢铁躯体', 70
    UNION ALL SELECT 'UNIT_GARGOYLE', '石像鬼', 'NATIVE',
           '以命源晶石激活的异种守卫，具备飞行与石化凝视，守护界域关隘。',
           'REALM', '[104]', NULL, '["飞行","石化凝视"]', NULL, NULL, NULL, NULL, 80
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_unit WHERE name = seed.name);

-- 核对
SELECT 'unit' AS kind, COUNT(*) AS total FROM t_unit
UNION ALL SELECT 'faction_unit_with_source', COUNT(*) FROM t_faction_unit WHERE source_unit_id IS NOT NULL;
