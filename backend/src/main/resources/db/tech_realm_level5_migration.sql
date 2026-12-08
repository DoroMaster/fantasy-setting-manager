-- ============================================
-- 界域科技下沉至 DAG 第五层（幂等）
-- 执行方式: mysql -uroot -proot < tech_realm_level5_migration.sql
--
-- 背景：原有 20 棵树均为 4 层（部落→城邦→帝国→第 4 层），
--       第 4 层按树序号循环分配为 全工业 / 1 界域 / 2 界域 / 全界域。
--       现要求界域属于第五层，因此：
--         1. 模式 0（全工业）保持不变；
--         2. 模式 1 / 2 的界域节点保留界域时代，前置改为本树的工业节点，
--            使其在画布上落入第 5 层；
--         3. 模式 3（全界域）拆成 2 个工业（第 4 层）+ 2 个界域（第 5 层），
--            界域前置分别指向这 2 个工业节点。
--       时代字段仍为 INDUSTRIAL / REALM，前置关系按上述规则重写。
--       脚本只更新时代或前置不同的记录，可重复执行。
-- ============================================

USE fantasy_world;

-- 1) 重新分配时代：第 4 层按树序号确定工业 / 界域目标值
WITH fourth AS (
    SELECT id, tree_id, era,
           ROW_NUMBER() OVER (PARTITION BY tree_id ORDER BY id) AS rn
    FROM t_tech_node
    WHERE era IN ('INDUSTRIAL', 'REALM')
),
target AS (
    SELECT f.id,
           CASE
               WHEN (f.tree_id - 7) % 4 = 0 THEN 'INDUSTRIAL'
               WHEN (f.tree_id - 7) % 4 = 1 THEN IF(f.rn = 4, 'REALM', 'INDUSTRIAL')
               WHEN (f.tree_id - 7) % 4 = 2 THEN IF(f.rn >= 3, 'REALM', 'INDUSTRIAL')
               ELSE IF(f.rn >= 3, 'REALM', 'INDUSTRIAL')
           END AS target_era
    FROM fourth f
)
UPDATE t_tech_node n
JOIN target t ON t.id = n.id
SET n.era = t.target_era
WHERE n.era <> t.target_era;

-- 2) 将界域节点的前置改为本树第 4 层的工业节点，使其层级变为 5。
--    界域节点按 id 顺序与本树工业节点循环配对，使连线分布均匀。
WITH fourth AS (
    SELECT id, tree_id, era,
           ROW_NUMBER() OVER (PARTITION BY tree_id ORDER BY id) AS rn
    FROM t_tech_node
    WHERE era IN ('INDUSTRIAL', 'REALM')
),
target AS (
    SELECT f.id, f.tree_id,
           CASE
               WHEN (f.tree_id - 7) % 4 = 0 THEN 'INDUSTRIAL'
               WHEN (f.tree_id - 7) % 4 = 1 THEN IF(f.rn = 4, 'REALM', 'INDUSTRIAL')
               WHEN (f.tree_id - 7) % 4 = 2 THEN IF(f.rn >= 3, 'REALM', 'INDUSTRIAL')
               ELSE IF(f.rn >= 3, 'REALM', 'INDUSTRIAL')
           END AS target_era
    FROM fourth f
),
industry AS (
    SELECT t.id, t.tree_id,
           ROW_NUMBER() OVER (PARTITION BY t.tree_id ORDER BY t.id) AS ind_rn
    FROM target t
    WHERE t.target_era = 'INDUSTRIAL'
),
realm_nodes AS (
    SELECT t.id, t.tree_id,
           ROW_NUMBER() OVER (PARTITION BY t.tree_id ORDER BY t.id) AS realm_rn,
           (SELECT COUNT(*) FROM industry i2 WHERE i2.tree_id = t.tree_id) AS ind_cnt
    FROM target t
    WHERE t.target_era = 'REALM'
),
pairing AS (
    SELECT r.id AS realm_id, i.id AS ind_id
    FROM realm_nodes r
    JOIN industry i
      ON i.tree_id = r.tree_id
     AND i.ind_rn = ((r.realm_rn - 1) % r.ind_cnt) + 1
)
UPDATE t_tech_node n
JOIN pairing p ON p.realm_id = n.id
SET n.pre_ids = CAST(JSON_ARRAY(p.ind_id) AS CHAR)
WHERE CAST(n.pre_ids AS CHAR) <> CAST(JSON_ARRAY(p.ind_id) AS CHAR);

-- 核对：各时代节点数（应为 部落 20 / 城邦 40 / 帝国 60 / 工业 55 / 界域 25）
SELECT era, COUNT(*) AS total
FROM t_tech_node
GROUP BY era
ORDER BY FIELD(era, 'TRIBE', 'CITY_STATE', 'EMPIRE', 'INDUSTRIAL', 'REALM');
