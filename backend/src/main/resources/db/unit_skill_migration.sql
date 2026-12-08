-- ============================================================
-- 单位技能模块（幂等）
-- 1. 新建全局单位技能库 t_unit_skill；
-- 2. 给训练操典 / 制造图纸 / 全局单位 / 阵营单位各加 skill_ids 列（JSON 数组）；
-- 3. 写入通用单位技能种子，按 code 判重，重复执行不覆盖已有编辑。
-- 依赖：unit_migration.sql、unit_library_migration.sql
-- ============================================================

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_unit_skill (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(64)  NOT NULL UNIQUE COMMENT '稳定代码',
    name        VARCHAR(100) NOT NULL COMMENT '技能名称',
    description TEXT         NULL COMMENT '说明（解释名称的含义与内容）',
    color       VARCHAR(20)  NOT NULL DEFAULT '#8b5cf6' COMMENT '技能色值',
    sort_order  INT          NOT NULL DEFAULT 0 COMMENT '展示顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='单位技能全局库';

-- 幂等加列：skill_ids 存 JSON 数组字符串，空数组表示无技能
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_drill' AND COLUMN_NAME = 'skill_ids');
SET @sql = IF(@c = 0, 'ALTER TABLE t_drill ADD COLUMN skill_ids VARCHAR(500) NULL COMMENT ''单位技能ID列表（JSON数组）'' AFTER skills', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_blueprint' AND COLUMN_NAME = 'skill_ids');
SET @sql = IF(@c = 0, 'ALTER TABLE t_blueprint ADD COLUMN skill_ids VARCHAR(500) NULL COMMENT ''单位技能ID列表（JSON数组，单位图纸）'' AFTER skills', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_unit' AND COLUMN_NAME = 'skill_ids');
SET @sql = IF(@c = 0, 'ALTER TABLE t_unit ADD COLUMN skill_ids VARCHAR(500) NULL COMMENT ''单位技能ID列表（JSON数组）'' AFTER skills', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faction_unit' AND COLUMN_NAME = 'skill_ids');
SET @sql = IF(@c = 0, 'ALTER TABLE t_faction_unit ADD COLUMN skill_ids VARCHAR(500) NULL COMMENT ''单位技能ID列表（JSON数组）'' AFTER skills', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 种子技能：按 code 判重，已存在则不覆盖
INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'CHARGE', '冲锋', '向敌方阵线发起快速冲击并以近战接敌的战斗技能', '#ef4444', 10 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'CHARGE');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'MOUNTED_ARCHERY', '骑射', '骑马机动中保持射击精度、边移动边攻击的战斗技能', '#e0a458', 20 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'MOUNTED_ARCHERY');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'SHIELD_WALL', '盾墙', '以盾牌结成密集防线、共同抵御正面冲击的防御技能', '#64748b', 30 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'SHIELD_WALL');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'PARRY', '招架', '用武器或护具格挡来袭攻击、削弱受击效果的战斗技能', '#94a3b8', 40 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'PARRY');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'VOLLEY', '齐射', '远程单位按统一号令同时投射、以密集火力压制目标的技能', '#3b82f6', 50 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'VOLLEY');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'SPELLCASTING', '施法', '引导魔法能量产生攻击、防护或辅助效果超凡技能', '#8b5cf6', 60 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'SPELLCASTING');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'HEALING', '治疗', '以魔法、药剂或医术恢复友方生命与状态的辅助技能', '#22c55e', 70 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'HEALING');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'SCOUTING', '侦察', '在前方搜索敌情与地形、为部队提供预警的技能', '#0ea5e9', 80 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'SCOUTING');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'AMBUSH', '伏击', '隐藏身形后对经过的敌人发动突然袭击的战斗技能', '#84cc16', 90 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'AMBUSH');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'HOLD', '坚守', '在阵地上稳固防守、抵抗敌方持续进攻的防御技能', '#64748b', 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'HOLD');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'ENGINEERING', '工程抢修', '修复器械与工事、保障攻城或守城作业持续进行的技能', '#f59e0b', 110 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'ENGINEERING');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'COMMAND', '号令', '传达指挥官命令、提升友邻单位协同与士气的技能', '#d8b45a', 120 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'COMMAND');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'ARMOR_PIERCE', '破甲', '集中攻击防护薄弱处、削弱敌方护甲效能的技能', '#ef4444', 130 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'ARMOR_PIERCE');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'EVADE', '闪避', '依靠机动与身法规避来袭攻击的战斗技能', '#06b6d4', 140 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'EVADE');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'SUMMON', '召唤', '借助超凡力量唤出助力作战的实体或效果的技能', '#a855f7', 150 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'SUMMON');

INSERT INTO t_unit_skill (code, name, description, color, sort_order)
SELECT 'FORMATION', '结阵', '与其他单位组成特定阵型、获得协同加成的技能', '#d8b45a', 160 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_skill WHERE code = 'FORMATION');
