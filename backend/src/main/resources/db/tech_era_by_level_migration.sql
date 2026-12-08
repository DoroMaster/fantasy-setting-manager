-- ============================================
-- 按 DAG 层级为现有科技节点分配时代（幂等）
-- 执行方式: mysql -uroot -proot < tech_era_by_level_migration.sql
--
-- 规则：
--   第 1 层 → 部落，第 2 层 → 城邦，第 3 层 → 帝国；
--   第 4 层按科技树序号交替变化，让各树有差异：
--     (tree_id-7) % 4 = 0 → 全部工业
--                      = 1 → 末端 1 项为界域，其余工业
--                      = 2 → 末端 2 项为界域，其余工业
--                      = 3 → 全部界域
--   注：界域节点随后由 tech_realm_level5_migration.sql 下沉至 DAG 第 5 层（前置改为本树工业节点）。
--   仅更新时代值不同的节点，可重复执行。
-- ============================================

USE fantasy_world;

WITH RECURSIVE levels AS (
    SELECT id, tree_id, 1 AS lvl
    FROM t_tech_node
    WHERE pre_ids IS NULL OR pre_ids = '' OR pre_ids = '[]'
    UNION ALL
    SELECT n.id, n.tree_id, l.lvl + 1
    FROM t_tech_node n
    JOIN levels l ON JSON_CONTAINS(n.pre_ids, CAST(l.id AS JSON))
),
maxlevel AS (
    SELECT id, tree_id, MAX(lvl) AS lvl
    FROM levels
    GROUP BY id, tree_id
),
ranked AS (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY tree_id ORDER BY id) AS rn
    FROM maxlevel
    WHERE lvl = 4
),
target AS (
    SELECT m.id,
           CASE
               WHEN m.lvl = 1 THEN 'TRIBE'
               WHEN m.lvl = 2 THEN 'CITY_STATE'
               WHEN m.lvl = 3 THEN 'EMPIRE'
               WHEN m.lvl = 4 AND ((m.tree_id - 7) % 4 = 0) THEN 'INDUSTRIAL'
               WHEN m.lvl = 4 AND ((m.tree_id - 7) % 4 = 1) THEN IF(r.rn = 4, 'REALM', 'INDUSTRIAL')
               WHEN m.lvl = 4 AND ((m.tree_id - 7) % 4 = 2) THEN IF(r.rn >= 3, 'REALM', 'INDUSTRIAL')
               WHEN m.lvl = 4 THEN 'REALM'
           END AS era
    FROM maxlevel m
    LEFT JOIN ranked r ON r.id = m.id
)
UPDATE t_tech_node n
JOIN target t ON t.id = n.id
SET n.era = t.era
WHERE n.era <> t.era;

-- 核对：各时代节点数（应为 部落 20 / 城邦 40 / 帝国 60 / 工业 45 / 界域 35）
SELECT era, COUNT(*) AS total
FROM t_tech_node
GROUP BY era
ORDER BY FIELD(era, 'TRIBE', 'CITY_STATE', 'EMPIRE', 'INDUSTRIAL', 'REALM');
