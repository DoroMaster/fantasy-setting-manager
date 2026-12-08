-- 行省编辑迁移脚本（可重复执行）
-- 依赖：hex_world_migration.sql（t_hex_world / t_hex_tile 已存在）

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_hex_province (
  id BIGINT NOT NULL AUTO_INCREMENT,
  world_id BIGINT NOT NULL COMMENT '所属世界',
  name VARCHAR(100) NOT NULL COMMENT '行省名称',
  code VARCHAR(40) DEFAULT NULL COMMENT '可选代号',
  type VARCHAR(20) NOT NULL DEFAULT 'PROVINCE' COMMENT 'PROVINCE/CAPITAL/AUTONOMY/COLONY/FRONTIER',
  color VARCHAR(16) NOT NULL DEFAULT '#8f6fb0' COMMENT '画布着色',
  faction_id BIGINT DEFAULT NULL COMMENT '所属阵营，可为空',
  description TEXT DEFAULT NULL COMMENT '说明',
  sort_order INT DEFAULT 0 COMMENT '排序',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_hex_province_name (world_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='世界行省';

DROP PROCEDURE IF EXISTS fsm_add_tile_province;
DELIMITER //
CREATE PROCEDURE fsm_add_tile_province()
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_hex_tile' AND COLUMN_NAME = 'province_id'
  ) THEN
    ALTER TABLE t_hex_tile ADD COLUMN province_id BIGINT DEFAULT NULL COMMENT '所属行省，未划分为空';
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_hex_tile' AND INDEX_NAME = 'idx_hex_tile_province'
  ) THEN
    CREATE INDEX idx_hex_tile_province ON t_hex_tile (world_id, province_id);
  END IF;
END //
DELIMITER ;
CALL fsm_add_tile_province();
DROP PROCEDURE fsm_add_tile_province;

-- 移除已废弃的首府地块设定（capital_col / capital_row），可重复执行
DROP PROCEDURE IF EXISTS fsm_drop_province_capital;
DELIMITER //
CREATE PROCEDURE fsm_drop_province_capital()
BEGIN
  IF EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_hex_province' AND COLUMN_NAME = 'capital_col'
  ) THEN
    ALTER TABLE t_hex_province DROP COLUMN capital_col;
  END IF;
  IF EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_hex_province' AND COLUMN_NAME = 'capital_row'
  ) THEN
    ALTER TABLE t_hex_province DROP COLUMN capital_row;
  END IF;
END //
DELIMITER ;
CALL fsm_drop_province_capital();
DROP PROCEDURE fsm_drop_province_capital;
