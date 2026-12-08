-- ============================================
-- 信仰模块进阶迁移：移除狂热度 / 分支信仰 / 信仰经典 / 阵营多信仰
-- 执行方式: mysql -uroot -proot < faith_advanced_migration.sql
--
-- 前置：先执行 faith_migration.sql。
--
-- 规则：
--   1. 删除 t_faith.zealotry（狂热度不再参与设定）。
--   2. t_faith 增加 parent_id，支持从主信仰复制创建分支信仰。
--   3. 新增 t_faith_classic 管理信仰经典著作。
--   4. 新增 t_faction_faith：阵营可登记多个信仰及态度（国教/认可/容忍/反对/清除）与占比，
--      占比合计必须为 100%；主流信仰按占比 + 分支父链派生，与主流文化同规则。
--   5. 原 t_faction.official_faith_id 迁移为国教（STATE）记录，占比 100%。
--   6. 本脚本幂等，可重复执行，不覆盖用户已有数据。
-- ============================================

USE fantasy_world;

-- -------------------------------------------
-- 1. 信仰主表：加 parent_id，移除 zealotry
-- -------------------------------------------
SET @has_col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_faith'
      AND COLUMN_NAME = 'parent_id'
);
SET @add_col = IF(@has_col = 0,
    'ALTER TABLE t_faith ADD COLUMN parent_id BIGINT NULL COMMENT ''父信仰ID，为空表示主信仰'' AFTER faith_type',
    'SELECT 1');
PREPARE stmt FROM @add_col;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_idx = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_faith'
      AND INDEX_NAME = 'idx_faith_parent'
);
SET @add_idx = IF(@has_idx = 0,
    'ALTER TABLE t_faith ADD INDEX idx_faith_parent (parent_id)',
    'SELECT 1');
PREPARE stmt FROM @add_idx;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_col = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'fantasy_world'
      AND TABLE_NAME = 't_faith'
      AND COLUMN_NAME = 'zealotry'
);
SET @drop_col = IF(@has_col > 0,
    'ALTER TABLE t_faith DROP COLUMN zealotry',
    'SELECT 1');
PREPARE stmt FROM @drop_col;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- -------------------------------------------
-- 2. 信仰经典著作
-- -------------------------------------------
CREATE TABLE IF NOT EXISTS t_faith_classic (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '经典ID',
    faith_id     BIGINT       NOT NULL                COMMENT '所属信仰ID',
    title        VARCHAR(200) NOT NULL                COMMENT '著作名称',
    category     VARCHAR(30)  NOT NULL DEFAULT 'OTHER' COMMENT '类别：SCRIPTURE经文/COMMENTARY注释/CHRONICLE史传/RITUAL仪轨/CODE戒律/OTHER其他',
    author       VARCHAR(100)                         COMMENT '作者或编纂者',
    era          VARCHAR(100)                         COMMENT '成书年代',
    language     VARCHAR(50)                          COMMENT '语言',
    summary      TEXT                                 COMMENT '内容概要',
    excerpt      TEXT                                 COMMENT '摘录或核心段落',
    sort_order   INT          NOT NULL DEFAULT 0      COMMENT '展示顺序',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_faith_classic_faith (faith_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信仰经典著作';

-- -------------------------------------------
-- 3. 阵营信仰引用
-- -------------------------------------------
CREATE TABLE IF NOT EXISTS t_faction_faith (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    faction_id      BIGINT       NOT NULL                COMMENT '阵营ID',
    faith_id        BIGINT       NOT NULL                COMMENT '信仰ID',
    attitude        VARCHAR(20)  NOT NULL DEFAULT 'RECOGNIZED' COMMENT '阵营态度：STATE国教/RECOGNIZED认可/TOLERATED容忍/OPPOSED反对/BANNED清除',
    ratio           INT          NOT NULL DEFAULT 0      COMMENT '信仰占比（0~100），同一阵营合计必须为100',
    reference_level VARCHAR(20)  NOT NULL DEFAULT 'PARTIAL' COMMENT '派生结果缓存：MAIN主流/PARTIAL其他',
    note            VARCHAR(300)                         COMMENT '说明',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_faction_faith (faction_id, faith_id),
    KEY idx_faction_faith_faith (faith_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阵营信仰构成与态度';

-- 4. 历史 official_faith_id 迁移为国教记录（已存在则不重复写入）
INSERT INTO t_faction_faith (faction_id, faith_id, attitude, ratio, reference_level, note)
SELECT f.id, f.official_faith_id, 'STATE', 100, 'MAIN', NULL
FROM t_faction f
WHERE f.official_faith_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM t_faction_faith ff
      WHERE ff.faction_id = f.id AND ff.faith_id = f.official_faith_id
  );

-- 历史列不再由应用层读写，清空避免与新表数据冲突
UPDATE t_faction SET official_faith_id = NULL WHERE official_faith_id IS NOT NULL;
