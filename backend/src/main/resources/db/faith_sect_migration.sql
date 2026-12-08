-- ----------------------------------------------------------------------------
-- 信仰 / 派系分离迁移（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 信仰与派系成为两种对象：信仰保留基础设定与经典，派系从属于信仰并拥有教义与价值观。
-- 2. 每个现有信仰生成一个默认派系，原分支信仰转成其所属信仰下的派系，历史教义 / 价值观 / 阵营引用均迁移到派系。
-- 3. 信仰特有价值观轴仍归信仰所有，派系沿用；原分支信仰的轴挂回其所属信仰。
-- 4. 关联表的唯一键从 faith_id 调整为 sect_id，允许同一信仰下不同派系选择相同教义 / 轴。
-- ----------------------------------------------------------------------------

DROP PROCEDURE IF EXISTS migrate_faith_sect;
DELIMITER $$
CREATE PROCEDURE migrate_faith_sect()
BEGIN
    DECLARE col_count INT;

    -- 1. 派系表
    SELECT COUNT(*) INTO col_count
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_sect';
    IF col_count = 0 THEN
        CREATE TABLE t_faith_sect (
            id BIGINT NOT NULL AUTO_INCREMENT COMMENT '派系ID',
            faith_id BIGINT NOT NULL COMMENT '所属信仰ID',
            source_faith_id BIGINT DEFAULT NULL COMMENT '迁移来源的原信仰行ID（仅用于历史数据回溯）',
            code VARCHAR(64) NOT NULL COMMENT '派系代号，全局唯一',
            name VARCHAR(100) NOT NULL COMMENT '派系名称',
            description TEXT COMMENT '派系简介',
            origin VARCHAR(200) DEFAULT NULL COMMENT '起源与形成',
            region VARCHAR(200) DEFAULT NULL COMMENT '主要流行地区',
            symbol VARCHAR(200) DEFAULT NULL COMMENT '象征物',
            sort_order INT NOT NULL DEFAULT 0 COMMENT '同信仰内展示顺序',
            is_orthodox TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否正统派系（每个信仰至多一个）',
            created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
            updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
            PRIMARY KEY (id),
            UNIQUE KEY uk_faith_sect_code (code),
            KEY idx_faith_sect_faith (faith_id),
            KEY idx_faith_sect_source (source_faith_id)
        ) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '信仰派系（隶属信仰，拥有教义与价值观）';
    END IF;

    -- 2. 三张引用表增加 sect_id（历史 faith_id 列保留，统一写为所属信仰ID）
    SELECT COUNT(*) INTO col_count FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_doctrine_link' AND COLUMN_NAME = 'sect_id';
    IF col_count = 0 THEN
        ALTER TABLE t_faith_doctrine_link ADD COLUMN sect_id BIGINT NULL COMMENT '派系ID';
    END IF;
    SELECT COUNT(*) INTO col_count FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_value' AND COLUMN_NAME = 'sect_id';
    IF col_count = 0 THEN
        ALTER TABLE t_faith_value ADD COLUMN sect_id BIGINT NULL COMMENT '派系ID';
    END IF;
    SELECT COUNT(*) INTO col_count FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faction_faith' AND COLUMN_NAME = 'sect_id';
    IF col_count = 0 THEN
        ALTER TABLE t_faction_faith ADD COLUMN sect_id BIGINT NULL COMMENT '派系ID';
    END IF;

    -- 3. 为每个主信仰建默认派系；每个旧分支信仰转成其父信仰下的派系
    INSERT INTO t_faith_sect (faith_id, source_faith_id, code, name, description, origin, region, symbol, sort_order)
    SELECT f.id, f.id, CONCAT('SECT_', f.code, '_MAIN'), CONCAT(f.name, ' · 正统派系'),
           f.description, f.origin, f.region, f.symbol, 0
    FROM t_faith f
    WHERE f.parent_id IS NULL
      AND NOT EXISTS (SELECT 1 FROM t_faith_sect s WHERE s.source_faith_id = f.id);

    INSERT INTO t_faith_sect (faith_id, source_faith_id, code, name, description, origin, region, symbol, sort_order)
    SELECT f.id, f.id, CONCAT('SECT_', f.code), f.name,
           f.description, f.origin, f.region, f.symbol, 1
    FROM t_faith f
    WHERE f.parent_id IS NOT NULL
      AND NOT EXISTS (SELECT 1 FROM t_faith_sect s WHERE s.source_faith_id = f.id);

    -- 4. 原信仰行上的教义、价值观、阵营引用改挂到对应派系
    UPDATE t_faith_doctrine_link l
    JOIN t_faith_sect s ON s.source_faith_id = l.faith_id
    SET l.sect_id = s.id
    WHERE l.sect_id IS NULL;

    UPDATE t_faith_value v
    JOIN t_faith_sect s ON s.source_faith_id = v.faith_id
    SET v.sect_id = s.id
    WHERE v.sect_id IS NULL;

    UPDATE t_faction_faith r
    JOIN t_faith_sect s ON s.source_faith_id = r.faith_id
    SET r.sect_id = s.id
    WHERE r.sect_id IS NULL;

    -- 阵营引用的 faith_id 统一写成所属信仰（派系父级），供树状派生使用
    UPDATE t_faction_faith r
    JOIN t_faith f ON f.id = r.faith_id
    SET r.faith_id = COALESCE(f.parent_id, f.id)
    WHERE f.parent_id IS NOT NULL;

    -- 信仰特有轴仍归信仰：旧分支信仰上的轴挂回父信仰
    UPDATE t_value_axis a
    JOIN t_faith f ON f.id = a.faith_id AND f.parent_id IS NOT NULL
    SET a.faith_id = f.parent_id;

    -- 5. 解除旧唯一键（同一信仰下不同派系应能选同一条教义 / 同一条轴）
    SELECT COUNT(*) INTO col_count FROM information_schema.statistics
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_doctrine_link' AND INDEX_NAME = 'PRIMARY';
    IF col_count > 0 THEN
        ALTER TABLE t_faith_doctrine_link DROP PRIMARY KEY;
    END IF;
    SELECT COUNT(*) INTO col_count FROM information_schema.statistics
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_value' AND INDEX_NAME = 'PRIMARY';
    IF col_count > 0 THEN
        ALTER TABLE t_faith_value DROP PRIMARY KEY;
    END IF;
    SELECT COUNT(*) INTO col_count FROM information_schema.statistics
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faction_faith' AND INDEX_NAME = 'uk_faction_faith';
    IF col_count > 0 THEN
        ALTER TABLE t_faction_faith DROP INDEX uk_faction_faith;
    END IF;

    -- 旧 faith_id 统一写为所属信仰，仅作兼容字段
    UPDATE t_faith_doctrine_link l
    JOIN t_faith f ON f.id = l.faith_id
    SET l.faith_id = COALESCE(f.parent_id, f.id)
    WHERE f.parent_id IS NOT NULL;
    UPDATE t_faith_value v
    JOIN t_faith f ON f.id = v.faith_id
    SET v.faith_id = COALESCE(f.parent_id, f.id)
    WHERE f.parent_id IS NOT NULL;

    -- 无对应派系的孤立引用无法归属，先清理再置为非空
    DELETE FROM t_faith_doctrine_link WHERE sect_id IS NULL;
    DELETE FROM t_faith_value WHERE sect_id IS NULL;
    DELETE FROM t_faction_faith WHERE sect_id IS NULL;

    ALTER TABLE t_faith_doctrine_link MODIFY COLUMN sect_id BIGINT NOT NULL;
    ALTER TABLE t_faith_value MODIFY COLUMN sect_id BIGINT NOT NULL;
    ALTER TABLE t_faction_faith MODIFY COLUMN sect_id BIGINT NOT NULL;

    SELECT COUNT(*) INTO col_count FROM information_schema.statistics
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_doctrine_link' AND INDEX_NAME = 'PRIMARY';
    IF col_count = 0 THEN
        ALTER TABLE t_faith_doctrine_link ADD PRIMARY KEY (sect_id, doctrine_id);
    END IF;
    SELECT COUNT(*) INTO col_count FROM information_schema.statistics
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faith_value' AND INDEX_NAME = 'PRIMARY';
    IF col_count = 0 THEN
        ALTER TABLE t_faith_value ADD PRIMARY KEY (sect_id, axis_id);
    END IF;
    SELECT COUNT(*) INTO col_count FROM information_schema.statistics
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_faction_faith' AND INDEX_NAME = 'uk_faction_faith_sect';
    IF col_count = 0 THEN
        ALTER TABLE t_faction_faith ADD UNIQUE KEY uk_faction_faith_sect (faction_id, sect_id);
    END IF;

    -- 6. 旧分支的经典引用并入所属信仰，随后删除旧分支信仰行（内容已保存在派系中）
    INSERT IGNORE INTO t_faith_classic_link (faith_id, classic_id, sort_order)
    SELECT COALESCE(f.parent_id, f.id), l.classic_id, l.sort_order
    FROM t_faith_classic_link l
    JOIN t_faith f ON f.id = l.faith_id
    WHERE f.parent_id IS NOT NULL;

    DELETE l FROM t_faith_classic_link l
    JOIN t_faith f ON f.id = l.faith_id
    WHERE f.parent_id IS NOT NULL;

    DELETE FROM t_faith WHERE parent_id IS NOT NULL;
END$$
DELIMITER ;

CALL migrate_faith_sect();
DROP PROCEDURE migrate_faith_sect;

-- 供核对：SELECT COUNT(*) FROM t_faith_sect; SELECT COUNT(*) FROM t_faith;
