-- ============================================
-- 野心声望经验迁移脚本（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < character_ambition_renown_migration.sql
--
-- 规则：
--   1. 野心的每个小目标与终极目标增加 experience（声望经验，0~10000）。
--   2. 现有目标按序回填：4 个小目标分别 100 / 150 / 200 / 250，终极目标 300；总声望正好 1000。
--   3. 角色野心等级改由累计声望经验决定：
--      100 / 250 / 450 / 700 / 1000 分别对应 1 / 2 / 3 / 4 / 5 级；不足 100 为 0 级。
--   4. 已配置 experience 的目标不覆盖；角色 goal_progress 不改写，仅重算兼容字段 ambition_level。
-- 脚本链: ... → character_goal_progress_migration.sql → character_ambition_renown_migration.sql（本脚本）
-- ============================================

USE fantasy_world;

SET SESSION group_concat_max_len = 100000;

-- 1. 小目标补 experience：按顺序回填，保留原 name / description
UPDATE t_character_ambition a
SET a.small_goals = CAST(CONCAT('[', (
    SELECT GROUP_CONCAT(
        JSON_OBJECT(
            'name', j.name,
            'description', j.description,
            'experience', CASE j.rn WHEN 1 THEN 100 WHEN 2 THEN 150 WHEN 3 THEN 200 WHEN 4 THEN 250 ELSE 250 END
        )
        ORDER BY j.rn SEPARATOR ','
    )
    FROM JSON_TABLE(a.small_goals, '$[*]' COLUMNS (
        rn FOR ORDINALITY,
        name VARCHAR(255) PATH '$.name',
        description VARCHAR(1000) PATH '$.description'
    )) j
), ']') AS JSON)
WHERE JSON_VALID(a.small_goals)
  AND JSON_LENGTH(a.small_goals) > 0
  AND JSON_CONTAINS_PATH(a.small_goals, 'one', '$[*].experience') = 0;

-- 2. 终极目标补 experience
UPDATE t_character_ambition
SET final_goal = JSON_OBJECT(
    'name', JSON_UNQUOTE(JSON_EXTRACT(final_goal, '$.name')),
    'description', JSON_UNQUOTE(JSON_EXTRACT(final_goal, '$.description')),
    'experience', 300
)
WHERE JSON_VALID(final_goal)
  AND JSON_EXTRACT(final_goal, '$.name') IS NOT NULL
  AND JSON_CONTAINS_PATH(final_goal, 'one', '$.experience') = 0;

-- 3. 按累计声望经验重算角色野心等级
WITH goal_exp AS (
    SELECT a.id AS ambition_id, j.rn, COALESCE(j.exp, 0) AS exp
    FROM t_character_ambition a
    JOIN JSON_TABLE(a.small_goals, '$[*]' COLUMNS (
        rn FOR ORDINALITY,
        exp INT PATH '$.experience' DEFAULT '0' ON EMPTY DEFAULT '0' ON ERROR
    )) j
    WHERE JSON_VALID(a.small_goals)
), final_exp AS (
    SELECT a.id AS ambition_id,
           COALESCE(CAST(JSON_EXTRACT(a.final_goal, '$.experience') AS UNSIGNED), 0) AS exp
    FROM t_character_ambition a
    WHERE JSON_VALID(a.final_goal)
), renown AS (
    SELECT c.id,
           COALESCE((
               SELECT SUM(CASE WHEN s.completed IN (1, CAST('true' AS JSON))
                               THEN GREATEST(0, s.cnt) * COALESCE(g.exp, 0) ELSE 0 END)
               FROM JSON_TABLE(c.goal_progress, '$.small.*' COLUMNS (
                   rn FOR ORDINALITY,
                   completed TINYINT(1) PATH '$.completed' DEFAULT '0' ON EMPTY DEFAULT '0' ON ERROR,
                   cnt INT PATH '$.count' DEFAULT '0' ON EMPTY DEFAULT '0' ON ERROR
               )) s
               LEFT JOIN goal_exp g ON g.ambition_id = c.ambition_id AND g.rn = s.rn
           ), 0)
           + CASE WHEN JSON_EXTRACT(c.goal_progress, '$.final.completed') IN (CAST('true' AS JSON), 1)
                  THEN GREATEST(0, CAST(JSON_EXTRACT(c.goal_progress, '$.final.count') AS SIGNED))
                       * COALESCE((SELECT exp FROM final_exp WHERE ambition_id = c.ambition_id), 0)
                  ELSE 0 END AS total_exp
    FROM t_character c
    WHERE c.goal_progress IS NOT NULL AND TRIM(c.goal_progress) <> ''
)
UPDATE t_character c
JOIN renown r ON r.id = c.id
SET c.ambition_level = CASE
    WHEN r.total_exp >= 1000 THEN 5
    WHEN r.total_exp >= 700 THEN 4
    WHEN r.total_exp >= 450 THEN 3
    WHEN r.total_exp >= 250 THEN 2
    WHEN r.total_exp >= 100 THEN 1
    ELSE 0
END;

-- 核对：目标经验与重算等级
SELECT id, name, small_goals, final_goal FROM t_character_ambition ORDER BY id LIMIT 3;
SELECT id, name, ambition_level FROM t_character ORDER BY id;
