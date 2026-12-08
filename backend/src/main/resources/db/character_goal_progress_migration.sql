-- ============================================
-- 角色目标进度迁移脚本（幂等，可重复执行）
-- 执行方式: mysql -uroot -proot < character_goal_progress_migration.sql
--
-- 规则：
--   1. t_character 增加 goal_progress（TEXT），保存每个目标的完成状态、完成次数与完成说明。
--   2. 结构：{ambitionId, small: {"0": {completed,count,note}, ...}, final: {completed,count,note}}。
--   3. 历史数据按野心目标顺序迁移：前 N 个小目标标记完成，超出目标数量的重复次数计入最后一个小目标；
--      终极目标按 final_goal_completed 迁移。
--   4. 野心等级由「已完成小目标的完成次数合计 + 终极目标已完成」派生；终极目标未完成时最高 4 级，完成后才可达 5 级。
-- 脚本链: ... → character_module_migration.sql → character_skill_pre_level_migration.sql
--          → character_identity_effect_migration.sql → character_goal_progress_migration.sql（本脚本）
-- ============================================

USE fantasy_world;

SET @db = 'fantasy_world';

-- 1. 增加目标进度列
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
          WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character' AND COLUMN_NAME = 'goal_progress');
SET @sql = IF(@c = 0,
    'ALTER TABLE t_character ADD COLUMN goal_progress TEXT NULL COMMENT ''角色目标进度（JSON：每个目标的完成状态、次数与说明）'' AFTER final_goal_completed',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 历史进度迁移：仅对尚未生成 goal_progress 的角色执行，不覆盖已编辑进度
UPDATE t_character c
LEFT JOIN t_character_ambition a ON a.id = c.ambition_id
SET c.goal_progress = JSON_OBJECT(
    'ambitionId', c.ambition_id,
    'small', COALESCE((
        SELECT JSON_OBJECTAGG(
            g.rn - 1,
            JSON_OBJECT(
                'completed', IF(g.rn <= LEAST(COALESCE(c.small_goal_completions, 0), g.goal_count),
                                CAST('true' AS JSON), CAST('false' AS JSON)),
                'count', CASE
                    WHEN g.rn > LEAST(COALESCE(c.small_goal_completions, 0), g.goal_count) THEN 0
                    WHEN g.rn < LEAST(COALESCE(c.small_goal_completions, 0), g.goal_count) THEN 1
                    ELSE GREATEST(1, COALESCE(c.small_goal_completions, 0) - g.goal_count + 1)
                END,
                'note', ''
            )
        )
        FROM (
            SELECT rn,
                   JSON_LENGTH(CASE WHEN a.small_goals IS NULL OR TRIM(a.small_goals) = ''
                                    THEN '[]' ELSE a.small_goals END) AS goal_count
            FROM JSON_TABLE(
                CASE WHEN a.small_goals IS NULL OR TRIM(a.small_goals) = ''
                     THEN '[]' ELSE a.small_goals END,
                '$[*]' COLUMNS (rn FOR ORDINALITY)
            ) AS jt
        ) g
    ), JSON_OBJECT()),
    'final', JSON_OBJECT(
        'completed', IF(COALESCE(c.final_goal_completed, 0) = 1,
                        CAST('true' AS JSON), CAST('false' AS JSON)),
        'count', IF(COALESCE(c.final_goal_completed, 0) = 1, 1, 0),
        'note', ''
    )
)
WHERE c.goal_progress IS NULL OR TRIM(c.goal_progress) = '';

-- 3. 按新等级规则重算兼容字段：终极目标未完成时野心等级封顶 4 级
WITH goal_stats AS (
    SELECT c.id,
           COALESCE((
               SELECT SUM(CASE WHEN s.completed IN (1, CAST('true' AS JSON)) THEN GREATEST(0, s.cnt) ELSE 0 END)
               FROM JSON_TABLE(c.goal_progress, '$.small.*' COLUMNS (
                   completed TINYINT(1) PATH '$.completed' DEFAULT '0' ON EMPTY DEFAULT '0' ON ERROR,
                   cnt INT PATH '$.count' DEFAULT '0' ON EMPTY DEFAULT '0' ON ERROR
               )) s
           ), 0) AS small_count,
           CASE WHEN JSON_EXTRACT(c.goal_progress, '$.final.completed') IN (CAST('true' AS JSON), 1)
                THEN 1 ELSE 0 END AS final_done
    FROM t_character c
    WHERE c.goal_progress IS NOT NULL AND TRIM(c.goal_progress) <> ''
)
UPDATE t_character c
JOIN goal_stats g ON g.id = c.id
SET c.small_goal_completions = g.small_count,
    c.final_goal_completed = g.final_done,
    c.ambition_level = CASE WHEN g.final_done = 1 THEN 5 ELSE LEAST(4, 1 + g.small_count) END;

-- 核对：列定义与历史迁移结果
SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 't_character' AND COLUMN_NAME = 'goal_progress';

SELECT id, name, ambition_id, small_goal_completions, final_goal_completed, goal_progress
FROM t_character
ORDER BY id;
