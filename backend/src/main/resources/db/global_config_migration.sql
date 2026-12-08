-- 全局配置模块：配置表、变更记录、阵营直录社会发展度字段
-- 幂等执行，可重复运行

USE `fantasy_world`;

CREATE TABLE IF NOT EXISTS t_global_config (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    category VARCHAR(40) NOT NULL COMMENT '分组：MODE/GROWTH/SOCIAL/ALLIANCE/DIPLOMACY/FAITH/CHARACTER',
    code VARCHAR(80) NOT NULL COMMENT '配置键',
    name VARCHAR(100) NOT NULL COMMENT '显示名称',
    description VARCHAR(500) DEFAULT NULL COMMENT '说明',
    value_type VARCHAR(20) NOT NULL COMMENT 'BOOLEAN/NUMBER/ARRAY/OBJECT/MAP',
    value_json TEXT NOT NULL COMMENT '当前值 JSON',
    default_json TEXT NOT NULL COMMENT '默认值 JSON',
    schema_key VARCHAR(40) NOT NULL COMMENT '校验规则键',
    min_value DECIMAL(12,2) DEFAULT NULL COMMENT '数值下限',
    max_value DECIMAL(12,2) DEFAULT NULL COMMENT '数值上限',
    unit VARCHAR(20) DEFAULT NULL COMMENT '单位',
    options_json TEXT DEFAULT NULL COMMENT '可选项 JSON',
    impact_modules VARCHAR(300) DEFAULT NULL COMMENT '影响模块，逗号分隔',
    risk_level VARCHAR(20) NOT NULL DEFAULT 'LOW' COMMENT 'LOW/MEDIUM/HIGH',
    mode VARCHAR(20) NOT NULL DEFAULT 'ALL' COMMENT 'ALL/IDEOLOGY_ON/IDEOLOGY_OFF',
    enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_global_config_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全局配置表';

CREATE TABLE IF NOT EXISTS t_global_config_history (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    config_code VARCHAR(80) NOT NULL COMMENT '配置键',
    old_value TEXT DEFAULT NULL COMMENT '旧值 JSON',
    new_value TEXT DEFAULT NULL COMMENT '新值 JSON',
    operator VARCHAR(80) DEFAULT NULL COMMENT '操作人',
    reason VARCHAR(300) DEFAULT NULL COMMENT '变更原因',
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_global_config_history_code (config_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全局配置变更记录';

SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faction' AND COLUMN_NAME = 'manual_social_development');
SET @sql = IF(@col_exists = 0, 'ALTER TABLE t_faction ADD COLUMN manual_social_development INT NULL COMMENT "直录社会发展度（关闭社会理念时使用）" AFTER council_system_id', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT INTO t_global_config (category, code, name, description, value_type, value_json, default_json, schema_key, min_value, max_value, unit, options_json, impact_modules, risk_level, mode, sort_order)
SELECT 'MODE', 'ideology.enabled', '启用社会理念', '开启时社会发展度由五项社会理念合计得出；关闭时阵营改为直接录入发展度，个人理念、理念影响与理念限制一并停用。', 'BOOLEAN', 'true', 'true', 'BOOLEAN', NULL, NULL, NULL, '[{"value":true,"label":"开启"},{"value":false,"label":"关闭"}]', '阵营,角色,文化,信仰,种族,联盟,外交,科技,价值观', 'HIGH', 'ALL', 10
WHERE NOT EXISTS (SELECT 1 FROM t_global_config WHERE code = 'ideology.enabled');

INSERT INTO t_global_config (category, code, name, description, value_type, value_json, default_json, schema_key, min_value, max_value, unit, options_json, impact_modules, risk_level, mode, sort_order)
SELECT 'GROWTH', 'era.thresholds', '时代阈值', '部落、城邦、帝国、工业、界域五个时代的社会发展度区间下限，必须严格递增。', 'ARRAY', '[0,21,41,61,81]', '[0,21,41,61,81]', 'INT_ASC5', 0, 10000, '点', NULL, '阵营,科技,建筑,价值观', 'HIGH', 'ALL', 20
WHERE NOT EXISTS (SELECT 1 FROM t_global_config WHERE code = 'era.thresholds');

INSERT INTO t_global_config (category, code, name, description, value_type, value_json, default_json, schema_key, min_value, max_value, unit, options_json, impact_modules, risk_level, mode, sort_order)
SELECT 'GROWTH', 'ambition.renown_thresholds', '野心声望阈值', '角色野心 1~5 级对应的累计声望经验，必须严格递增。', 'ARRAY', '[100,250,450,700,1000]', '[100,250,450,700,1000]', 'INT_ASC5', 0, 1000000, '声望', NULL, '角色', 'MEDIUM', 'ALL', 30
WHERE NOT EXISTS (SELECT 1 FROM t_global_config WHERE code = 'ambition.renown_thresholds');

INSERT INTO t_global_config (category, code, name, description, value_type, value_json, default_json, schema_key, min_value, max_value, unit, options_json, impact_modules, risk_level, mode, sort_order)
SELECT 'SOCIAL', 'social_development.weights', '社会发展权重', '五维模式下政体、科技、联盟、价值观四类来源的合计权重。', 'OBJECT', '{"organization":1,"tech":1,"alliance":1,"value":0}', '{"organization":1,"tech":1,"alliance":1,"value":0}', 'DEV_WEIGHTS', 0, 10, '倍', NULL, '阵营,政体,科技,联盟,价值观', 'HIGH', 'IDEOLOGY_ON', 40
WHERE NOT EXISTS (SELECT 1 FROM t_global_config WHERE code = 'social_development.weights');

INSERT INTO t_global_config (category, code, name, description, value_type, value_json, default_json, schema_key, min_value, max_value, unit, options_json, impact_modules, risk_level, mode, sort_order)
SELECT 'ALLIANCE', 'alliance.cohesion.levels', '团结度等级门槛', '联盟团结度 2~5 级的门槛，一级为最低。', 'ARRAY', '[40,60,75,90]', '[40,60,75,90]', 'INT_ASC4', 0, 100, '点', NULL, '联盟', 'MEDIUM', 'ALL', 50
WHERE NOT EXISTS (SELECT 1 FROM t_global_config WHERE code = 'alliance.cohesion.levels');

INSERT INTO t_global_config (category, code, name, description, value_type, value_json, default_json, schema_key, min_value, max_value, unit, options_json, impact_modules, risk_level, mode, sort_order)
SELECT 'ALLIANCE', 'alliance.cohesion.purpose_decay', '多目的衰减', '联盟每多一个目的，团结度增长按该百分比衰减，衰减后的比例不低于下限。', 'OBJECT', '{"step":10,"min":60}', '{"step":10,"min":60}', 'PURPOSE_DECAY', 0, 100, '%', NULL, '联盟', 'MEDIUM', 'ALL', 60
WHERE NOT EXISTS (SELECT 1 FROM t_global_config WHERE code = 'alliance.cohesion.purpose_decay');

INSERT INTO t_global_config (category, code, name, description, value_type, value_json, default_json, schema_key, min_value, max_value, unit, options_json, impact_modules, risk_level, mode, sort_order)
SELECT 'DIPLOMACY', 'diplomacy.evaluation.levels', '外交评价等级', '外交评价五级门槛，评价结果仍截断到 -100~100。', 'ARRAY', '[-60,-20,20,60]', '[-60,-20,20,60]', 'INT_ASC4_SIGNED', -100, 100, '点', NULL, '外交', 'MEDIUM', 'ALL', 70
WHERE NOT EXISTS (SELECT 1 FROM t_global_config WHERE code = 'diplomacy.evaluation.levels');

INSERT INTO t_global_config (category, code, name, description, value_type, value_json, default_json, schema_key, min_value, max_value, unit, options_json, impact_modules, risk_level, mode, sort_order)
SELECT 'FAITH', 'faith.sect.divergence_weights', '派系分歧权重', '从属信仰、认可经典、价值观、组织选项四项的分歧权重，以及异端线。', 'OBJECT', '{"faith":40,"classic":30,"value":30,"organization":10,"heresy":50}', '{"faith":40,"classic":30,"value":30,"organization":10,"heresy":50}', 'SECT_WEIGHTS', 0, 100, '点', NULL, '信仰,派系,外交', 'MEDIUM', 'ALL', 80
WHERE NOT EXISTS (SELECT 1 FROM t_global_config WHERE code = 'faith.sect.divergence_weights');

INSERT INTO t_global_config (category, code, name, description, value_type, value_json, default_json, schema_key, min_value, max_value, unit, options_json, impact_modules, risk_level, mode, sort_order)
SELECT 'CHARACTER', 'character.perk_slots_by_rank', '理念特技槽位', '位阶 1~5 对应的理念特技槽位数量。', 'ARRAY', '[0,1,2,3,4]', '[0,1,2,3,4]', 'INT_ASC5', 0, 20, '个', NULL, '角色', 'MEDIUM', 'ALL', 90
WHERE NOT EXISTS (SELECT 1 FROM t_global_config WHERE code = 'character.perk_slots_by_rank');
