-- ============================================
-- 种族权利与阵营种族模块迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot < race_right_migration.sql
--
-- 规则：
--   1. 种族权利（t_race_right）类似价值观轴：一项权利含多个可选档位（t_race_right_option）。
--   2. 选项可解锁其他种族权利：option.unlock_right_ids 为目标权利 ID 的 JSON 数组。
--      没有任何选项解锁的权利为「根权利」，始终可选；被解锁的权利需其前置选项被选中后才可选。
--   3. 阵营种族（t_faction_race）：role=MAIN 主体种族 / MINORITY 次要种族，ratio 为人口占比（0~100）。
--      主体 + 已添加次要种族的占比之和不得超过 100，剩余部分视为「其他种族」。
--   4. 阵营种族权利（t_faction_race_right）：race_id=0 表示「预设次要种族权利」，
--      即未添加到次要种族列表中的其他种族默认采用的权利配置。
--   5. 本脚本幂等：建表 IF NOT EXISTS；种子数据 WHERE NOT EXISTS，可重复执行。
-- ============================================

USE fantasy_world;

-- 1. 种族权利表
CREATE TABLE IF NOT EXISTS t_race_right (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '种族权利ID',
    code         VARCHAR(64)  NOT NULL                COMMENT '权利代号（全局唯一）',
    name         VARCHAR(100) NOT NULL                COMMENT '权利名称，如 公民权',
    description  TEXT                                 COMMENT '权利说明',
    sort_order   INT          NOT NULL DEFAULT 0       COMMENT '展示顺序',
    enabled      TINYINT(1)   NOT NULL DEFAULT 1       COMMENT '是否启用',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_race_right_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='种族权利表';

-- 2. 种族权利选项表
CREATE TABLE IF NOT EXISTS t_race_right_option (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '选项ID',
    right_id          BIGINT       NOT NULL                COMMENT '所属种族权利ID',
    code              VARCHAR(64)  NOT NULL                COMMENT '选项代号',
    name              VARCHAR(100) NOT NULL                COMMENT '选项名称，如 奴隶',
    description       TEXT                                 COMMENT '选项说明',
    unlock_right_ids  TEXT                                 COMMENT '解锁的种族权利ID列表（JSON数组字符串）',
    sort_order        INT          NOT NULL DEFAULT 1       COMMENT '选项顺序',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_race_right_option_code (right_id, code),
    KEY idx_rro_right (right_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='种族权利选项表';

-- 3. 阵营-种族关联表
CREATE TABLE IF NOT EXISTS t_faction_race (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '关联ID',
    faction_id  BIGINT      NOT NULL                COMMENT '阵营ID',
    race_id     BIGINT      NOT NULL                COMMENT '种族ID（来自 t_race）',
    role        VARCHAR(16) NOT NULL DEFAULT 'MINORITY' COMMENT '角色：MAIN主体 / MINORITY次要',
    ratio       INT         NOT NULL DEFAULT 0       COMMENT '人口占比（0~100）',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faction_race (faction_id, race_id),
    KEY idx_faction_race_faction (faction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阵营-种族关联表';

-- 4. 阵营-种族权利选择表（race_id=0 表示预设次要种族权利）
CREATE TABLE IF NOT EXISTS t_faction_race_right (
    faction_id  BIGINT NOT NULL COMMENT '阵营ID',
    race_id     BIGINT NOT NULL COMMENT '种族ID；0 表示预设次要种族权利',
    right_id    BIGINT NOT NULL COMMENT '种族权利ID',
    option_id   BIGINT NOT NULL COMMENT '选中的选项ID',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '选择时间',
    PRIMARY KEY (faction_id, race_id, right_id),
    KEY idx_frr_option (option_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阵营种族权利选择表';

-- ============================================
-- 种子数据：3 项种族权利
-- ============================================
INSERT INTO t_race_right (id, code, name, description, sort_order)
SELECT * FROM (
    SELECT 1 AS id, 'CITIZENSHIP' AS code, '公民权' AS name,
           '决定一个种族在阵营中的基本身份与法律地位；选择「奴隶」可解锁奴役类型，选择「不可接触者」可解锁净化方式。' AS description, 1 AS sort_order
    UNION ALL SELECT 2, 'SLAVERY_TYPE', '奴役类型', '当公民权选择「奴隶」后可用：决定奴役以何种形式存在。', 2
    UNION ALL SELECT 3, 'PURIFICATION', '净化方式', '当公民权选择「不可接触者」后可用：决定对不可接触者采取何种处置。', 3
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_race_right);

-- 种子数据：各项权利的档位
-- 公民权(1)：完整公民权 / 居留权 / 奴隶(解锁2) / 不可接触者(解锁3)
INSERT INTO t_race_right_option (id, right_id, code, name, description, unlock_right_ids, sort_order)
SELECT * FROM (
    SELECT 1 AS id, 1 AS right_id, 'FULL' AS code, '完整公民权' AS name, '享有完整的公民权利与保护。' AS description, NULL AS unlock_right_ids, 1 AS sort_order
    UNION ALL SELECT 2, 1, 'RESIDENT', '居留权', '允许居住但政治权利受限。', NULL, 2
    UNION ALL SELECT 3, 1, 'SLAVE', '奴隶', '被视为财产，可被支配；解锁「奴役类型」。', '[2]', 3
    UNION ALL SELECT 4, 1, 'UNTOUCHABLE', '不可接触者', '被社会隔离与排斥；解锁「净化方式」。', '[3]', 4
    UNION ALL SELECT 5, 2, 'UNSPECIFIED', '未指定', '暂不细化奴役形式。', NULL, 1
    UNION ALL SELECT 6, 2, 'DEBT', '债务奴役', '因债务而服役，清偿后可脱身。', NULL, 2
    UNION ALL SELECT 7, 2, 'WAR_CAPTIVE', '战俘奴役', '战败者被强制役使。', NULL, 3
    UNION ALL SELECT 8, 2, 'HEREDITARY', '世袭奴役', '奴役身份世代相传。', NULL, 4
    UNION ALL SELECT 9, 3, 'UNSPECIFIED', '未指定', '暂不细化净化方式。', NULL, 1
    UNION ALL SELECT 10, 3, 'SEGREGATION', '隔离居住', '划定专区限制共处。', NULL, 2
    UNION ALL SELECT 11, 3, 'EXPULSION', '驱逐出境', '强制迁出阵营疆域。', NULL, 3
    UNION ALL SELECT 12, 3, 'ASSIMILATION', '同化改造', '通过强制改造消解原有身份。', NULL, 4
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_race_right_option);

ALTER TABLE t_race_right AUTO_INCREMENT = 4;
ALTER TABLE t_race_right_option AUTO_INCREMENT = 13;
