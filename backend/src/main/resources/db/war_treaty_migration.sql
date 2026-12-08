-- ============================================
-- 战争与合约模块迁移脚本（幂等）
-- 执行方式: mysql -uroot -proot --default-character-set=utf8mb4 < war_treaty_migration.sql
--
-- 口径：
--   1. 参战方 / 合约主体可为阵营(FACTION)或联盟(ALLIANCE)，用 party_type + party_id 表示。
--   2. 所有时间点关联历法：calendar_id + calendar_year/month/day，
--      绝对年份 = 该历法 epoch_offset + calendar_year - 1（查询时回填 absolute_year 供时间轴排序）。
--   3. 联盟成员共享战争与合约：查询某阵营时，合并其直接参与 + 其所属联盟参与的战争/合约。
--   4. 联盟成员加入时间同样关联历法年月日。
-- ============================================

USE fantasy_world;

-- 1. 战争表
CREATE TABLE IF NOT EXISTS t_war (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code          VARCHAR(64)  NOT NULL                COMMENT '战争代号，全局唯一',
    name          VARCHAR(120) NOT NULL                COMMENT '战争名称',
    background    TEXT                                 COMMENT '战争背景（解释这场战争为何爆发）',
    result        TEXT                                 COMMENT '战争结果',
    impact        TEXT                                 COMMENT '战争影响',
    color         VARCHAR(20)  NOT NULL DEFAULT '#e5484d' COMMENT '时间轴标识色',
    sort_order    INT          NOT NULL DEFAULT 0       COMMENT '展示顺序',
    enabled       TINYINT(1)   NOT NULL DEFAULT 1       COMMENT '是否启用（停用的不进时间轴）',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_war_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='战争';

-- 2. 战争参战方
CREATE TABLE IF NOT EXISTS t_war_party (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    war_id        BIGINT      NOT NULL                COMMENT '战争ID',
    party_type    VARCHAR(20) NOT NULL                COMMENT '参与方类型：FACTION 阵营 / ALLIANCE 联盟',
    party_id      BIGINT      NOT NULL                COMMENT '参与方ID',
    side          VARCHAR(40) NOT NULL DEFAULT ''      COMMENT '阵营立场/称谓，如 发起方、参战方、被侵略方',
    join_calendar_id   BIGINT  NULL                   COMMENT '加入时间-历法ID',
    join_calendar_year INT    NULL                   COMMENT '加入时间-历法年份',
    join_calendar_month INT   NULL                   COMMENT '加入时间-月份',
    join_calendar_day  INT    NULL                   COMMENT '加入时间-日',
    exit_calendar_id   BIGINT  NULL                   COMMENT '退出时间-历法ID',
    exit_calendar_year INT    NULL                   COMMENT '退出时间-历法年份',
    exit_calendar_month INT   NULL                   COMMENT '退出时间-月份',
    exit_calendar_day  INT    NULL                   COMMENT '退出时间-日',
    sort_order    INT         NOT NULL DEFAULT 0       COMMENT '展示顺序',
    PRIMARY KEY (id),
    UNIQUE KEY uk_war_party (war_id, party_type, party_id),
    KEY idx_war_party_target (party_type, party_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='战争参战方';

-- 3. 战争重大事件年表
CREATE TABLE IF NOT EXISTS t_war_event (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    war_id        BIGINT      NOT NULL                COMMENT '战争ID',
    event_type    VARCHAR(30) NOT NULL DEFAULT 'OTHER' COMMENT '事件类型：CAUSE 起因/BATTLE 重大战役/JOIN 加入/EXIT 退出/END 结束/OTHER 其他',
    title         VARCHAR(120) NOT NULL               COMMENT '事件标题',
    description   TEXT                                 COMMENT '事件内容',
    calendar_id   BIGINT      NULL                   COMMENT '事件时间-历法ID',
    calendar_year INT         NULL                   COMMENT '事件时间-历法年份',
    calendar_month INT        NULL                   COMMENT '事件时间-月份',
    calendar_day  INT         NULL                   COMMENT '事件时间-日',
    faction_id    BIGINT      NULL                   COMMENT '关联阵营ID（JOIN/EXIT 事件）',
    sort_order    INT         NOT NULL DEFAULT 0       COMMENT '同年内的顺序',
    PRIMARY KEY (id),
    KEY idx_war_event_war (war_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='战争重大事件年表';

-- 4. 合约表
CREATE TABLE IF NOT EXISTS t_treaty (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code          VARCHAR(64)  NOT NULL                COMMENT '合约代号，全局唯一',
    name          VARCHAR(120) NOT NULL                COMMENT '合约名称',
    content       TEXT                                 COMMENT '合约内容',
    color         VARCHAR(20)  NOT NULL DEFAULT '#3b82f6' COMMENT '时间轴标识色',
    sign_calendar_id   BIGINT   NULL                   COMMENT '签订时间-历法ID',
    sign_calendar_year INT     NULL                   COMMENT '签订时间-历法年份',
    sign_calendar_month INT    NULL                   COMMENT '签订时间-月份',
    sign_calendar_day  INT     NULL                   COMMENT '签订时间-日',
    break_calendar_id   BIGINT  NULL                   COMMENT '撕毁时间-历法ID',
    break_calendar_year INT    NULL                   COMMENT '撕毁时间-历法年份',
    break_calendar_month INT   NULL                   COMMENT '撕毁时间-月份',
    break_calendar_day  INT    NULL                   COMMENT '撕毁时间-日',
    sort_order    INT          NOT NULL DEFAULT 0       COMMENT '展示顺序',
    enabled       TINYINT(1)   NOT NULL DEFAULT 1       COMMENT '是否启用（停用的不进时间轴）',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_treaty_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合约';

-- 5. 合约主体
CREATE TABLE IF NOT EXISTS t_treaty_party (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    treaty_id     BIGINT      NOT NULL                COMMENT '合约ID',
    party_type    VARCHAR(20) NOT NULL                COMMENT '主体类型：FACTION 阵营 / ALLIANCE 联盟',
    party_id      BIGINT      NOT NULL                COMMENT '主体ID',
    role          VARCHAR(40) NOT NULL DEFAULT ''      COMMENT '主体角色，如 缔约方、担保方',
    sort_order    INT         NOT NULL DEFAULT 0       COMMENT '展示顺序',
    PRIMARY KEY (id),
    UNIQUE KEY uk_treaty_party (treaty_id, party_type, party_id),
    KEY idx_treaty_party_target (party_type, party_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合约主体';

-- 6. 联盟成员加入时间（关联历法年月日）
SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_alliance_member' AND COLUMN_NAME = 'join_calendar_id'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_alliance_member ADD COLUMN join_calendar_id BIGINT NULL COMMENT ''加入时间-历法ID'' AFTER faction_id',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_alliance_member' AND COLUMN_NAME = 'join_calendar_year'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_alliance_member ADD COLUMN join_calendar_year INT NULL COMMENT ''加入时间-历法年份'' AFTER join_calendar_id',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_alliance_member' AND COLUMN_NAME = 'join_calendar_month'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_alliance_member ADD COLUMN join_calendar_month INT NULL COMMENT ''加入时间-月份'' AFTER join_calendar_year',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world' AND TABLE_NAME = 't_alliance_member' AND COLUMN_NAME = 'join_calendar_day'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE t_alliance_member ADD COLUMN join_calendar_day INT NULL COMMENT ''加入时间-日'' AFTER join_calendar_month',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 7. 示例数据：两场战争 + 两份合约（仅在表为空时插入，保持幂等）
INSERT INTO t_war (code, name, background, result, impact, color, sort_order)
SELECT * FROM (
    SELECT 'WAR_SHATTER' AS code, '大分裂战争' AS name,
           '精灵文明内部因对星辰魔法的使用分歧而爆发的内战，波及多个邻近种族，最终以精灵王庭的分裂告终。' AS background,
           '精灵王庭分裂为东西两支，双方签订《星辉停战协定》。' AS result,
           '精灵文明由此进入长达千年的疏离期，矮人趁势崛起，大陆政治格局重写。' AS impact,
           '#22c55e' AS color, 10 AS sort_order
    UNION ALL SELECT 'WAR_EMBER', '余烬征服战争',
           '龙裔帝国以巨龙星降临为由，向南境城邦联盟发动的扩张战争。',
           '龙裔帝国战败，被迫签署《灰烬和约》割让三座边城。',
           '龙裔扩张势头被遏制，城邦联盟由此形成共同防务意识。',
           '#ef4444', 20
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_war);

-- 战争事件（仅在第 1 场战争尚无事件时填充）
-- JOIN/EXIT 事件通过 faction_name 关联阵营（森罗同盟），标题按「XX加入战争 / XX退出战争」口径
INSERT INTO t_war_event (war_id, event_type, title, description, calendar_id, calendar_year, faction_id, sort_order)
SELECT w.id, e.event_type, e.title, e.description, c.id, e.calendar_year, f.id, e.sort_order
FROM t_war w
JOIN (
    SELECT 'WAR_SHATTER' AS war_code, 'CAUSE' AS event_type, '星术禁令之争' AS title,
           '王庭首席星术师主张 unrestricted 研习，遭到保守派反对，矛盾激化。' AS description,
           'ELVEN' AS calendar_code, -1250 AS calendar_year, NULL AS faction_name, 10 AS sort_order
    UNION ALL SELECT 'WAR_SHATTER', 'BATTLE', '镜湖之战',
           '东西两派在镜湖平原决战，星术大规模使用导致湖畔化为废墟。',
           'ELVEN', -1240, NULL, 20
    UNION ALL SELECT 'WAR_SHATTER', 'JOIN', '森罗同盟加入战争',
           '森罗同盟以援助同盟为由加入西派阵营，战争规模扩大。',
           'DWARVEN', -1235, '森罗同盟', 30
    UNION ALL SELECT 'WAR_SHATTER', 'EXIT', '森罗同盟退出战争',
           '森罗同盟在取得三座矿城后退出战争。',
           'DWARVEN', -1228, '森罗同盟', 40
    UNION ALL SELECT 'WAR_SHATTER', 'END', '王庭分裂',
           '双方签订停战协定，精灵王庭正式分裂为东西两支。',
           'ELVEN', -1220, NULL, 50
    UNION ALL SELECT 'WAR_EMBER', 'CAUSE', '巨龙星降临',
           '龙裔祭司宣称巨龙星显现，视为征服南境的神谕。',
           'DRACONIC', 360, NULL, 10
    UNION ALL SELECT 'WAR_EMBER', 'BATTLE', '赤岭关战役',
           '城邦联军在赤岭关击退龙裔主力，战争转折。',
           'GREGORIAN', 372, NULL, 20
    UNION ALL SELECT 'WAR_EMBER', 'END', '灰烬和约签订',
           '龙裔帝国战败求和，签订割地合约。',
           'GREGORIAN', 375, NULL, 30
) AS e ON e.war_code = w.code
JOIN t_calendar c ON c.code = e.calendar_code
LEFT JOIN t_faction f ON f.name = e.faction_name
WHERE NOT EXISTS (SELECT 1 FROM t_war_event WHERE war_id = w.id);

-- 参战方（引用现有阵营 / 联盟；用 name/code 定位避免硬编码 ID）
INSERT INTO t_war_party (war_id, party_type, party_id, side, sort_order)
SELECT w.id, p.party_type, p.target_id, p.side, p.sort_order
FROM t_war w
JOIN (
    SELECT 'WAR_SHATTER' AS war_code, 'FACTION' AS party_type,
           (SELECT id FROM t_faction WHERE name = '苍穹议会' LIMIT 1) AS target_id,
           '西派王庭' AS side, 10 AS sort_order
    UNION ALL SELECT 'WAR_SHATTER', 'FACTION',
           (SELECT id FROM t_faction WHERE name = '森罗同盟' LIMIT 1), '东派盟军', 20
    UNION ALL SELECT 'WAR_EMBER', 'ALLIANCE',
           (SELECT id FROM t_alliance WHERE code = 'ASTRAL_EMBER_PACT' LIMIT 1), '城邦联军', 10
    UNION ALL SELECT 'WAR_EMBER', 'FACTION',
           (SELECT id FROM t_faction WHERE name = '赤焰教团' LIMIT 1), '龙裔帝国', 20
) AS p ON p.war_code = w.code
WHERE p.target_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM t_war_party wp WHERE wp.war_id = w.id AND wp.party_type = p.party_type AND wp.party_id = p.target_id);

-- 示例合约
INSERT INTO t_treaty (code, name, content, color, sign_calendar_id, sign_calendar_year, sort_order)
SELECT c.code, c.name, c.content, c.color, cal.id, c.sign_year, c.sort_order
FROM t_calendar cal
JOIN (
    SELECT 'TREATY_STAR' AS code, '星辉停战协定' AS name,
           '东西精灵王庭承认彼此独立，划定镜湖为缓冲地带，禁止在边境使用大规模星术。' AS content,
           '#a855f7' AS color, 'ELVEN' AS calendar_code, -1220 AS sign_year, 10 AS sort_order
) AS c ON c.calendar_code = cal.code
WHERE NOT EXISTS (SELECT 1 FROM t_treaty);

INSERT INTO t_treaty (code, name, content, color, sign_calendar_id, sign_calendar_year, break_calendar_id, break_calendar_year, sort_order)
SELECT c.code, c.name, c.content, c.color, cal.id, c.sign_year, cal.id, c.break_year, c.sort_order
FROM t_calendar cal
JOIN (
    SELECT 'TREATY_ASH' AS code, '灰烬和约' AS name,
           '龙裔帝国割让三座边城予城邦联盟，承诺二十年不再南侵；城邦联盟保证边境通商。' AS content,
           '#ef4444' AS color, 'GREGORIAN' AS calendar_code, 375 AS sign_year, 390 AS break_year, 20 AS sort_order
) AS c ON c.calendar_code = cal.code
WHERE NOT EXISTS (SELECT 1 FROM t_treaty WHERE code = c.code);

-- 合约主体
INSERT INTO t_treaty_party (treaty_id, party_type, party_id, role, sort_order)
SELECT t.id, p.party_type, p.target_id, p.role, p.sort_order
FROM t_treaty t
JOIN (
    SELECT 'TREATY_STAR' AS treaty_code, 'FACTION' AS party_type,
           (SELECT id FROM t_faction WHERE name = '苍穹议会' LIMIT 1) AS target_id, '缔约方' AS role, 10 AS sort_order
    UNION ALL SELECT 'TREATY_STAR', 'FACTION',
           (SELECT id FROM t_faction WHERE name = '森罗同盟' LIMIT 1), '缔约方', 20
    UNION ALL SELECT 'TREATY_ASH', 'ALLIANCE',
           (SELECT id FROM t_alliance WHERE code = 'ASTRAL_EMBER_PACT' LIMIT 1), '缔约方', 10
    UNION ALL SELECT 'TREATY_ASH', 'FACTION',
           (SELECT id FROM t_faction WHERE name = '赤焰教团' LIMIT 1), '缔约方', 20
) AS p ON p.treaty_code = t.code
WHERE p.target_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM t_treaty_party tp WHERE tp.treaty_id = t.id AND tp.party_type = p.party_type AND tp.party_id = p.target_id);
