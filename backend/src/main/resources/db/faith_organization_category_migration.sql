-- ----------------------------------------------------------------------------
-- 派系组织分类收敛：原八个子分类（战争 / 魔法 / 神职 / 组织 / 献祭 / 戒律 / 来世 / 婚姻）
-- 合并为四大分类：GOAL 派系目标 / ORGANIZATION 组织方式 / RITUAL 礼仪戒律 / LIFESTYLE 生活方式。
-- 幂等：首次执行按旧分类映射并重新编号；复跑时四类内部按既有 sort_order 重排，结果不变。
-- 建议在 faith_sect_migration.sql 之后执行。
-- ----------------------------------------------------------------------------

ALTER TABLE t_faith_doctrine
    MODIFY COLUMN category VARCHAR(20) NOT NULL
    COMMENT '派系组织分类：GOAL派系目标/ORGANIZATION组织方式/RITUAL礼仪戒律/LIFESTYLE生活方式';

UPDATE t_faith_doctrine d
JOIN (
    SELECT id,
           new_category,
           ROW_NUMBER() OVER (
               PARTITION BY new_category
               ORDER BY legacy_rank, COALESCE(sort_order, 0), id
           ) AS rn
    FROM (
        SELECT id,
               CASE category
                   WHEN 'WARFARE' THEN 'GOAL'
                   WHEN 'MAGIC' THEN 'GOAL'
                   WHEN 'CLERGY' THEN 'ORGANIZATION'
                   WHEN 'ORGANIZATION' THEN 'ORGANIZATION'
                   WHEN 'SACRIFICE' THEN 'RITUAL'
                   WHEN 'ASCETICISM' THEN 'RITUAL'
                   WHEN 'AFTERLIFE' THEN 'RITUAL'
                   WHEN 'MARRIAGE' THEN 'LIFESTYLE'
                   ELSE category
               END AS new_category,
               CASE category
                   WHEN 'WARFARE' THEN 1
                   WHEN 'MAGIC' THEN 2
                   WHEN 'CLERGY' THEN 1
                   WHEN 'ORGANIZATION' THEN 2
                   WHEN 'SACRIFICE' THEN 1
                   WHEN 'ASCETICISM' THEN 2
                   WHEN 'AFTERLIFE' THEN 3
                   WHEN 'MARRIAGE' THEN 1
                   ELSE 9
               END AS legacy_rank,
               sort_order
        FROM t_faith_doctrine
    ) mapped
) ranked ON ranked.id = d.id
SET d.category = ranked.new_category,
    d.sort_order = ranked.rn * 10;
