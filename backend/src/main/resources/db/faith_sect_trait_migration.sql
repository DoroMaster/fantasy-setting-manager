-- ============================================
-- 信仰派系美德与罪恶迁移脚本（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < faith_sect_trait_migration.sql
--
-- 规则：
--   1. 新建派系与角色特质的关联表 t_faith_sect_trait。
--   2. 每个派系可从角色特质库选择最多 7 个美德与 7 个罪恶。
--   3. 同一特质在同一派系内只能归类一次（VIRTUE 或 VICE），由唯一键保证。
-- 脚本链: ... → faith_sect_migration.sql → faith_sect_relation_migration.sql
--          → faith_sect_trait_migration.sql（本脚本）
-- ============================================

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_faith_sect_trait (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    sect_id BIGINT NOT NULL COMMENT '派系ID，来自 t_faith_sect',
    trait_id BIGINT NOT NULL COMMENT '角色特质ID，来自 t_character_trait',
    trait_kind VARCHAR(10) NOT NULL COMMENT '归类：VIRTUE 美德 / VICE 罪恶',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '派系内展示顺序',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faith_sect_trait (sect_id, trait_id),
    KEY idx_faith_sect_trait_kind (sect_id, trait_kind, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='信仰派系美德与罪恶（角色特质引用）';

-- 核对：表结构与索引
SHOW INDEX FROM t_faith_sect_trait;
