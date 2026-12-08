-- ============================================
-- 战争事件关联阵营：为 JOIN/EXIT 事件增加 faction_id
-- 幂等脚本，可重复执行
--   1. t_war_event 增加 faction_id 列（关联 t_faction.id）
--   2. 将现有示例 JOIN/EXIT 事件规范化：关联到「森罗同盟」并使用规范标题
--   3. 说明：faction_id 仅用于 JOIN/EXIT 事件的阵营关联，其它类型可为空
-- ============================================

USE fantasy_world;

-- 1. 加列（MySQL 8 不支持 IF NOT EXISTS，用 information_schema 判断）
SET @col_count = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 't_war_event'
      AND COLUMN_NAME = 'faction_id'
);
SET @sql = IF(@col_count = 0,
    'ALTER TABLE t_war_event ADD COLUMN faction_id BIGINT DEFAULT NULL COMMENT ''关联阵营ID（JOIN/EXIT 事件）'' AFTER calendar_day',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 规范化示例事件：关联到森罗同盟（id=3），标题由阵营名自动生成口径
UPDATE t_war_event
SET faction_id = (SELECT id FROM t_faction WHERE name = '森罗同盟' LIMIT 1),
    title = CASE WHEN event_type = 'JOIN' THEN '森罗同盟加入战争' ELSE '森罗同盟退出战争' END
WHERE event_type = 'JOIN' AND title = '矮人远征军加入'
   OR event_type = 'EXIT' AND title = '矮人撤军';

-- 3. 兜底：清除无效阵营引用（阵营被删除后的残留）
UPDATE t_war_event
SET faction_id = NULL
WHERE faction_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM t_faction WHERE t_faction.id = t_war_event.faction_id);
