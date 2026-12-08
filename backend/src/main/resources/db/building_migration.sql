-- ============================================
-- 建筑模块：建筑全局库 + 解锁条件（多条为「且」关系）
-- 执行方式: mysql -uroot -proot < building_migration.sql
--
-- 条件类型 ERA / TECH / ORGANIZATION_FORM / POWER_SYSTEM / COUNCIL_SYSTEM / CULTURE / FAITH
-- ERA 使用 era_code，其余类型使用 node_id。
-- 脚本可重复执行：表按 information_schema 判断，示例数据按 code 判重。
-- 追加顺序：... → world_settlement_migration.sql → building_migration.sql
-- ============================================

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_building (
  id BIGINT NOT NULL AUTO_INCREMENT,
  code VARCHAR(64) NOT NULL COMMENT '建筑唯一标识',
  name VARCHAR(100) NOT NULL COMMENT '建筑名称',
  description TEXT NULL COMMENT '建筑说明',
  category VARCHAR(40) NULL COMMENT '建筑类别',
  effect TEXT NULL COMMENT '建筑效果说明',
  created_at DATETIME NULL,
  updated_at DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_building_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='建筑全局库';

CREATE TABLE IF NOT EXISTS t_building_condition (
  id BIGINT NOT NULL AUTO_INCREMENT,
  building_id BIGINT NOT NULL COMMENT '建筑ID',
  type VARCHAR(30) NOT NULL COMMENT 'ERA/TECH/ORGANIZATION_FORM/POWER_SYSTEM/COUNCIL_SYSTEM/CULTURE/FAITH',
  era_code VARCHAR(20) NULL COMMENT '时代代号，仅 ERA 使用',
  node_id BIGINT NULL COMMENT '节点ID，ERA 以外条件使用',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '展示顺序',
  created_at DATETIME NULL,
  updated_at DATETIME NULL,
  PRIMARY KEY (id),
  KEY idx_building_condition_building (building_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='建筑解锁条件';

-- ---------------- 示例建筑 ----------------
INSERT INTO t_building (code, name, description, category, effect, created_at, updated_at)
SELECT 'BLD_TRIBAL_HALL', '氏族集会所',
       '以木石搭起的公共厅堂，供氏族议事、分配猎物与举行口传仪式。',
       '行政', '提升部落内部的议事效率。', NOW(), NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_building WHERE code = 'BLD_TRIBAL_HALL');

INSERT INTO t_building (code, name, description, category, effect, created_at, updated_at)
SELECT 'BLD_CITY_WALL', '城邦石城墙',
       '环绕城邦的石砌防御墙与塔楼，由石刃打磨后的块石垒成。',
       '军事', '提高城邦防御能力。', NOW(), NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_building WHERE code = 'BLD_CITY_WALL');

INSERT INTO t_building (code, name, description, category, effect, created_at, updated_at)
SELECT 'BLD_ROYAL_ACADEMY', '皇家学院',
       '由王廷设立的学术机构，承担典籍整理、官员培养与术法研究。',
       '文化', '稳定产出学术与治理人才。', NOW(), NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_building WHERE code = 'BLD_ROYAL_ACADEMY');

INSERT INTO t_building (code, name, description, category, effect, created_at, updated_at)
SELECT 'BLD_ASTRAL_TEMPLE', '星辰圣殿',
       '供奉星辰秘仪的观测神殿，祭司在此记录天象并主持占星礼。',
       '宗教', '强化信仰影响力与天象观测。', NOW(), NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_building WHERE code = 'BLD_ASTRAL_TEMPLE');

-- 氏族集会所：需达到部落时代（示例单一条件）
INSERT INTO t_building_condition (building_id, type, era_code, node_id, sort_order, created_at, updated_at)
SELECT b.id, 'ERA', 'TRIBE', NULL, 0, NOW(), NOW()
FROM (SELECT id FROM t_building WHERE code = 'BLD_TRIBAL_HALL') b
WHERE NOT EXISTS (
  SELECT 1 FROM (SELECT building_id, type, era_code FROM t_building_condition) c
  WHERE c.building_id = b.id AND c.type = 'ERA' AND c.era_code = 'TRIBE'
);

-- 城邦石城墙：需城邦时代 + 已研发「石刃打磨」（示例多条件同时满足）
INSERT INTO t_building_condition (building_id, type, era_code, node_id, sort_order, created_at, updated_at)
SELECT b.id, 'ERA', 'CITY_STATE', NULL, 0, NOW(), NOW()
FROM (SELECT id FROM t_building WHERE code = 'BLD_CITY_WALL') b
WHERE NOT EXISTS (
  SELECT 1 FROM (SELECT building_id, type, era_code FROM t_building_condition) c
  WHERE c.building_id = b.id AND c.type = 'ERA' AND c.era_code = 'CITY_STATE'
);

INSERT INTO t_building_condition (building_id, type, era_code, node_id, sort_order, created_at, updated_at)
SELECT b.id, 'TECH', NULL, t.id, 1, NOW(), NOW()
FROM (SELECT id FROM t_building WHERE code = 'BLD_CITY_WALL') b
JOIN t_tech_node t ON t.name = '石刃打磨'
WHERE NOT EXISTS (
  SELECT 1 FROM (SELECT building_id, type, node_id FROM t_building_condition) c
  WHERE c.building_id = b.id AND c.type = 'TECH' AND c.node_id = t.id
);

-- 皇家学院：需帝国时代 + 认可「城邦契约文化」
INSERT INTO t_building_condition (building_id, type, era_code, node_id, sort_order, created_at, updated_at)
SELECT b.id, 'ERA', 'EMPIRE', NULL, 0, NOW(), NOW()
FROM (SELECT id FROM t_building WHERE code = 'BLD_ROYAL_ACADEMY') b
WHERE NOT EXISTS (
  SELECT 1 FROM (SELECT building_id, type, era_code FROM t_building_condition) c
  WHERE c.building_id = b.id AND c.type = 'ERA' AND c.era_code = 'EMPIRE'
);

INSERT INTO t_building_condition (building_id, type, era_code, node_id, sort_order, created_at, updated_at)
SELECT b.id, 'CULTURE', NULL, cu.id, 1, NOW(), NOW()
FROM (SELECT id FROM t_building WHERE code = 'BLD_ROYAL_ACADEMY') b
JOIN t_culture cu ON cu.name = '城邦契约文化'
WHERE NOT EXISTS (
  SELECT 1 FROM (SELECT building_id, type, node_id FROM t_building_condition) c
  WHERE c.building_id = b.id AND c.type = 'CULTURE' AND c.node_id = cu.id
);

-- 星辰圣殿：需国教或认可「星辰秘仪」信仰
INSERT INTO t_building_condition (building_id, type, era_code, node_id, sort_order, created_at, updated_at)
SELECT b.id, 'FAITH', NULL, f.id, 0, NOW(), NOW()
FROM (SELECT id FROM t_building WHERE code = 'BLD_ASTRAL_TEMPLE') b
JOIN t_faith f ON f.name = '星辰秘仪'
WHERE NOT EXISTS (
  SELECT 1 FROM (SELECT building_id, type, node_id FROM t_building_condition) c
  WHERE c.building_id = b.id AND c.type = 'FAITH' AND c.node_id = f.id
);

SELECT 'buildings' AS kind, COUNT(*) AS total FROM t_building
UNION ALL SELECT 'building_conditions', COUNT(*) FROM t_building_condition;
