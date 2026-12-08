-- ============================================================
-- 操典 / 单位图纸：按所选「可配置装备类型」动态保存各类别
-- 新增 equip_category_map：{ "武器": ["长矛"], "护甲": ["盾牌"], "道具": ["工具"] }
-- 历史 weapon_type / armor_type 回填进映射（原名保留兼容）。
-- 幂等：列已存在则不重复添加；映射非空则跳过回填，可重复执行。
-- ============================================================

SET @col_drill = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_drill' AND COLUMN_NAME = 'equip_category_map'
);
SET @sql_drill = IF(@col_drill = 0,
  'ALTER TABLE fantasy_world.t_drill ADD COLUMN equip_category_map TEXT NULL COMMENT ''装备类型到类别的映射（JSON对象）''',
  'SELECT 1');
PREPARE stmt_drill FROM @sql_drill;
EXECUTE stmt_drill;
DEALLOCATE PREPARE stmt_drill;

SET @col_bp = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_blueprint' AND COLUMN_NAME = 'equip_category_map'
);
SET @sql_bp = IF(@col_bp = 0,
  'ALTER TABLE fantasy_world.t_blueprint ADD COLUMN equip_category_map TEXT NULL COMMENT ''装备类型到类别的映射（JSON对象）''',
  'SELECT 1');
PREPARE stmt_bp FROM @sql_bp;
EXECUTE stmt_bp;
DEALLOCATE PREPARE stmt_bp;

-- 操典历史值回填（空值写空数组，单值包装为数组，已是数组则原样写入）
UPDATE fantasy_world.t_drill
SET equip_category_map = JSON_OBJECT(
  '武器', CASE
      WHEN weapon_type IS NULL OR weapon_type = '' THEN JSON_ARRAY()
      WHEN weapon_type LIKE '[%' THEN CAST(weapon_type AS JSON)
      ELSE JSON_ARRAY(weapon_type)
  END,
  '护甲', CASE
      WHEN armor_type IS NULL OR armor_type = '' THEN JSON_ARRAY()
      WHEN armor_type LIKE '[%' THEN CAST(armor_type AS JSON)
      ELSE JSON_ARRAY(armor_type)
  END
)
WHERE equip_category_map IS NULL OR equip_category_map = '';

-- 图纸暂无历史类别字段，初始化为空对象，避免前端解析 NULL
UPDATE fantasy_world.t_blueprint
SET equip_category_map = '{}'
WHERE equip_category_map IS NULL OR equip_category_map = '';

-- 校验：SELECT id, name, equip_category_map FROM fantasy_world.t_drill;
--       SELECT id, name, equip_category_map FROM fantasy_world.t_blueprint;
