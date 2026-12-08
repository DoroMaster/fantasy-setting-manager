-- ============================================
-- 通用事件模块迁移脚本（幂等）
-- 执行方式: mysql -uroot -proot --default-character-set=utf8mb4 < world_event_migration.sql
--
-- 口径：
--   1. 事件与战争 / 合约并列展示，参与者可为阵营(FACTION)、联盟(ALLIANCE)或角色(CHARACTER)。
--   2. 时间点关联历法：calendar_id + calendar_year/month/day，
--      绝对年份 = 该历法 epoch_offset + calendar_year - 1（查询时回填 absolute_year 供时间轴排序）。
--   3. 事件不参与社会发展计算；停用的事件不进入时间轴。
-- ============================================

USE fantasy_world;

-- 1. 事件表
CREATE TABLE IF NOT EXISTS t_world_event (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code          VARCHAR(64)  NOT NULL                COMMENT '事件代号，全局唯一',
    name          VARCHAR(120) NOT NULL                COMMENT '事件名称',
    description   TEXT                                 COMMENT '事件说明（解释事件本身的由来与经过）',
    color         VARCHAR(20)  NOT NULL DEFAULT '#a78bfa' COMMENT '时间轴标识色',
    calendar_id   BIGINT       NULL                    COMMENT '发生时间-历法ID',
    calendar_year INT          NULL                    COMMENT '发生时间-历法年份',
    calendar_month INT         NULL                    COMMENT '发生时间-月份',
    calendar_day  INT          NULL                    COMMENT '发生时间-日',
    sort_order    INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    enabled       TINYINT(1)   NOT NULL DEFAULT 1      COMMENT '是否启用（停用的不进时间轴）',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_world_event_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用事件';

-- 2. 事件参与者
CREATE TABLE IF NOT EXISTS t_world_event_party (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    event_id    BIGINT      NOT NULL                COMMENT '事件ID',
    party_type  VARCHAR(20) NOT NULL                COMMENT '参与方类型：FACTION 阵营 / ALLIANCE 联盟 / CHARACTER 角色',
    party_id    BIGINT      NOT NULL                COMMENT '参与方ID',
    role        VARCHAR(40) NOT NULL DEFAULT ''      COMMENT '参与角色/立场，如 发起者、见证者',
    sort_order  INT         NOT NULL DEFAULT 0       COMMENT '展示顺序',
    PRIMARY KEY (id),
    UNIQUE KEY uk_world_event_party (event_id, party_type, party_id),
    KEY idx_world_event_party_target (party_type, party_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='事件参与者';
