-- ============================================
-- 信仰模块：移除神祇谱系功能（幂等）
-- 执行方式: mysql -uroot -proot < faith_deity_removal_migration.sql
--
-- 须在 faith_migration.sql 之后执行（现有库上用于清理历史神祇表）。
-- faith_migration.sql 已不再创建该表，全新库执行本脚本也不会产生副作用。
-- 本脚本可重复执行：DROP TABLE IF EXISTS。
-- ============================================

USE fantasy_world;

DROP TABLE IF EXISTS t_faith_deity;

SELECT 'faith deity feature removed' AS status,
       (SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_deity') AS deity_tables;
