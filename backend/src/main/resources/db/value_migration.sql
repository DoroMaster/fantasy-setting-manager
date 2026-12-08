-- ============================================
-- 价值观模块迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < value_migration.sql
--
-- 规则：
--   1. 一条价值观轴固定 5 个尺度：极端A / 一般A / 中立 / 一般B / 极端B。
--   2. 每个尺度的五项社会理念增减之和恒为 0（价值观只重新分配理念，不改变社会发展度）。
--   3. 通用轴对所有阵营开放；文化特有轴归所属文化所有，阵营以该文化为主流文化时开放。
--   4. 尺度的名称统一为四字成语，弱档与强档语义递进，中立档表示持中；解释说明包含成语释义、档位强弱与两端倾向。
-- ============================================

USE fantasy_world;

-- 1. 价值观轴表
CREATE TABLE IF NOT EXISTS t_value_axis (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '价值观轴ID',
    code         VARCHAR(64)  NOT NULL                COMMENT '轴代号（全局唯一）',
    name         VARCHAR(100) NOT NULL                COMMENT '轴名称，如 进攻与防御',
    description  TEXT                                 COMMENT '轴说明',
    category     VARCHAR(20)  NOT NULL DEFAULT 'COMMON' COMMENT '类别：COMMON通用 / CULTURE文化特有',
    culture_id   BIGINT                  DEFAULT NULL COMMENT '所属文化ID（仅文化特有轴使用）',
    left_name    VARCHAR(50)  NOT NULL                COMMENT '左端倾向名称，如 进攻',
    right_name   VARCHAR(50)  NOT NULL                COMMENT '右端倾向名称，如 防御',
    sort_order   INT          NOT NULL DEFAULT 0       COMMENT '展示顺序',
    enabled      TINYINT(1)   NOT NULL DEFAULT 1       COMMENT '是否启用',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_value_axis_code (code),
    KEY idx_value_axis_scope (category, culture_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='价值观轴表';

-- 2. 价值观尺度表（每轴固定 5 条）
CREATE TABLE IF NOT EXISTS t_value_option (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '尺度ID',
    axis_id      BIGINT       NOT NULL                COMMENT '所属价值观轴ID',
    code         VARCHAR(32)  NOT NULL                COMMENT '尺度代号：EXTREME_A/MODERATE_A/NEUTRAL/MODERATE_B/EXTREME_B',
    name         VARCHAR(100) NOT NULL                COMMENT '尺度名称（四字成语），如 穷兵黩武',
    description  TEXT                                 COMMENT '尺度说明：成语释义 + 档位强弱 + 两端倾向',
    destruction  INT          NOT NULL DEFAULT 0       COMMENT '增减·毁灭',
    fusion       INT          NOT NULL DEFAULT 0       COMMENT '增减·融合',
    `order`      INT          NOT NULL DEFAULT 0       COMMENT '增减·秩序',
    reason       INT          NOT NULL DEFAULT 0       COMMENT '增减·理性',
    nature       INT          NOT NULL DEFAULT 0       COMMENT '增减·自然',
    sort_order   INT          NOT NULL DEFAULT 1       COMMENT '尺度顺序 1-5',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_value_option_axis_code (axis_id, code),
    KEY idx_value_option_axis (axis_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='价值观尺度表(每轴5档)';

-- 3. 阵营-价值观选择关联表（一条轴至多选一个尺度）
CREATE TABLE IF NOT EXISTS t_faction_value (
    faction_id BIGINT NOT NULL COMMENT '阵营ID',
    axis_id    BIGINT NOT NULL COMMENT '价值观轴ID',
    option_id  BIGINT NOT NULL COMMENT '选中的尺度ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '选择时间',
    PRIMARY KEY (faction_id, axis_id),
    KEY idx_faction_value_option (option_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阵营价值观选择关联表';

-- 4. 10 套通用价值观轴
INSERT INTO t_value_axis (id, code, name, description, category, faction_id, left_name, right_name, sort_order)
SELECT * FROM (
    SELECT 1 AS id, 'OFFENSE_DEFENSE' AS code, '进攻与防御' AS name, '主动出手、以力量压制对手，还是稳住阵脚、靠秩序和理性守住自己。' AS description, 'COMMON' AS category, NULL AS faction_id, '进攻' AS left_name, '防御' AS right_name, 1 AS sort_order
    UNION ALL SELECT 2, 'SPIRITUAL_SECULAR', '属灵与世俗', '更看重精神信仰与万物相融，还是更看重现实生活、理性与自然。', 'COMMON', NULL, '属灵', '世俗', 2
    UNION ALL SELECT 3, 'RESTRAINT_FREEDOM', '约束与自由', '用规矩和秩序把大家管起来，还是放开手脚让人与自然自由生长。', 'COMMON', NULL, '约束', '自由', 3
    UNION ALL SELECT 4, 'TEACHING_INSPIRATION', '教学与灵感', '靠系统教学把理性一代代传下去，还是靠灵感和巧思迸发新东西。', 'COMMON', NULL, '教学', '灵感', 4
    UNION ALL SELECT 5, 'QUALITY_QUANTITY', '质量与数量', '宁可少一点也要做得精、顺其自然，还是越多越好、靠规模取胜。', 'COMMON', NULL, '质量', '数量', 5
    UNION ALL SELECT 6, 'INDIVIDUAL_COLLECTIVE', '个人与集体', '先让每个人伸张自己的想法，还是先让大家融为一个整体。', 'COMMON', NULL, '个人', '集体', 6
    UNION ALL SELECT 7, 'MORAL_LAW', '道德与律法', '靠内心的情理和道德来约束人，还是靠明确的律条和秩序来管理人。', 'COMMON', NULL, '道德', '律法', 7
    UNION ALL SELECT 8, 'MONISTIC_PLURALISTIC', '一元与多元', '相信万事归到一个根本道理，还是容纳不同声音、让多种想法并存。', 'COMMON', NULL, '一元', '多元', 8
    UNION ALL SELECT 9, 'INNOVATION_TRADITION', '创新与传统', '打破旧规矩、大胆试新办法，还是尊重老经验、稳稳沿袭旧路子。', 'COMMON', NULL, '创新', '传统', 9
    UNION ALL SELECT 10, 'AMITY_BELLIGERENCE', '亲善与好战', '待人友善、与自然和谐相处，还是崇尚武力、随时准备动刀兵。', 'COMMON', NULL, '亲善', '好战', 10
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_value_axis);

-- 4.1 把 10 套内置轴的说明统一为通俗表述；只按内置代号更新，不影响自建轴
UPDATE t_value_axis
SET description = CASE code
    WHEN 'OFFENSE_DEFENSE' THEN '主动出手、以力量压制对手，还是稳住阵脚、靠秩序和理性守住自己。'
    WHEN 'SPIRITUAL_SECULAR' THEN '更看重精神信仰与万物相融，还是更看重现实生活、理性与自然。'
    WHEN 'RESTRAINT_FREEDOM' THEN '用规矩和秩序把大家管起来，还是放开手脚让人与自然自由生长。'
    WHEN 'TEACHING_INSPIRATION' THEN '靠系统教学把理性一代代传下去，还是靠灵感和巧思迸发新东西。'
    WHEN 'QUALITY_QUANTITY' THEN '宁可少一点也要做得精、顺其自然，还是越多越好、靠规模取胜。'
    WHEN 'INDIVIDUAL_COLLECTIVE' THEN '先让每个人伸张自己的想法，还是先让大家融为一个整体。'
    WHEN 'MORAL_LAW' THEN '靠内心的情理和道德来约束人，还是靠明确的律条和秩序来管理人。'
    WHEN 'MONISTIC_PLURALISTIC' THEN '相信万事归到一个根本道理，还是容纳不同声音、让多种想法并存。'
    WHEN 'INNOVATION_TRADITION' THEN '打破旧规矩、大胆试新办法，还是尊重老经验、稳稳沿袭旧路子。'
    WHEN 'AMITY_BELLIGERENCE' THEN '待人友善、与自然和谐相处，还是崇尚武力、随时准备动刀兵。'
END
WHERE code IN ('OFFENSE_DEFENSE', 'SPIRITUAL_SECULAR', 'RESTRAINT_FREEDOM', 'TEACHING_INSPIRATION',
    'QUALITY_QUANTITY', 'INDIVIDUAL_COLLECTIVE', 'MORAL_LAW', 'MONISTIC_PLURALISTIC',
    'INNOVATION_TRADITION', 'AMITY_BELLIGERENCE');

-- 5. 每轴 5 个尺度，共 50 条。极端值为 V，一般为 V/2，中立为 0，另一侧取相反数。
--    所有尺度五项之和均为 0；同一轴的五个尺度纵向合计亦为 0。
--    名称使用四字成语，完整解释由下方第 6 节按成语释义统一生成。
INSERT INTO t_value_option (id, axis_id, code, name, description, destruction, fusion, `order`, reason, nature, sort_order)
SELECT * FROM (
    -- 1 进攻与防御 V=[4,0,-2,-2,0]
    SELECT 1 AS id, 1 AS axis_id, 'EXTREME_A' AS code, '穷兵黩武' AS name, '穷尽兵力、滥用武力' AS description, 4 AS destruction, 0 AS fusion, -2 AS `order`, -2 AS reason, 0 AS nature, 1 AS sort_order
    UNION ALL SELECT 2, 1, 'MODERATE_A', '先发制人', '抢先出手掌握主动', 2, 0, -1, -1, 0, 2
    UNION ALL SELECT 3, 1, 'NEUTRAL', '按兵不动', '克制待机、不偏不倚', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 4, 1, 'MODERATE_B', '以逸待劳', '养精蓄锐、后发制人', -2, 0, 1, 1, 0, 4
    UNION ALL SELECT 5, 1, 'EXTREME_B', '固若金汤', '城防坚固、难以攻破', -4, 0, 2, 2, 0, 5

    -- 2 属灵与世俗 V=[0,4,0,-2,-2]
    UNION ALL SELECT 6, 2, 'EXTREME_A', '超凡入圣', '超越凡俗、追求神圣', 0, 4, 0, -2, -2, 1
    UNION ALL SELECT 7, 2, 'MODERATE_A', '清心寡欲', '心境清净、减少俗欲', 0, 2, 0, -1, -1, 2
    UNION ALL SELECT 8, 2, 'NEUTRAL', '不即不离', '与两端保持等距', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 9, 2, 'MODERATE_B', '入乡随俗', '融入现实社会的习俗', 0, -2, 0, 1, 1, 4
    UNION ALL SELECT 10, 2, 'EXTREME_B', '追名逐利', '一心追逐世俗名利', 0, -4, 0, 2, 2, 5

    -- 3 约束与自由 V=[-2,0,4,0,-2]
    UNION ALL SELECT 11, 3, 'EXTREME_A', '严刑峻法', '以严苛法令约束众人', -2, 0, 4, 0, -2, 1
    UNION ALL SELECT 12, 3, 'MODERATE_A', '循规蹈矩', '遵循既有规矩行事', -1, 0, 2, 0, -1, 2
    UNION ALL SELECT 13, 3, 'NEUTRAL', '不偏不倚', '持守中间、毫无偏私', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 14, 3, 'MODERATE_B', '无拘无束', '不受束缚、自在行动', 1, 0, -2, 0, 1, 4
    UNION ALL SELECT 15, 3, 'EXTREME_B', '放浪形骸', '放任自我、突破所有拘束', 2, 0, -4, 0, 2, 5

    -- 4 教学与灵感 V=[-2,-2,0,4,0]
    UNION ALL SELECT 16, 4, 'EXTREME_A', '薪火相传', '代代传授知识与信念', -2, -2, 0, 4, 0, 1
    UNION ALL SELECT 17, 4, 'MODERATE_A', '循循善诱', '循序渐进地引导学习', -1, -1, 0, 2, 0, 2
    UNION ALL SELECT 18, 4, 'NEUTRAL', '兼容并包', '教学与灵感并重', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 19, 4, 'MODERATE_B', '妙手偶得', '灵感偶然化为巧思', 1, 1, 0, -2, 0, 4
    UNION ALL SELECT 20, 4, 'EXTREME_B', '天马行空', '想象奔放、灵感无边', 2, 2, 0, -4, 0, 5

    -- 5 质量与数量 V=[0,-2,-2,0,4]
    UNION ALL SELECT 21, 5, 'EXTREME_A', '精益求精', '已经很好仍求更好', 0, -2, -2, 0, 4, 1
    UNION ALL SELECT 22, 5, 'MODERATE_A', '百里挑一', '从众多中精选少数', 0, -1, -1, 0, 2, 2
    UNION ALL SELECT 23, 5, 'NEUTRAL', '恰如其分', '质量与数量各得其所', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 24, 5, 'MODERATE_B', '多多益善', '数量越多越好', 0, 1, 1, 0, -2, 4
    UNION ALL SELECT 25, 5, 'EXTREME_B', '滥竽充数', '以次充好、只求凑数', 0, 2, 2, 0, -4, 5

    -- 6 个人与集体 V=[4,-4,0,0,0]
    UNION ALL SELECT 26, 6, 'EXTREME_A', '唯我独尊', '以个人意志为最高', 4, -4, 0, 0, 0, 1
    UNION ALL SELECT 27, 6, 'MODERATE_A', '特立独行', '坚持个人独特操守', 2, -2, 0, 0, 0, 2
    UNION ALL SELECT 28, 6, 'NEUTRAL', '一视同仁', '个人与集体同等看待', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 29, 6, 'MODERATE_B', '同舟共济', '众人同心共渡难关', -2, 2, 0, 0, 0, 4
    UNION ALL SELECT 30, 6, 'EXTREME_B', '舍己为公', '牺牲小我成全集体', -4, 4, 0, 0, 0, 5

    -- 7 道德与律法 V=[0,4,-4,0,0]
    UNION ALL SELECT 31, 7, 'EXTREME_A', '仁至义尽', '仁爱与道义发挥到极致', 0, 4, -4, 0, 0, 1
    UNION ALL SELECT 32, 7, 'MODERATE_A', '以德服人', '依靠德行使人信服', 0, 2, -2, 0, 0, 2
    UNION ALL SELECT 33, 7, 'NEUTRAL', '恩威并施', '教化与惩戒并用', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 34, 7, 'MODERATE_B', '令行禁止', '法纪严明、令出必行', 0, -2, 2, 0, 0, 4
    UNION ALL SELECT 35, 7, 'EXTREME_B', '铁面无私', '执法刚正、不徇私情', 0, -4, 4, 0, 0, 5

    -- 8 一元与多元 V=[0,0,4,-4,0]
    UNION ALL SELECT 36, 8, 'EXTREME_A', '万法归一', '万物归向同一根本', 0, 0, 4, -4, 0, 1
    UNION ALL SELECT 37, 8, 'MODERATE_A', '一以贯之', '以单一原则贯穿始终', 0, 0, 2, -2, 0, 2
    UNION ALL SELECT 38, 8, 'NEUTRAL', '求同存异', '统一与多样彼此调和', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 39, 8, 'MODERATE_B', '百花齐放', '多种思潮竞相发展', 0, 0, -2, 2, 0, 4
    UNION ALL SELECT 40, 8, 'EXTREME_B', '百家争鸣', '各种主张充分争鸣', 0, 0, -4, 4, 0, 5

    -- 9 创新与传统 V=[0,0,0,4,-4]
    UNION ALL SELECT 41, 9, 'EXTREME_A', '革故鼎新', '破除旧制、建立新规', 0, 0, 0, 4, -4, 1
    UNION ALL SELECT 42, 9, 'MODERATE_A', '推陈出新', '在旧有基础上生长新意', 0, 0, 0, 2, -2, 2
    UNION ALL SELECT 43, 9, 'NEUTRAL', '继往开来', '承接传统又开辟未来', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 44, 9, 'MODERATE_B', '述而不作', '只传承旧说、不另创作', 0, 0, 0, -2, 2, 4
    UNION ALL SELECT 45, 9, 'EXTREME_B', '墨守成规', '拘泥旧规、拒绝变化', 0, 0, 0, -4, 4, 5

    -- 10 亲善与好战 V=[-4,0,0,0,4]
    UNION ALL SELECT 46, 10, 'EXTREME_A', '以德报怨', '以善意回报敌意', -4, 0, 0, 0, 4, 1
    UNION ALL SELECT 47, 10, 'MODERATE_A', '与人为善', '待人友善、乐于相助', -2, 0, 0, 0, 2, 2
    UNION ALL SELECT 48, 10, 'NEUTRAL', '不卑不亢', '既不谄媚也不傲慢', 0, 0, 0, 0, 0, 3
    UNION ALL SELECT 49, 10, 'MODERATE_B', '好勇斗狠', '逞强争斗、易于冲突', 2, 0, 0, 0, -2, 4
    UNION ALL SELECT 50, 10, 'EXTREME_B', '大动干戈', '大规模诉诸武力', 4, 0, 0, 0, -4, 5
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_value_option);

-- 6. 把 10 套通用轴的尺度统一更新为成语名称与完整解释；只匹配内置轴代号，不影响自建文化特有轴。
UPDATE t_value_option o
JOIN t_value_axis a ON o.axis_id = a.id
JOIN (
    SELECT 'OFFENSE_DEFENSE' AS axis_code, 'EXTREME_A' AS option_code, '穷兵黩武' AS idiom, '穷尽兵力、滥用武力' AS gloss
    UNION ALL SELECT 'OFFENSE_DEFENSE', 'MODERATE_A', '先发制人', '抢先出手掌握主动'
    UNION ALL SELECT 'OFFENSE_DEFENSE', 'NEUTRAL', '按兵不动', '克制待机、不偏不倚'
    UNION ALL SELECT 'OFFENSE_DEFENSE', 'MODERATE_B', '以逸待劳', '养精蓄锐、后发制人'
    UNION ALL SELECT 'OFFENSE_DEFENSE', 'EXTREME_B', '固若金汤', '城防坚固、难以攻破'

    UNION ALL SELECT 'SPIRITUAL_SECULAR', 'EXTREME_A', '超凡入圣', '超越凡俗、追求神圣'
    UNION ALL SELECT 'SPIRITUAL_SECULAR', 'MODERATE_A', '清心寡欲', '心境清净、减少俗欲'
    UNION ALL SELECT 'SPIRITUAL_SECULAR', 'NEUTRAL', '不即不离', '与两端保持等距'
    UNION ALL SELECT 'SPIRITUAL_SECULAR', 'MODERATE_B', '入乡随俗', '融入现实社会的习俗'
    UNION ALL SELECT 'SPIRITUAL_SECULAR', 'EXTREME_B', '追名逐利', '一心追逐世俗名利'

    UNION ALL SELECT 'RESTRAINT_FREEDOM', 'EXTREME_A', '严刑峻法', '以严苛法令约束众人'
    UNION ALL SELECT 'RESTRAINT_FREEDOM', 'MODERATE_A', '循规蹈矩', '遵循既有规矩行事'
    UNION ALL SELECT 'RESTRAINT_FREEDOM', 'NEUTRAL', '不偏不倚', '持守中间、毫无偏私'
    UNION ALL SELECT 'RESTRAINT_FREEDOM', 'MODERATE_B', '无拘无束', '不受束缚、自在行动'
    UNION ALL SELECT 'RESTRAINT_FREEDOM', 'EXTREME_B', '放浪形骸', '放任自我、突破所有拘束'

    UNION ALL SELECT 'TEACHING_INSPIRATION', 'EXTREME_A', '薪火相传', '代代传授知识与信念'
    UNION ALL SELECT 'TEACHING_INSPIRATION', 'MODERATE_A', '循循善诱', '循序渐进地引导学习'
    UNION ALL SELECT 'TEACHING_INSPIRATION', 'NEUTRAL', '兼容并包', '教学与灵感并重'
    UNION ALL SELECT 'TEACHING_INSPIRATION', 'MODERATE_B', '妙手偶得', '灵感偶然化为巧思'
    UNION ALL SELECT 'TEACHING_INSPIRATION', 'EXTREME_B', '天马行空', '想象奔放、灵感无边'

    UNION ALL SELECT 'QUALITY_QUANTITY', 'EXTREME_A', '精益求精', '已经很好仍求更好'
    UNION ALL SELECT 'QUALITY_QUANTITY', 'MODERATE_A', '百里挑一', '从众多中精选少数'
    UNION ALL SELECT 'QUALITY_QUANTITY', 'NEUTRAL', '恰如其分', '质量与数量各得其所'
    UNION ALL SELECT 'QUALITY_QUANTITY', 'MODERATE_B', '多多益善', '数量越多越好'
    UNION ALL SELECT 'QUALITY_QUANTITY', 'EXTREME_B', '滥竽充数', '以次充好、只求凑数'

    UNION ALL SELECT 'INDIVIDUAL_COLLECTIVE', 'EXTREME_A', '唯我独尊', '以个人意志为最高'
    UNION ALL SELECT 'INDIVIDUAL_COLLECTIVE', 'MODERATE_A', '特立独行', '坚持个人独特操守'
    UNION ALL SELECT 'INDIVIDUAL_COLLECTIVE', 'NEUTRAL', '一视同仁', '个人与集体同等看待'
    UNION ALL SELECT 'INDIVIDUAL_COLLECTIVE', 'MODERATE_B', '同舟共济', '众人同心共渡难关'
    UNION ALL SELECT 'INDIVIDUAL_COLLECTIVE', 'EXTREME_B', '舍己为公', '牺牲小我成全集体'

    UNION ALL SELECT 'MORAL_LAW', 'EXTREME_A', '仁至义尽', '仁爱与道义发挥到极致'
    UNION ALL SELECT 'MORAL_LAW', 'MODERATE_A', '以德服人', '依靠德行使人信服'
    UNION ALL SELECT 'MORAL_LAW', 'NEUTRAL', '恩威并施', '教化与惩戒并用'
    UNION ALL SELECT 'MORAL_LAW', 'MODERATE_B', '令行禁止', '法纪严明、令出必行'
    UNION ALL SELECT 'MORAL_LAW', 'EXTREME_B', '铁面无私', '执法刚正、不徇私情'

    UNION ALL SELECT 'MONISTIC_PLURALISTIC', 'EXTREME_A', '万法归一', '万物归向同一根本'
    UNION ALL SELECT 'MONISTIC_PLURALISTIC', 'MODERATE_A', '一以贯之', '以单一原则贯穿始终'
    UNION ALL SELECT 'MONISTIC_PLURALISTIC', 'NEUTRAL', '求同存异', '统一与多样彼此调和'
    UNION ALL SELECT 'MONISTIC_PLURALISTIC', 'MODERATE_B', '百花齐放', '多种思潮竞相发展'
    UNION ALL SELECT 'MONISTIC_PLURALISTIC', 'EXTREME_B', '百家争鸣', '各种主张充分争鸣'

    UNION ALL SELECT 'INNOVATION_TRADITION', 'EXTREME_A', '革故鼎新', '破除旧制、建立新规'
    UNION ALL SELECT 'INNOVATION_TRADITION', 'MODERATE_A', '推陈出新', '在旧有基础上生长新意'
    UNION ALL SELECT 'INNOVATION_TRADITION', 'NEUTRAL', '继往开来', '承接传统又开辟未来'
    UNION ALL SELECT 'INNOVATION_TRADITION', 'MODERATE_B', '述而不作', '只传承旧说、不另创作'
    UNION ALL SELECT 'INNOVATION_TRADITION', 'EXTREME_B', '墨守成规', '拘泥旧规、拒绝变化'

    UNION ALL SELECT 'AMITY_BELLIGERENCE', 'EXTREME_A', '以德报怨', '以善意回报敌意'
    UNION ALL SELECT 'AMITY_BELLIGERENCE', 'MODERATE_A', '与人为善', '待人友善、乐于相助'
    UNION ALL SELECT 'AMITY_BELLIGERENCE', 'NEUTRAL', '不卑不亢', '既不谄媚也不傲慢'
    UNION ALL SELECT 'AMITY_BELLIGERENCE', 'MODERATE_B', '好勇斗狠', '逞强争斗、易于冲突'
    UNION ALL SELECT 'AMITY_BELLIGERENCE', 'EXTREME_B', '大动干戈', '大规模诉诸武力'
) AS idiom_seed
ON idiom_seed.axis_code = a.code AND idiom_seed.option_code = o.code
SET o.name = idiom_seed.idiom,
    o.description = CASE o.code
        WHEN 'EXTREME_A' THEN CONCAT('「', idiom_seed.idiom, '」', idiom_seed.gloss, '；在「', a.name, '」上极端偏向', a.left_name, '一端。')
        WHEN 'MODERATE_A' THEN CONCAT('「', idiom_seed.idiom, '」', idiom_seed.gloss, '；在「', a.name, '」上温和偏向', a.left_name, '一端。')
        WHEN 'NEUTRAL' THEN CONCAT('「', idiom_seed.idiom, '」', idiom_seed.gloss, '；在「', a.name, '」上不偏向', a.left_name, '或', a.right_name, '任一端。')
        WHEN 'MODERATE_B' THEN CONCAT('「', idiom_seed.idiom, '」', idiom_seed.gloss, '；在「', a.name, '」上温和偏向', a.right_name, '一端。')
        WHEN 'EXTREME_B' THEN CONCAT('「', idiom_seed.idiom, '」', idiom_seed.gloss, '；在「', a.name, '」上极端偏向', a.right_name, '一端。')
    END;

ALTER TABLE t_value_axis AUTO_INCREMENT = 11;
ALTER TABLE t_value_option AUTO_INCREMENT = 51;
