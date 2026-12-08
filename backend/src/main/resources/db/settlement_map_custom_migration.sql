-- ============================================
-- 定居点地图扩展：允许建筑实例不关联全局建筑库（地图内自定义建筑）
-- 执行方式: mysql -uroot -proot < settlement_map_custom_migration.sql
--
-- building_id = NULL 表示该建筑实例由定居点地图自定义，名称/颜色/符号直接存在实例上。
-- 脚本幂等：只修改列可空性，不改动历史数据。
-- 追加顺序：... → settlement_map_river_migration.sql → settlement_map_custom_migration.sql
-- ============================================

USE fantasy_world;

ALTER TABLE t_settlement_building
  MODIFY COLUMN building_id BIGINT NULL COMMENT '建筑全局库 t_building.id，NULL 表示地图内自定义建筑';

SELECT COUNT(*) AS global_buildings FROM t_settlement_building WHERE building_id IS NOT NULL
UNION ALL
SELECT COUNT(*) AS custom_buildings FROM t_settlement_building WHERE building_id IS NULL;
