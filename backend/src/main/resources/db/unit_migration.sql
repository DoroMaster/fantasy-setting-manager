-- ============================================
-- 单位模块迁移脚本（全局操典/图纸库 + 阵营单位库/装备库/资源库存）
-- 执行方式: mysql -uroot -proot < unit_migration.sql
--
-- 规则：
--   1. 单位分三类：DRILL 操典单位 / CRAFTED 制造单位 / NATIVE 原生单位。
--   2. 训练操典（t_drill）记录单位基础框架（武器/护甲类别、技能、可配装备），
--      解锁需求由 unlock_requirement_migration.sql 补齐；结合阵营的种族、装备派生出操典单位。
--   3. 制造图纸（t_blueprint）分两类：EQUIPMENT 装备图纸（消耗资源产出装备，
--      记入阵营装备库）、UNIT 单位图纸（消耗资源并配备装备产出制造单位），
--      解锁需求同上（单个科技或政体节点）。
--   4. 阵营资源库存（t_faction_resource）以世界地图资源 code 为键记录持有量，
--      制造时按图纸 resources（JSON 数组）扣除。
--   5. 全局库种子按 name 判重，重复执行不覆盖后续人工编辑（幂等）。
-- ============================================

USE fantasy_world;

-- 1. 训练操典（全局库）
CREATE TABLE IF NOT EXISTS t_drill (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '操典ID',
    code           VARCHAR(64)           DEFAULT NULL COMMENT '稳定代码',
    name           VARCHAR(100) NOT NULL                COMMENT '操典名称',
    description    TEXT                                 COMMENT '操典说明（解释名称内容）',
    era            VARCHAR(20)  NOT NULL DEFAULT 'TRIBE' COMMENT '时代限制：TRIBE/CITY_STATE/EMPIRE/INDUSTRIAL/REALM',
    req_tech_ids   VARCHAR(500)          DEFAULT NULL COMMENT '历史字段：旧版解锁科技ID列表，由 unlock_requirement_migration.sql 迁移后留空',
    weapon_type    VARCHAR(100)          DEFAULT NULL COMMENT '使用武器类别，如 长柄武器/弓箭/火器',
    armor_type     VARCHAR(100)          DEFAULT NULL COMMENT '使用护甲类别，如 轻型护甲/重甲',
    skills         VARCHAR(1000)         DEFAULT NULL COMMENT '可用技能（JSON字符串数组）',
    equip_slots    VARCHAR(500)          DEFAULT NULL COMMENT '可配备装备类别（JSON字符串数组）',
    sort_order     INT          NOT NULL DEFAULT 0      COMMENT '排序',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_drill_code (code),
    KEY idx_drill_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='训练操典全局库';

-- 2. 制造图纸（全局库，装备图纸与单位图纸同表，用 type 区分）
CREATE TABLE IF NOT EXISTS t_blueprint (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '图纸ID',
    code           VARCHAR(64)           DEFAULT NULL COMMENT '稳定代码',
    name           VARCHAR(100) NOT NULL                COMMENT '图纸名称',
    type           VARCHAR(20)  NOT NULL DEFAULT 'EQUIPMENT' COMMENT '图纸类型：EQUIPMENT装备 / UNIT单位',
    description    TEXT                                 COMMENT '图纸说明（解释名称内容）',
    era            VARCHAR(20)  NOT NULL DEFAULT 'TRIBE' COMMENT '时代限制',
    req_tech_ids   VARCHAR(500)          DEFAULT NULL COMMENT '历史字段：旧版解锁科技ID列表，由 unlock_requirement_migration.sql 迁移后留空',
    output_name    VARCHAR(100)          DEFAULT NULL COMMENT '产出名称（装备图纸=装备名，单位图纸=单位类型名）',
    output_category VARCHAR(100)         DEFAULT NULL COMMENT '产出类别（装备类别或单位类别）',
    energy         VARCHAR(100)          DEFAULT NULL COMMENT '能源类型（单位图纸），如 奥术核心/蒸汽核心',
    material       VARCHAR(100)          DEFAULT NULL COMMENT '主要材料说明（单位图纸）',
    equip_slots    VARCHAR(500)          DEFAULT NULL COMMENT '可配备装备类别（JSON字符串数组，单位图纸）',
    skills         VARCHAR(1000)         DEFAULT NULL COMMENT '固有技能（JSON字符串数组，单位图纸）',
    resources      VARCHAR(1000)         DEFAULT NULL COMMENT '消耗资源（JSON数组：[{code,name,amount}]）',
    sort_order     INT          NOT NULL DEFAULT 0      COMMENT '排序',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_blueprint_code (code),
    KEY idx_blueprint_type (type),
    KEY idx_blueprint_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='制造图纸全局库';

-- 3. 阵营资源库存
CREATE TABLE IF NOT EXISTS t_faction_resource (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    faction_id     BIGINT       NOT NULL                COMMENT '阵营ID',
    resource_code  VARCHAR(64)  NOT NULL                COMMENT '资源代码（对应世界地图资源目录 code）',
    resource_name  VARCHAR(100)          DEFAULT NULL COMMENT '资源显示名',
    amount         INT          NOT NULL DEFAULT 0      COMMENT '持有数量（>=0）',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faction_resource (faction_id, resource_code),
    KEY idx_faction_resource_faction (faction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阵营资源库存';

-- 4. 阵营装备库
CREATE TABLE IF NOT EXISTS t_faction_equipment (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '装备ID',
    faction_id     BIGINT       NOT NULL                COMMENT '阵营ID',
    name           VARCHAR(100) NOT NULL                COMMENT '装备名称',
    category       VARCHAR(100)          DEFAULT NULL COMMENT '装备类别：武器/护甲/道具/消耗品/其他',
    slot           VARCHAR(100)          DEFAULT NULL COMMENT '装备槽位：主手/副手/身体/头部等',
    material       VARCHAR(100)          DEFAULT NULL COMMENT '材质，如 铁质/秘银',
    quality        VARCHAR(50)           DEFAULT NULL COMMENT '品质，如 普通/精良/传奇',
    description    TEXT                                 COMMENT '装备说明',
    source         VARCHAR(20)  NOT NULL DEFAULT 'MANUAL' COMMENT '来源：MANUAL手动 / BLUEPRINT图纸制造',
    blueprint_id   BIGINT                DEFAULT NULL COMMENT '来源图纸ID',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_faction_equipment_faction (faction_id),
    KEY idx_faction_equipment_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阵营装备库';

-- 5. 阵营单位库
CREATE TABLE IF NOT EXISTS t_faction_unit (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '单位ID',
    faction_id     BIGINT       NOT NULL                COMMENT '阵营ID',
    name           VARCHAR(100) NOT NULL                COMMENT '单位名称',
    type           VARCHAR(20)  NOT NULL DEFAULT 'NATIVE' COMMENT '单位类型：DRILL操典 / CRAFTED制造 / NATIVE原生',
    description    TEXT                                 COMMENT '单位说明',
    race_id        BIGINT                DEFAULT NULL COMMENT '所属种族ID（来自 t_race）',
    drill_id       BIGINT                DEFAULT NULL COMMENT '来源操典ID（操典单位）',
    blueprint_id   BIGINT                DEFAULT NULL COMMENT '来源图纸ID（制造单位）',
    model          VARCHAR(100)          DEFAULT NULL COMMENT '型号（制造单位，按需求调整）',
    energy         VARCHAR(100)          DEFAULT NULL COMMENT '能源（制造单位）',
    material       VARCHAR(100)          DEFAULT NULL COMMENT '主要材料（制造单位）',
    equipment_ids  VARCHAR(500)          DEFAULT NULL COMMENT '配备装备ID列表（JSON数组）',
    skills         VARCHAR(1000)         DEFAULT NULL COMMENT '技能列表（JSON字符串数组）',
    abilities      TEXT                                 COMMENT '特有能力（原生单位强项）',
    era            VARCHAR(20)  NOT NULL DEFAULT 'TRIBE' COMMENT '时代（继承来源或手动指定）',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_faction_unit_faction (faction_id),
    KEY idx_faction_unit_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阵营单位库';

-- 6. 训练操典种子（按 name 判重）
INSERT INTO t_drill (code, name, description, era, req_tech_ids, weapon_type, armor_type, skills, equip_slots, sort_order)
SELECT * FROM (
    SELECT 'DRILL_SPEARMAN' AS code, '长矛兵操典' AS name,
           '以长柄矛与轻型护甲构成基础步兵框架，强调列阵推进与拒马防御。' AS description,
           'TRIBE' AS era, NULL AS req_tech_ids, '长柄武器' AS weapon_type, '轻型护甲' AS armor_type,
           '["列阵","拒马"]' AS skills, '["武器","护甲"]' AS equip_slots, 10 AS sort_order
    UNION ALL SELECT 'DRILL_ARCHER', '弓手操典',
           '以弓箭与皮甲构成的远程框架，依靠齐射与游走牵制敌人。',
           'CITY_STATE', NULL, '弓箭', '皮甲', '["齐射","游走"]', '["武器","护甲"]', 20
    UNION ALL SELECT 'DRILL_HEAVY', '重步兵操典',
           '以剑盾与重甲构成的正面框架，依靠盾墙与坚守稳住战线。',
           'EMPIRE', '[29]', '剑盾', '重甲', '["盾墙","坚守"]', '["武器","护甲"]', 30
    UNION ALL SELECT 'DRILL_CAVALRY', '骑兵操典',
           '以长柄武器与中型护甲构成的机动框架，擅长冲锋与迂回包抄。',
           'EMPIRE', '[31]', '长柄武器', '中型护甲', '["冲锋","迂回"]', '["武器","护甲","道具"]', 40
    UNION ALL SELECT 'DRILL_MUSKET', '火枪兵操典',
           '以火器与轻型护甲构成的近代框架，依靠齐射与规范装填形成持续火力。',
           'INDUSTRIAL', '[92]', '火器', '轻型护甲', '["齐射","装填"]', '["武器","护甲"]', 50
    UNION ALL SELECT 'DRILL_GUARD', '界域守卫操典',
           '以能量武器与能量护甲构成的终局框架，借助护盾与短距传送守卫界域。',
           'REALM', '[102]', '能量武器', '能量护甲', '["护盾","短距传送"]', '["武器","护甲","道具"]', 60
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_drill WHERE name = seed.name);

-- 7. 制造图纸种子（按 name 判重）
INSERT INTO t_blueprint (code, name, type, description, era, req_tech_ids, output_name, output_category, energy, material, equip_slots, skills, resources, sort_order)
SELECT * FROM (
    SELECT 'BP_SWORD' AS code, '单手剑图纸' AS name, 'EQUIPMENT' AS type,
           '记载单手剑的形制与锻造工序，消耗铁矿即可打造铁质单手剑。' AS description,
           'TRIBE' AS era, NULL AS req_tech_ids, '单手剑' AS output_name, '武器' AS output_category,
           NULL AS energy, NULL AS material, NULL AS equip_slots, NULL AS skills,
           '[{"code":"IRON_ORE","name":"铁矿","amount":5}]' AS resources, 10 AS sort_order
    UNION ALL SELECT 'BP_PLATE', '板甲图纸', 'EQUIPMENT',
           '记载板甲的甲片排布与铆接方式，消耗铁矿打造重甲。',
           'CITY_STATE', NULL, '板甲', '护甲', NULL, NULL, NULL, NULL,
           '[{"code":"IRON_ORE","name":"铁矿","amount":10}]', 20
    UNION ALL SELECT 'BP_MITHRIL_BLADE', '秘银长剑图纸', 'EQUIPMENT',
           '记载秘银长剑的淬炼与附魔工序，需要高炉炼铁科技。',
           'INDUSTRIAL', '[42]', '秘银长剑', '武器', NULL, NULL, NULL, NULL,
           '[{"code":"MITHRIL","name":"秘银矿","amount":8},{"code":"COAL","name":"煤矿","amount":5}]', 30
    UNION ALL SELECT 'BP_GOLEM', '魔偶图纸', 'UNIT',
           '以奥术核心驱动、秘银为躯体的魔偶框架，可配备武器与护甲。',
           'INDUSTRIAL', '[102]', '魔偶', '构装体', '奥术核心', '秘银躯体',
           '["武器","护甲"]', '["自律行动","元素冲击"]',
           '[{"code":"MITHRIL","name":"秘银矿","amount":20},{"code":"CRYSTAL","name":"水晶矿","amount":10}]', 40
    UNION ALL SELECT 'BP_GARGOYLE', '石像鬼图纸', 'UNIT',
           '以命源晶石激活、黑曜石雕成的石像鬼框架，具备飞行与石化凝视。',
           'REALM', '[104]', '石像鬼', '异种', '命源晶石', '黑曜石',
           '["武器"]', '["飞行","石化凝视"]',
           '[{"code":"OBSIDIAN","name":"黑曜石","amount":15},{"code":"ABYSS_CRYSTAL","name":"深渊晶石","amount":5}]', 50
    UNION ALL SELECT 'BP_STEAM_MECH', '蒸汽机甲图纸', 'UNIT',
           '以蒸汽核心驱动、钢铁铸造的机甲框架，可配备武器与重甲。',
           'INDUSTRIAL', '[42]', '蒸汽机甲', '构装体', '蒸汽核心', '钢铁躯体',
           '["武器","护甲"]', '["蒸汽冲锋","装甲防护"]',
           '[{"code":"IRON_ORE","name":"铁矿","amount":30},{"code":"COAL","name":"煤矿","amount":20}]', 60
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_blueprint WHERE name = seed.name);

-- 8. 阵营 1 资源库存示例（按阵营+资源判重，不覆盖已有数量）
INSERT INTO t_faction_resource (faction_id, resource_code, resource_name, amount)
SELECT * FROM (
    SELECT 1 AS faction_id, 'IRON_ORE' AS resource_code, '铁矿' AS resource_name, 120 AS amount
    UNION ALL SELECT 1, 'TIMBER', '木材', 80
    UNION ALL SELECT 1, 'MITHRIL', '秘银矿', 40
    UNION ALL SELECT 1, 'CRYSTAL', '水晶矿', 30
    UNION ALL SELECT 1, 'COAL', '煤矿', 60
    UNION ALL SELECT 1, 'OBSIDIAN', '黑曜石', 20
    UNION ALL SELECT 1, 'ABYSS_CRYSTAL', '深渊晶石', 10
) AS seed
WHERE NOT EXISTS (
    SELECT 1 FROM t_faction_resource r
    WHERE r.faction_id = seed.faction_id AND r.resource_code = seed.resource_code
);

-- 核对
SELECT 'drill' AS kind, COUNT(*) AS total FROM t_drill
UNION ALL SELECT 'blueprint', COUNT(*) FROM t_blueprint
UNION ALL SELECT 'faction_resource', COUNT(*) FROM t_faction_resource
UNION ALL SELECT 'faction_equipment', COUNT(*) FROM t_faction_equipment
UNION ALL SELECT 'faction_unit', COUNT(*) FROM t_faction_unit;
