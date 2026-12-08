-- ----------------------------------------------------------------------------
-- 联盟团结度条目基础值下调（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 团结度改为六项条目之和、且单项与总分都不再设 100 上限后，把六项默认基础值
-- 由 60 / 60 / 60 / 70 / 60 / 100 下调为 30 / 30 / 30 / 35 / 30 / 50。
-- 仅下调仍保持旧默认值的条目；用户自定义过的基础值不会被覆盖。
-- ----------------------------------------------------------------------------

USE fantasy_world;

UPDATE t_alliance_cohesion_item
SET base_value = CASE code
        WHEN 'CULTURE' THEN 30
        WHEN 'FAITH' THEN 30
        WHEN 'RACE' THEN 30
        WHEN 'IDEOLOGY' THEN 35
        WHEN 'DIPLOMACY' THEN 30
        WHEN 'SCALE' THEN 50
        ELSE base_value
    END
WHERE (code = 'CULTURE' AND base_value = 60)
   OR (code = 'FAITH' AND base_value = 60)
   OR (code = 'RACE' AND base_value = 60)
   OR (code = 'IDEOLOGY' AND base_value = 70)
   OR (code = 'DIPLOMACY' AND base_value = 60)
   OR (code = 'SCALE' AND base_value = 100);

-- 核对：
-- SELECT code, base_value FROM t_alliance_cohesion_item ORDER BY sort_order;
