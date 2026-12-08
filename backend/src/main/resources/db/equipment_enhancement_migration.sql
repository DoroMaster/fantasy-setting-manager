-- ============================================
-- 装备强化模块迁移脚本（全局库 + 阵营装备引用）
-- 执行方式: mysql -uroot -proot < equipment_enhancement_migration.sql
--
-- 规则：
--   1. 装备强化分主要强化（每件装备最多 1 项）与次要强化（可多选）。
--   2. 适用范围从装备类型树的第二级「装备类别」中多选，存为 JSON 字符串数组。
--   3. 解锁需求仅支持科技 / 文化，字段沿用 unlock_type + unlock_node_id。
--   4. 按稳定 code 判重，脚本可重复执行；种子通过科技 / 文化名称关联节点，避免硬编码 ID。
--   5. 说明解释名称本身的含义与内容，不写结构性元信息。
-- ============================================

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_equipment_enhancement (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '强化ID',
    code              VARCHAR(64)  NOT NULL                COMMENT '稳定代码',
    name              VARCHAR(100) NOT NULL                COMMENT '强化名称',
    description       TEXT                                 COMMENT '说明（解释名称的含义与内容）',
    enhancement_type  VARCHAR(20)  NOT NULL                COMMENT '强化类型：PRIMARY 主要强化 / SECONDARY 次要强化',
    color             VARCHAR(20)           DEFAULT '#d8b45a' COMMENT '展示色值',
    allowed_categories TEXT                                 COMMENT '适用装备类别（JSON 字符串数组）',
    unlock_type       VARCHAR(20)           DEFAULT NULL   COMMENT '解锁需求类型：TECH / CULTURE，空表示不限',
    unlock_node_id    BIGINT                DEFAULT NULL   COMMENT '解锁节点ID',
    sort_order        INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_equipment_enhancement_code (code),
    KEY idx_equipment_enhancement_unlock (unlock_type, unlock_node_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='装备强化全局库';

-- 幂等加列：阵营装备记录所选强化
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faction_equipment'
            AND COLUMN_NAME = 'primary_enhancement_id');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_faction_equipment ADD COLUMN primary_enhancement_id BIGINT NULL COMMENT ''主要强化ID（每件装备最多一项）'' AFTER blueprint_id',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faction_equipment'
            AND COLUMN_NAME = 'secondary_enhancement_ids');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_faction_equipment ADD COLUMN secondary_enhancement_ids VARCHAR(500) NULL DEFAULT ''[]'' COMMENT ''次要强化ID列表（JSON数组）'' AFTER primary_enhancement_id',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 科技解锁的强化种子
INSERT INTO t_equipment_enhancement
    (code, name, description, enhancement_type, color, allowed_categories, unlock_type, unlock_node_id, sort_order)
SELECT v.code, v.name, v.description, v.enhancement_type, v.color, v.allowed_categories, 'TECH', t.id, v.sort_order
FROM (
    SELECT 'ENH_SHARP_EDGE' AS code, '锋锐打磨' AS name, '把刃口与尖端磨成更细的连续斜面，使切割与穿刺更省力。' AS description, 'PRIMARY' AS enhancement_type, '#d8b45a' AS color, '["单手剑","长矛","弓箭"]' AS allowed_categories, '石刃打磨' AS tech_name, 10 AS sort_order
    UNION ALL SELECT 'ENH_RUNE_STAMP', '符文铭刻', '在盾面或甲片内侧压印护持符文，使受力时不易开裂。', 'PRIMARY', '#8b5cf6', '["盾牌","轻甲","重甲"]', '陶范铸造', 20
    UNION ALL SELECT 'ENH_QUENCH_STEEL', '淬火淬炼', '反复加热急冷以细化金属组织，让武器与重甲更耐冲击。', 'PRIMARY', '#60a5fa', '["单手剑","长矛","重甲"]', '淬火工艺', 30
    UNION ALL SELECT 'ENH_LIGHT_GRIP', '轻量化握柄', '削薄握柄并重新配重，使长时间挥持与瞄准更稳。', 'SECONDARY', '#67e8f9', '["单手剑","长矛","法杖"]', '石刃打磨', 110
    UNION ALL SELECT 'ENH_FORGE_BRACE', '锻纹护手', '在护手处压出承力锻纹，减少反震并保持握持稳定。', 'SECONDARY', '#f59e0b', '["盾牌","重甲","工具"]', '陶范铸造', 120
    UNION ALL SELECT 'ENH_CARAVAN_OIL', '商道润油', '用商路常见的植物油擦拭弓弦与机括，降低风沙造成的磨损。', 'SECONDARY', '#a3e635', '["弓箭","消耗品","工具"]', '商路驿传', 130
) v
JOIN t_tech_node t ON t.name = v.tech_name
WHERE NOT EXISTS (SELECT 1 FROM t_equipment_enhancement e WHERE e.code = v.code);

-- 文化解锁的强化种子
INSERT INTO t_equipment_enhancement
    (code, name, description, enhancement_type, color, allowed_categories, unlock_type, unlock_node_id, sort_order)
SELECT v.code, v.name, v.description, v.enhancement_type, v.color, v.allowed_categories, 'CULTURE', c.id, v.sort_order
FROM (
    SELECT 'ENH_STAR_GLYPH' AS code, '星辉铭文' AS name, '以星轨刻纹引导微光，使法器在夜里更易聚拢念力。' AS description, 'PRIMARY' AS enhancement_type, '#c084fc' AS color, '["法杖","饰品","魔力核心"]' AS allowed_categories, '星辰秘仪文化' AS culture_name, 40 AS sort_order
    UNION ALL SELECT 'ENH_FURNACE_CORE', '炉心过载', '临时提高炉心供压，让机械在热场中短时间输出更多动力。', 'PRIMARY', '#fb7185', '["蒸汽核心","晶石核心","工具"]', '焰峰炉火文化', 50
    UNION ALL SELECT 'ENH_TIDE_PROOF', '潮汛防潮', '以蜡与树脂封住缝隙，使远航器具在潮气中不易变形。', 'SECONDARY', '#38bdf8', '["弓箭","消耗品","工具"]', '沧澜远洋文化', 140
    UNION ALL SELECT 'ENH_WOOD_SIGHT', '木语夜视', '用林中夜光苔与树脂薄涂镜面，便于在低光下辨认轮廓。', 'SECONDARY', '#34d399', '["弓箭","法杖","饰品"]', '暮森木语文化', 150
    UNION ALL SELECT 'ENH_MINE_MARK', '矿脉印记', '在器具脊线錾出矿脉符号，便于工匠快速核对产地与批次。', 'SECONDARY', '#fbbf24', '["工具","魔力核心","晶石核心"]', '地底矿脉文化', 160
    UNION ALL SELECT 'ENH_CONTRACT_SEAL', '契印封缄', '以火漆与契印封住容器口，使内容物在交付前保持原状。', 'SECONDARY', '#e879f9', '["消耗品","工具","饰品"]', '城邦契约文化', 170
) v
JOIN t_culture c ON c.name = v.culture_name
WHERE NOT EXISTS (SELECT 1 FROM t_equipment_enhancement e WHERE e.code = v.code);

SELECT '装备强化' AS label, COUNT(*) AS count FROM t_equipment_enhancement;
