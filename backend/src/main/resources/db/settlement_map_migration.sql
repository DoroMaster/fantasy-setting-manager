-- ============================================
-- 定居点地图：每个定居点一张独立六边形地图，可在地图上放置建筑
-- 执行方式: mysql -uroot -proot < settlement_map_migration.sql
--
-- 模型：
--   t_settlement_map          定居点地图元数据（一个定居点一张，settlement_id 唯一）
--   t_settlement_map_cell     地图格子（一格最多属于一座建筑实例）
--   t_settlement_building     放置在地图上的建筑实例（关联建筑全局库 t_building）
--
-- 一个建筑实例可占多个格子（多格共享同一 instance_id），一格只能属于一个实例。
-- 脚本可重复执行：表按 information_schema 判断。
-- 追加顺序：... → building_migration.sql → settlement_map_migration.sql
-- ============================================

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_settlement_map (
  id BIGINT NOT NULL AUTO_INCREMENT,
  settlement_id BIGINT NOT NULL COMMENT '所属定居点 t_hex_settlement.id',
  world_id BIGINT NOT NULL COMMENT '所属世界 t_hex_world.id',
  cols INT NOT NULL DEFAULT 9 COMMENT '列数',
  row_count INT NOT NULL DEFAULT 9 COMMENT '行数（避开 ROWS 关键字）',
  seed VARCHAR(64) NULL COMMENT '布局种子',
  created_at DATETIME NULL,
  updated_at DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_settlement_map_settlement (settlement_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定居点地图元数据';

CREATE TABLE IF NOT EXISTS t_settlement_map_cell (
  id BIGINT NOT NULL AUTO_INCREMENT,
  map_id BIGINT NOT NULL COMMENT '定居点地图ID',
  col_no INT NOT NULL COMMENT '列坐标',
  row_no INT NOT NULL COMMENT '行坐标',
  instance_id BIGINT NULL COMMENT '建筑实例ID，NULL 表示空地',
  created_at DATETIME NULL,
  updated_at DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_settlement_cell (map_id, col_no, row_no),
  KEY idx_settlement_cell_instance (instance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定居点地图地块';

CREATE TABLE IF NOT EXISTS t_settlement_building (
  id BIGINT NOT NULL AUTO_INCREMENT,
  map_id BIGINT NOT NULL COMMENT '定居点地图ID',
  building_id BIGINT NOT NULL COMMENT '建筑全局库 t_building.id',
  label VARCHAR(100) NULL COMMENT '地图上显示的自定义名称',
  color VARCHAR(20) NULL COMMENT '标记颜色 #RRGGBB',
  icon VARCHAR(40) NULL COMMENT '标记符号',
  note TEXT NULL COMMENT '备注',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '展示顺序',
  created_at DATETIME NULL,
  updated_at DATETIME NULL,
  PRIMARY KEY (id),
  KEY idx_settlement_building_map (map_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定居点地图上的建筑实例';

SELECT 'settlement_map' AS kind, COUNT(*) AS total FROM t_settlement_map
UNION ALL SELECT 'settlement_map_cell', COUNT(*) FROM t_settlement_map_cell
UNION ALL SELECT 'settlement_building', COUNT(*) FROM t_settlement_building;
