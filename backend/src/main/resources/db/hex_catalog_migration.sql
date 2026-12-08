-- 世界地图目录管理迁移脚本（可重复执行）
-- 依赖：hex_world_migration.sql（t_hex_tile 已存在）
-- 首次启动时由 HexCatalogService 从 hex-catalog.json 灌入初始目录，之后以本表为准。

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_hex_catalog (
  id BIGINT NOT NULL AUTO_INCREMENT,
  kind VARCHAR(16) NOT NULL COMMENT 'TERRAIN / LANDFORM / RESOURCE',
  code VARCHAR(64) NOT NULL COMMENT '稳定代码，创建后不修改',
  label VARCHAR(64) NOT NULL COMMENT '显示名称',
  color VARCHAR(16) DEFAULT NULL COMMENT '地形/资源颜色，#RRGGBB',
  allowed_terrains TEXT DEFAULT NULL COMMENT 'JSON 数组：允许出现的地形代码',
  description TEXT DEFAULT NULL COMMENT '说明',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_hex_catalog_kind_code (kind, code),
  KEY idx_hex_catalog_kind_sort (kind, sort_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='世界地图地形/地貌/资源目录';
