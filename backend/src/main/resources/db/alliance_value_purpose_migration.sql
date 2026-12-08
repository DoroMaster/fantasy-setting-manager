-- ============================================
-- 联盟价值观与联盟目的特有价值观迁移脚本
-- 执行方式: mysql -uroot -proot < alliance_value_purpose_migration.sql
--
-- 规则：
--   1. t_value_axis 增加 purpose_id，category 新增 ALLIANCE_PURPOSE；
--      目的特有轴归某个联盟目的所有，仅采用该目的的联盟可选。
--   2. t_alliance_value_selection 保存每个联盟在每条可用价值观轴上的一档选择。
--   3. 幂等：重复执行不会重复加列、建表或重复写入示例轴与尺度，不覆盖用户编辑。
-- ============================================

USE fantasy_world;

-- 1. t_value_axis 增加 purpose_id（MySQL 8.0 无 ADD COLUMN IF NOT EXISTS，用 INFORMATION_SCHEMA 判定）
SET @purpose_col = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_value_axis' AND COLUMN_NAME = 'purpose_id'
);
SET @ddl = IF(@purpose_col = 0,
    'ALTER TABLE t_value_axis ADD COLUMN purpose_id BIGINT NULL COMMENT ''所属联盟目的ID（仅联盟目的特有轴使用）'' AFTER faith_id',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 归属目的索引
SET @idx_exists = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_value_axis' AND INDEX_NAME = 'idx_value_axis_purpose'
);
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE t_value_axis ADD KEY idx_value_axis_purpose (category, purpose_id)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 联盟价值观选择表：一条轴一档，一条轴每个联盟只保留一行
CREATE TABLE IF NOT EXISTS t_alliance_value_selection (
    id          BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    alliance_id BIGINT NOT NULL COMMENT '联盟ID',
    axis_id     BIGINT NOT NULL COMMENT '价值观轴ID',
    option_id   BIGINT NOT NULL COMMENT '所选尺度ID',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_alliance_value_selection (alliance_id, axis_id),
    KEY idx_alliance_value_selection_alliance (alliance_id),
    KEY idx_alliance_value_selection_axis (axis_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='联盟价值观选择';

-- 4. 五个内置联盟目的各一条目的特有价值观轴（轴存在即跳过，不覆盖用户编辑）
INSERT INTO t_value_axis (code, name, description, category, purpose_id, left_name, right_name, sort_order)
SELECT 'ALLIANCE_PURPOSE_MILITARY_VALUES', '威慑与怀柔',
       '军事同盟在强力威慑与安抚怀柔之间的取向。',
       'ALLIANCE_PURPOSE', p.id, '威慑', '怀柔', 15
FROM t_alliance_purpose p
WHERE p.code = 'MILITARY_PACT'
  AND NOT EXISTS (SELECT 1 FROM t_value_axis WHERE code = 'ALLIANCE_PURPOSE_MILITARY_VALUES');

INSERT INTO t_value_axis (code, name, description, category, purpose_id, left_name, right_name, sort_order)
SELECT 'ALLIANCE_PURPOSE_TRADE_VALUES', '互通与壁垒',
       '商贸联合在自由互通与设限保护之间的取向。',
       'ALLIANCE_PURPOSE', p.id, '互通', '壁垒', 16
FROM t_alliance_purpose p
WHERE p.code = 'TRADE_UNION'
  AND NOT EXISTS (SELECT 1 FROM t_value_axis WHERE code = 'ALLIANCE_PURPOSE_TRADE_VALUES');

INSERT INTO t_value_axis (code, name, description, category, purpose_id, left_name, right_name, sort_order)
SELECT 'ALLIANCE_PURPOSE_SACRED_VALUES', '教义与变通',
       '神圣契约在严守教义与因时变通之间的取向。',
       'ALLIANCE_PURPOSE', p.id, '教义', '变通', 17
FROM t_alliance_purpose p
WHERE p.code = 'SACRED_COVENANT'
  AND NOT EXISTS (SELECT 1 FROM t_value_axis WHERE code = 'ALLIANCE_PURPOSE_SACRED_VALUES');

INSERT INTO t_value_axis (code, name, description, category, purpose_id, left_name, right_name, sort_order)
SELECT 'ALLIANCE_PURPOSE_RESEARCH_VALUES', '共享与独占',
       '研究合作在开放共享与保密独占之间的取向。',
       'ALLIANCE_PURPOSE', p.id, '共享', '独占', 18
FROM t_alliance_purpose p
WHERE p.code = 'RESEARCH_COOP'
  AND NOT EXISTS (SELECT 1 FROM t_value_axis WHERE code = 'ALLIANCE_PURPOSE_RESEARCH_VALUES');

INSERT INTO t_value_axis (code, name, description, category, purpose_id, left_name, right_name, sort_order)
SELECT 'ALLIANCE_PURPOSE_ORDER_VALUES', '一统与自治',
       '至高秩序在高度一统与成员自治之间的取向。',
       'ALLIANCE_PURPOSE', p.id, '一统', '自治', 19
FROM t_alliance_purpose p
WHERE p.code = 'SUPREME_ORDER'
  AND NOT EXISTS (SELECT 1 FROM t_value_axis WHERE code = 'ALLIANCE_PURPOSE_ORDER_VALUES');

-- 5. 威慑与怀柔：五档合计均为 0
INSERT INTO t_value_option (axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT a.id, s.code, s.name, s.description, s.destruction, s.fusion, s.`order`, s.reason, s.nature, s.sort_order
FROM t_value_axis a
JOIN (
    SELECT 'EXTREME_A' AS code, '穷兵极武' AS name, '以压倒性武力迫使对方屈服，不惜承担冲突代价。' AS description,
           4 AS destruction, 0 AS fusion, 4 AS `order`, -4 AS reason, -4 AS nature, 1 AS sort_order
    UNION ALL SELECT 'MODERATE_A', '屯兵示威', '以可见的军事准备形成压力，但仍保留回旋余地。',
           2, 0, 2, -2, -2, 2
    UNION ALL SELECT 'NEUTRAL', '止戈为武', '威慑与怀柔相济，以制止冲突为最高目标。',
           0, 0, 0, 0, 0, 3
    UNION ALL SELECT 'MODERATE_B', '怀柔远人', '以安抚与恩惠争取远方归附，减少武力对抗。',
           -2, 0, -2, 2, 2, 4
    UNION ALL SELECT 'EXTREME_B', '偃武修文', '彻底放下武力，以文德与礼乐维系同盟关系。',
           -4, 0, -4, 4, 4, 5
) s ON 1 = 1
WHERE a.code = 'ALLIANCE_PURPOSE_MILITARY_VALUES'
  AND NOT EXISTS (SELECT 1 FROM t_value_option o WHERE o.axis_id = a.id);

-- 6. 互通与壁垒：五档合计均为 0
INSERT INTO t_value_option (axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT a.id, s.code, s.name, s.description, s.destruction, s.fusion, s.`order`, s.reason, s.nature, s.sort_order
FROM t_value_axis a
JOIN (
    SELECT 'EXTREME_A' AS code, '互通有无' AS name, '最大限度开放成员间贸易与流通，互通各方所有。' AS description,
           0 AS destruction, -4 AS fusion, 2 AS `order`, 4 AS reason, -2 AS nature, 1 AS sort_order
    UNION ALL SELECT 'MODERATE_A', '轻关易道', '降低关卡与流通阻碍，让往来更为顺畅。',
           0, -2, 1, 2, -1, 2
    UNION ALL SELECT 'NEUTRAL', '通商互利', '开放与保护并重，以互利为尺度。',
           0, 0, 0, 0, 0, 3
    UNION ALL SELECT 'MODERATE_B', '设关限通', '设关卡筛选往来，保护成员内部市场。',
           0, 2, -1, -2, 1, 4
    UNION ALL SELECT 'EXTREME_B', '闭关绝市', '切断外部商业往来，以自给自足维系联盟。',
           0, 4, -2, -4, 2, 5
) s ON 1 = 1
WHERE a.code = 'ALLIANCE_PURPOSE_TRADE_VALUES'
  AND NOT EXISTS (SELECT 1 FROM t_value_option o WHERE o.axis_id = a.id);

-- 7. 教义与变通：五档合计均为 0
INSERT INTO t_value_option (axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT a.id, s.code, s.name, s.description, s.destruction, s.fusion, s.`order`, s.reason, s.nature, s.sort_order
FROM t_value_axis a
JOIN (
    SELECT 'EXTREME_A' AS code, '教条如一' AS name, '一切以神圣教义为准，不允许任何偏离。' AS description,
           0 AS destruction, 4 AS fusion, -4 AS `order`, 0 AS reason, 0 AS nature, 1 AS sort_order
    UNION ALL SELECT 'MODERATE_A', '恪守仪轨', '严格遵循既定仪式与规范，保留少量解释空间。',
           0, 2, -2, 0, 0, 2
    UNION ALL SELECT 'NEUTRAL', '因时损益', '在教义与环境之间权衡，取适度之道。',
           0, 0, 0, 0, 0, 3
    UNION ALL SELECT 'MODERATE_B', '权宜变通', '为现实需要调整教义的应用方式。',
           0, -2, 2, 0, 0, 4
    UNION ALL SELECT 'EXTREME_B', '离经叛道', '彻底摆脱既有教义束缚，另立新解。',
           0, -4, 4, 0, 0, 5
) s ON 1 = 1
WHERE a.code = 'ALLIANCE_PURPOSE_SACRED_VALUES'
  AND NOT EXISTS (SELECT 1 FROM t_value_option o WHERE o.axis_id = a.id);

-- 8. 共享与独占：五档合计均为 0
INSERT INTO t_value_option (axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT a.id, s.code, s.name, s.description, s.destruction, s.fusion, s.`order`, s.reason, s.nature, s.sort_order
FROM t_value_axis a
JOIN (
    SELECT 'EXTREME_A' AS code, '天下共研' AS name, '把知识完全公开，所有成员共同研究。' AS description,
           0 AS destruction, 0 AS fusion, -2 AS `order`, 4 AS reason, -2 AS nature, 1 AS sort_order
    UNION ALL SELECT 'MODERATE_A', '互通学术', '在成员之间开放学术往来，共享阶段性成果。',
           0, 0, -1, 2, -1, 2
    UNION ALL SELECT 'NEUTRAL', '公开论辩', '以公开讨论检验知识，兼顾开放与秩序。',
           0, 0, 0, 0, 0, 3
    UNION ALL SELECT 'MODERATE_B', '限域共享', '只向特定成员开放研究，控制成果流向。',
           0, 0, 1, -2, 1, 4
    UNION ALL SELECT 'EXTREME_B', '秘不外传', '把知识视为独占资源，严防外泄。',
           0, 0, 2, -4, 2, 5
) s ON 1 = 1
WHERE a.code = 'ALLIANCE_PURPOSE_RESEARCH_VALUES'
  AND NOT EXISTS (SELECT 1 FROM t_value_option o WHERE o.axis_id = a.id);

-- 9. 一统与自治：五档合计均为 0
INSERT INTO t_value_option (axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT a.id, s.code, s.name, s.description, s.destruction, s.fusion, s.`order`, s.reason, s.nature, s.sort_order
FROM t_value_axis a
JOIN (
    SELECT 'EXTREME_A' AS code, '一统天下' AS name, '由联盟集中裁断一切事务，成员完全服从统一安排。' AS description,
           0 AS destruction, 0 AS fusion, 4 AS `order`, -4 AS reason, 0 AS nature, 1 AS sort_order
    UNION ALL SELECT 'MODERATE_A', '居中统摄', '联盟统筹重大事务，成员保留具体执行权。',
           0, 0, 2, -2, 0, 2
    UNION ALL SELECT 'NEUTRAL', '分职共治', '按职能分工治理，统一与自治彼此平衡。',
           0, 0, 0, 0, 0, 3
    UNION ALL SELECT 'MODERATE_B', '分权自治', '成员自主处理本方事务，联盟仅作协调。',
           0, 0, -2, 2, 0, 4
    UNION ALL SELECT 'EXTREME_B', '各自为政', '成员各行其是，联盟不再具有实质约束。',
           0, 0, -4, 4, 0, 5
) s ON 1 = 1
WHERE a.code = 'ALLIANCE_PURPOSE_ORDER_VALUES'
  AND NOT EXISTS (SELECT 1 FROM t_value_option o WHERE o.axis_id = a.id);
