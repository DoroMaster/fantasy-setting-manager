-- ============================================
-- 定居点地图：区划功能 + 建筑改为一格一建筑
-- 执行方式: mysql -uroot -proot < settlement_map_district_migration.sql
--
-- 1) 建筑实例不再支持占多格：历史数据中每个实例只保留 id 最小的一格，其余格清空。
-- 2) 新增 t_settlement_district（定居点区划），t_settlement_map_cell 增加 district_id。
-- 脚本幂等：列/表仅在不存在时创建；建筑清理重复执行无副作用。
-- 追加顺序：... → settlement_map_custom_migration.sql → settlement_map_district_migration.sql
-- ============================================

USE fantasy_world;

-- 每座建筑只保留一格（实例 id 相同的最小 cell id），其余格释放
UPDATE t_settlement_map_cell c
LEFT JOIN (
    SELECT instance_id, MIN(id) AS keep_id
    FROM t_settlement_map_cell
    WHERE instance_id IS NOT NULL
    GROUP BY instance_id
) k ON k.instance_id = c.instance_id
SET c.instance_id = NULL, c.updated_at = NOW()
WHERE c.instance_id IS NOT NULL AND c.id <> k.keep_id;

-- 格子归属区划
SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_settlement_map_cell'
      AND COLUMN_NAME = 'district_id'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_settlement_map_cell ADD COLUMN district_id BIGINT NULL COMMENT ''所属区划 t_settlement_district.id'' AFTER instance_id',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS t_settlement_district (
    id BIGINT NOT NULL AUTO_INCREMENT,
    map_id BIGINT NOT NULL COMMENT '定居点地图 t_settlement_map.id',
    name VARCHAR(100) NOT NULL COMMENT '区划名称，同一地图内唯一',
    code VARCHAR(50) DEFAULT NULL COMMENT '可选代号',
    type VARCHAR(30) NOT NULL DEFAULT 'DISTRICT' COMMENT 'DISTRICT/CAPITAL/AUTONOMY/COLONY/FRONTIER',
    color VARCHAR(7) NOT NULL DEFAULT '#8f6fb0' COMMENT '着色与图例颜色 #RRGGBB',
    description TEXT DEFAULT NULL COMMENT '说明',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_settlement_district_map_name (map_id, name),
    KEY idx_settlement_district_map (map_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定居点地图区划';

SELECT 'settlement_map_district' AS kind,
       (SELECT COUNT(*) FROM t_settlement_district) AS districts,
       (SELECT COUNT(*) FROM t_settlement_map_cell WHERE district_id IS NOT NULL) AS district_cells;
