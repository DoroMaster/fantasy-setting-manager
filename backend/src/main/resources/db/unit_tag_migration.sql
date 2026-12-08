-- ============================================================
-- 单位标签模块（幂等）
-- 1. 新建全局单位标签库 t_unit_tag；
-- 2. 给训练操典 / 制造图纸 / 全局单位 / 阵营单位各加 tag_ids 列（JSON 数组）；
-- 3. 写入通用单位标签种子，按 code 判重，重复执行不覆盖已有编辑。
-- 依赖：unit_migration.sql、unit_library_migration.sql
-- ============================================================

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_unit_tag (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(64)  NOT NULL UNIQUE COMMENT '稳定代码',
    name        VARCHAR(100) NOT NULL COMMENT '标签名称',
    description TEXT         NULL COMMENT '说明（解释名称的含义与内容）',
    color       VARCHAR(20)  NOT NULL DEFAULT '#d8b45a' COMMENT '标签色值',
    sort_order  INT          NOT NULL DEFAULT 0 COMMENT '展示顺序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='单位标签全局库';

-- 幂等加列：tag_ids 存 JSON 数组字符串，空数组表示无标签
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_drill' AND COLUMN_NAME = 'tag_ids');
SET @sql = IF(@c = 0, 'ALTER TABLE t_drill ADD COLUMN tag_ids VARCHAR(500) NULL COMMENT ''单位标签ID列表（JSON数组）'' AFTER equip_slots', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_blueprint' AND COLUMN_NAME = 'tag_ids');
SET @sql = IF(@c = 0, 'ALTER TABLE t_blueprint ADD COLUMN tag_ids VARCHAR(500) NULL COMMENT ''单位标签ID列表（JSON数组，单位图纸）'' AFTER resources', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_unit' AND COLUMN_NAME = 'tag_ids');
SET @sql = IF(@c = 0, 'ALTER TABLE t_unit ADD COLUMN tag_ids VARCHAR(500) NULL COMMENT ''单位标签ID列表（JSON数组）'' AFTER material', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_faction_unit' AND COLUMN_NAME = 'tag_ids');
SET @sql = IF(@c = 0, 'ALTER TABLE t_faction_unit ADD COLUMN tag_ids VARCHAR(500) NULL COMMENT ''单位标签ID列表（JSON数组，含来源继承标签）'' AFTER abilities', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 种子标签：按 code 判重，已存在则不覆盖
INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'INFANTRY', '步兵', '以步行近战为主要作战方式的地面单位', '#d8b45a', 10 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'INFANTRY');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'CAVALRY', '骑兵', '依托坐骑机动与冲击作战的单位', '#e0a458', 20 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'CAVALRY');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'RANGED', '远程', '以投射武器在远距离攻击目标的单位', '#3b82f6', 30 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'RANGED');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'ARCANE', '法术', '以魔法或超自然力量作战的单位', '#8b5cf6', 40 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'ARCANE');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'LIGHT_ARMOR', '轻甲', '配备轻质护甲、强调机动与敏捷的防护类型', '#22c55e', 50 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'LIGHT_ARMOR');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'HEAVY_ARMOR', '重甲', '配备厚重护甲、强调防护与阵线坚守的防护类型', '#64748b', 60 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'HEAVY_ARMOR');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'ENGINEER', '工程', '承担修筑、器械操作与战场工程任务的单位', '#f59e0b', 70 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'ENGINEER');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'NAVAL', '水战', '在水域作战或驾驶舰船的单位', '#0ea5e9', 80 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'NAVAL');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'ELITE', '精锐', '训练与装备优于常规、承担关键任务的单位', '#ef4444', 90 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'ELITE');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'MILITIA', '民兵', '临时征召、训练有限的非职业武装单位', '#84cc16', 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'MILITIA');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'MECHANICAL', '机械', '由机械结构或傀儡装置构成的单位', '#06b6d4', 110 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'MECHANICAL');

INSERT INTO t_unit_tag (code, name, description, color, sort_order)
SELECT 'REALM', '界域', '依托界域力量或高阶超凡体系存在的单位', '#a855f7', 120 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_unit_tag WHERE code = 'REALM');
