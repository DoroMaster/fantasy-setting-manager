-- ============================================
-- 全局单位来源关联迁移（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < unit_source_migration.sql
--
-- 规则：
--   1. 操典单位（DRILL）必须关联训练操典 t_drill，记 drill_id。
--   2. 制造单位（CRAFTED）必须关联单位图纸 t_blueprint(type=UNIT)，记 blueprint_id。
--   3. 原生单位（NATIVE）不关联来源，两个字段均为 NULL。
--   4. 现有种子单位按稳定代码回填来源；只填空值，不覆盖人工调整。
--   5. 字段只加一次，重复执行不报错、不改已有数据。
-- 脚本链: init.sql → unit_migration.sql → unit_library_migration.sql
--         → unit_tag_migration.sql → unlock_requirement_migration.sql
--         → unit_source_migration.sql（本脚本）
-- ============================================

USE fantasy_world;

-- 1. t_unit.drill_id（来源操典）
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_unit' AND COLUMN_NAME = 'drill_id');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_unit ADD COLUMN drill_id BIGINT NULL COMMENT ''来源操典ID（操典单位）'' AFTER type',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. t_unit.blueprint_id（来源单位图纸）
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_unit' AND COLUMN_NAME = 'blueprint_id');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_unit ADD COLUMN blueprint_id BIGINT NULL COMMENT ''来源图纸ID（制造单位）'' AFTER drill_id',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. 回填种子操典单位：按操典稳定代码取 ID，仅填 NULL
UPDATE t_unit u JOIN t_drill d ON d.code = 'DRILL_SPEARMAN'
SET u.drill_id = d.id WHERE u.code = 'UNIT_SPEARMAN' AND u.drill_id IS NULL;
UPDATE t_unit u JOIN t_drill d ON d.code = 'DRILL_HEAVY'
SET u.drill_id = d.id WHERE u.code = 'UNIT_HEAVY' AND u.drill_id IS NULL;
UPDATE t_unit u JOIN t_drill d ON d.code = 'DRILL_MUSKET'
SET u.drill_id = d.id WHERE u.code = 'UNIT_MUSKET' AND u.drill_id IS NULL;

-- 4. 回填种子制造单位：按图纸稳定代码取 ID，仅填 NULL
UPDATE t_unit u JOIN t_blueprint b ON b.code = 'BP_GOLEM'
SET u.blueprint_id = b.id WHERE u.code = 'UNIT_GOLEM' AND u.blueprint_id IS NULL;
UPDATE t_unit u JOIN t_blueprint b ON b.code = 'BP_STEAM_MECH'
SET u.blueprint_id = b.id WHERE u.code = 'UNIT_STEAM_MECH' AND u.blueprint_id IS NULL;

-- 5. 原生单位清理误填来源
UPDATE t_unit SET drill_id = NULL, blueprint_id = NULL WHERE type = 'NATIVE';

-- 核对：操典单位与制造单位均应有来源
SELECT 'unit_with_source' AS kind,
       SUM(CASE WHEN type = 'DRILL' AND drill_id IS NOT NULL THEN 1 ELSE 0 END) AS drill_linked,
       SUM(CASE WHEN type = 'CRAFTED' AND blueprint_id IS NOT NULL THEN 1 ELSE 0 END) AS crafted_linked,
       SUM(CASE WHEN type IN ('DRILL', 'CRAFTED') AND drill_id IS NULL AND blueprint_id IS NULL THEN 1 ELSE 0 END) AS missing
FROM t_unit;
