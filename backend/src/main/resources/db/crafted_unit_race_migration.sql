-- ============================================================
-- 制造单位（CRAFTED）不设所属种族：清空阵营单位库中制造单位的 race_id。
-- 幂等：重复执行只会更新仍带 race_id 的制造单位。
-- ============================================================

UPDATE fantasy_world.t_faction_unit
SET race_id = NULL
WHERE type = 'CRAFTED' AND race_id IS NOT NULL;

-- 校验：SELECT id, name, type, race_id FROM fantasy_world.t_faction_unit WHERE type = 'CRAFTED';
