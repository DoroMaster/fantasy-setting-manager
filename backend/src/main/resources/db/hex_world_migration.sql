-- 六边形世界设计器：建表脚本（可重复执行）
-- 执行顺序：hex_world_migration.sql -> hex_world_seed.sql

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_hex_world (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL COMMENT '世界名称',
  col_count INT NOT NULL COMMENT '六边形列数',
  row_count INT NOT NULL COMMENT '六边形行数',
  seed VARCHAR(64) DEFAULT NULL COMMENT '生成种子',
  description TEXT DEFAULT NULL COMMENT '世界简介',
  sort_order INT DEFAULT 0 COMMENT '排序',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='六边形世界';

CREATE TABLE IF NOT EXISTS t_hex_tile (
  id BIGINT NOT NULL AUTO_INCREMENT,
  world_id BIGINT NOT NULL COMMENT '所属世界',
  col_no INT NOT NULL COMMENT '列坐标',
  row_no INT NOT NULL COMMENT '行坐标（odd-r 偏移）',
  terrain VARCHAR(20) NOT NULL COMMENT '地形代码',
  landform VARCHAR(20) DEFAULT NULL COMMENT '地貌代码，可为空',
  resources TEXT DEFAULT NULL COMMENT '资源代码 JSON 数组',
  note VARCHAR(200) DEFAULT NULL COMMENT '地块备注',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_hex_tile (world_id, col_no, row_no),
  KEY idx_hex_tile_row (world_id, row_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='六边形地块';

-- 盖亚世界：180 × 94 = 16,920 地块
INSERT INTO t_hex_world (name, col_count, row_count, seed, description, sort_order)
SELECT '盖亚世界', 180, 94, 'gaia-2026', '由固定种子程序化生成的六边形奇幻世界', 0
WHERE NOT EXISTS (SELECT 1 FROM t_hex_world WHERE name = '盖亚世界');
