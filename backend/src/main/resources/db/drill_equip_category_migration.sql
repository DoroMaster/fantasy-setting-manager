-- ============================================================
-- 训练操典「使用武器类别 / 使用护甲类别」由单值改为多选
-- 历史自由文本统一转为 JSON 字符串数组，例如 "长柄武器" -> '["长柄武器"]'
-- 幂等：已转成数组（以 [ 开头）、空值与 NULL 均跳过，可重复执行
-- ============================================================

UPDATE fantasy_world.t_drill
SET weapon_type = CONCAT('["',
      REPLACE(REPLACE(weapon_type, '\\', '\\\\'), '"', '\\"'), '"]')
WHERE weapon_type IS NOT NULL
  AND weapon_type <> ''
  AND weapon_type NOT LIKE '[%';

UPDATE fantasy_world.t_drill
SET armor_type = CONCAT('["',
      REPLACE(REPLACE(armor_type, '\\', '\\\\'), '"', '\\"'), '"]')
WHERE armor_type IS NOT NULL
  AND armor_type <> ''
  AND armor_type NOT LIKE '[%';

-- 校验：SELECT id, name, weapon_type, armor_type FROM fantasy_world.t_drill;
