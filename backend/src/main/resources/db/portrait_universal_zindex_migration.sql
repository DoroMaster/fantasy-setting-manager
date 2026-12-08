-- ============================================
-- 角色形象：通用部件库（背景 / 通用配件）+ 全部件 Z 层
-- 执行方式: mysql -uroot -proot < portrait_universal_zindex_migration.sql
--
-- 规则：
--   1. t_portrait_part / t_portrait_universal_part 均增加 z_index，数值越小越靠底层，合成按 z_index 升序绘制。
--   2. t_portrait_universal_part 为跨模板共享的部件库，library = BACKGROUND（背景）/ ACCESSORY（通用配件）。
--   3. 角色形象组合增加 background_part_id（单选）与 accessory_part_ids（JSON 数组，多选）。
--   4. 幂等，可重复执行，不删除任何既有数据。
-- ============================================

USE fantasy_world;

-- ---------- 1. t_portrait_part.z_index ----------
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_portrait_part' AND COLUMN_NAME = 'z_index'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE t_portrait_part ADD COLUMN z_index INT NOT NULL DEFAULT 0 COMMENT ''Z层，数值越小越靠底层'' AFTER sort_order',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 既有部件按类型给出合理默认层级：BODY=10，HEAD=30（仅在仍为 0 时填充）
UPDATE t_portrait_part SET z_index = 30 WHERE part_type = 'HEAD' AND z_index = 0;
UPDATE t_portrait_part SET z_index = 10 WHERE part_type = 'BODY' AND z_index = 0;

-- ---------- 2. 通用部件库表 ----------
CREATE TABLE IF NOT EXISTS t_portrait_universal_part (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  library VARCHAR(20) NOT NULL COMMENT 'BACKGROUND 背景 / ACCESSORY 通用配件',
  code VARCHAR(64) NOT NULL COMMENT '部件代号（库内唯一）',
  name VARCHAR(100) NOT NULL COMMENT '部件名称',
  image_url VARCHAR(500) NOT NULL COMMENT 'PNG 图片地址',
  description VARCHAR(500) DEFAULT NULL COMMENT '说明',
  gender VARCHAR(24) NOT NULL DEFAULT 'ANY' COMMENT 'ANY/MALE/FEMALE/HERMAPHRODITE',
  anchor_x INT NOT NULL DEFAULT 0 COMMENT '图片内锚点X',
  anchor_y INT NOT NULL DEFAULT 0 COMMENT '图片内锚点Y',
  offset_x INT NOT NULL DEFAULT 0 COMMENT '额外偏移X',
  offset_y INT NOT NULL DEFAULT 0 COMMENT '额外偏移Y',
  part_scale DECIMAL(6,3) NOT NULL DEFAULT 1.000 COMMENT '缩放比例',
  scale_x DECIMAL(6,3) NOT NULL DEFAULT 1.000 COMMENT '横向拉伸倍率',
  scale_y DECIMAL(6,3) NOT NULL DEFAULT 1.000 COMMENT '纵向拉伸倍率',
  z_index INT NOT NULL DEFAULT 0 COMMENT 'Z层，数值越小越靠底层',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_portrait_universal_code (library, code),
  KEY idx_portrait_universal_lib (library, enabled, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色形象通用部件库（背景/配件）';

-- ---------- 3. 角色形象组合扩展 ----------
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_character_portrait' AND COLUMN_NAME = 'background_part_id'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE t_character_portrait ADD COLUMN background_part_id BIGINT DEFAULT NULL COMMENT ''背景部件ID'' AFTER body_part_id',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_character_portrait' AND COLUMN_NAME = 'accessory_part_ids'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE t_character_portrait ADD COLUMN accessory_part_ids VARCHAR(500) NOT NULL DEFAULT ''[]'' COMMENT ''通用配件ID数组JSON'' AFTER background_part_id',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
