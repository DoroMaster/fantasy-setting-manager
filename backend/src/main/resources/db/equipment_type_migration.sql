-- ============================================
-- 装备类型模块迁移脚本（全局树形库）
-- 执行方式: mysql -uroot -proot < equipment_type_migration.sql
--
-- 规则：
--   1. 采用两层树：装备类型（parent_id 为空）-> 装备类别（parent_id 指向类型）。
--   2. 装备类型描述的是装备的大类划分，装备类别描述该大类下的具体形制或用途。
--   3. 父节点种子按「根节点名称」判重，子节点种子按「父节点 + 名称」判重；
--      重复执行不覆盖后续人工编辑，幂等。
-- ============================================

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_equipment_type (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '节点ID',
    parent_id   BIGINT                DEFAULT NULL COMMENT '父节点ID：空为装备类型，非空为装备类别',
    node_type   VARCHAR(20)  NOT NULL DEFAULT 'TYPE' COMMENT '节点层级：TYPE 装备类型 / CATEGORY 装备类别',
    name        VARCHAR(100) NOT NULL                COMMENT '节点名称',
    description TEXT                                 COMMENT '说明（解释名称与内容）',
    sort_order  INT          NOT NULL DEFAULT 0      COMMENT '同级排序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_equipment_type_parent (parent_id),
    KEY idx_equipment_type_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='装备类型树全局库';

-- 父节点：装备类型
INSERT INTO t_equipment_type (parent_id, node_type, name, description, sort_order)
SELECT NULL, 'TYPE', seed.name, seed.description, seed.sort_order
FROM (
    SELECT '武器' AS name, '以杀伤、制服或干扰对手为主要用途的装备大类' AS description, 10 AS sort_order
    UNION ALL SELECT '护甲', '用于防护身体、抵御伤害或承载防护附魔的装备大类', 20
    UNION ALL SELECT '道具', '不直接用于攻防，但提供辅助、装饰或特殊用途的装备大类', 30
    UNION ALL SELECT '能源核心', '为装备提供动力或法术能源的装备大类', 40
) AS seed
WHERE NOT EXISTS (
    SELECT 1 FROM t_equipment_type e WHERE e.parent_id IS NULL AND e.name = seed.name
);

-- 子节点：装备类别
INSERT INTO t_equipment_type (parent_id, node_type, name, description, sort_order)
SELECT p.id, 'CATEGORY', seed.name, seed.description, seed.sort_order
FROM (
    SELECT '武器' AS parent_name, '单手剑' AS name, '可单手持握、以直刃劈刺的近战武器' AS description, 10 AS sort_order
    UNION ALL SELECT '武器', '长矛', '依靠长柄与尖端保持距离的穿刺武器', 20
    UNION ALL SELECT '武器', '弓箭', '以弓弦弹力发射箭矢的远程武器', 30
    UNION ALL SELECT '武器', '法杖', '引导法术并承载施法材料的长柄器具', 40
    UNION ALL SELECT '护甲', '轻甲', '以柔韧材料制成、侧重灵活性的防护装备', 10
    UNION ALL SELECT '护甲', '重甲', '以金属板片或复合结构制成、侧重防护的装备', 20
    UNION ALL SELECT '护甲', '盾牌', '手持抵挡攻击并可用于冲撞的防护装备', 30
    UNION ALL SELECT '道具', '饰品', '佩戴于身体、提供装饰或附带增益的道具', 10
    UNION ALL SELECT '道具', '消耗品', '使用后即失效、用于恢复或施加临时效果的道具', 20
    UNION ALL SELECT '道具', '工具', '用于生产、采集或解开机关的非战斗道具', 30
    UNION ALL SELECT '能源核心', '魔力核心', '储存并释放法术能量的可更换核心', 10
    UNION ALL SELECT '能源核心', '蒸汽核心', '通过加热水产生压力驱动机械的核心', 20
    UNION ALL SELECT '能源核心', '晶石核心', '以天然晶石为介质传导与放大能量的核心', 30
) AS seed
JOIN t_equipment_type p ON p.name = seed.parent_name AND p.parent_id IS NULL
WHERE NOT EXISTS (
    SELECT 1 FROM t_equipment_type e WHERE e.parent_id = p.id AND e.name = seed.name
);

SELECT '装备类型', COUNT(*) FROM t_equipment_type WHERE parent_id IS NULL
UNION ALL
SELECT '装备类别', COUNT(*) FROM t_equipment_type WHERE parent_id IS NOT NULL;
