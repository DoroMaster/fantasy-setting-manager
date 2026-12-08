-- ============================================
-- 角色形象模块迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < portrait_migration.sql
--
-- 规则：
--   1. 新增形象模板、模板部件、角色形象三张表。
--   2. t_race 增加 portrait_template_id（可复用模板，亚种未绑定时继承主种族）。
--   3. t_character.gender 规范化为枚举 MALE / FEMALE / UNDEFINED。
--   4. 本脚本可重复执行，不删除任何既有数据。
-- ============================================

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_portrait_template (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  code VARCHAR(64) NOT NULL COMMENT '模板代号',
  name VARCHAR(100) NOT NULL COMMENT '模板名称',
  description VARCHAR(500) DEFAULT NULL COMMENT '说明',
  canvas_width INT NOT NULL DEFAULT 512 COMMENT '画布宽度',
  canvas_height INT NOT NULL DEFAULT 512 COMMENT '画布高度',
  anchor_x INT NOT NULL DEFAULT 256 COMMENT '统一锚点X',
  anchor_y INT NOT NULL DEFAULT 220 COMMENT '统一锚点Y',
  background_color VARCHAR(32) DEFAULT NULL COMMENT '背景色',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_portrait_template_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色形象模板';

CREATE TABLE IF NOT EXISTS t_portrait_part (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  template_id BIGINT NOT NULL COMMENT '所属模板',
  part_type VARCHAR(16) NOT NULL COMMENT 'HEAD 头部 / BODY 身体服饰',
  code VARCHAR(64) NOT NULL COMMENT '部件代号',
  name VARCHAR(100) NOT NULL COMMENT '部件名称',
  image_url VARCHAR(500) NOT NULL COMMENT 'PNG 图片地址',
  gender VARCHAR(24) NOT NULL DEFAULT 'ANY' COMMENT 'ANY/MALE/FEMALE/HERMAPHRODITE',
  anchor_x INT NOT NULL DEFAULT 0 COMMENT '图片内锚点X',
  anchor_y INT NOT NULL DEFAULT 0 COMMENT '图片内锚点Y',
  offset_x INT NOT NULL DEFAULT 0 COMMENT '额外偏移X',
  offset_y INT NOT NULL DEFAULT 0 COMMENT '额外偏移Y',
  part_scale DECIMAL(6,3) NOT NULL DEFAULT 1.000 COMMENT '缩放比例',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_portrait_part_code (template_id, code),
  KEY idx_portrait_part_type (template_id, part_type, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色形象部件';

CREATE TABLE IF NOT EXISTS t_character_portrait (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  character_id BIGINT NOT NULL COMMENT '角色ID',
  template_id BIGINT NOT NULL COMMENT '模板ID（快照）',
  head_part_id BIGINT DEFAULT NULL COMMENT '头部部件ID',
  body_part_id BIGINT DEFAULT NULL COMMENT '身体服饰部件ID',
  extra VARCHAR(1000) DEFAULT NULL COMMENT '扩展JSON（预留配饰层）',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_character_portrait_character (character_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色形象组合';

SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'fantasy_world'
    AND TABLE_NAME = 't_race'
    AND COLUMN_NAME = 'portrait_template_id'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE t_race ADD COLUMN portrait_template_id BIGINT DEFAULT NULL COMMENT ''绑定的角色形象模板ID'' AFTER gender_limit',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 角色性别：历史中文/英文写法统一为枚举
UPDATE t_character SET gender = CASE
  WHEN LOWER(TRIM(COALESCE(gender, ''))) IN ('male', 'm', '男') THEN 'MALE'
  WHEN LOWER(TRIM(COALESCE(gender, ''))) IN ('female', 'f', '女') THEN 'FEMALE'
  ELSE 'UNDEFINED'
END;
