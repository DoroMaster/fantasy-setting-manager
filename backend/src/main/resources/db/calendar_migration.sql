-- ============================================
-- 历法模块迁移脚本（在既有 fantasy_world 库上执行）
-- 执行方式: mysql -uroot -proot --default-character-set=utf8mb4 < calendar_migration.sql
--
-- 规则：
--   1. 统一绝对时间轴：以「绝对年份」为横坐标，正整数为公元后，负数为公元前。
--   2. 每个历法用 epoch_offset 记录自己第 1 年落在绝对轴上的位置，
--      即「历法第 1 年 = 绝对年份 epoch_offset」；偏移越小，历法元年越早。
--   3. 换算公式（历法年份 -> 绝对年份）：absolute = epoch_offset + (year - 1)
--      换算公式（绝对年份 -> 历法年份）：year = absolute - epoch_offset + 1
--   4. 历法类型 calendar_type：SOLAR 太阳历 / LUNAR 月亮历 / LUNISOLAR 日月合历 / STELLAR 星历 / STELLUNAR 星月合历。
--   5. 每年月数、每月天数为历法自身的构造设定，用于说明该历法如何切分一年。
--   6. 别称：month_aliases 为月份别称数组；year_alias_mode 可为 NONE/SEXAGENARY/EARTHLY_BRANCH/CUSTOM，
--      CUSTOM 时读取 year_aliases 循环数组。别称仅作展示，不参与换算。
-- ============================================

USE fantasy_world;

CREATE TABLE IF NOT EXISTS t_calendar (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '历法ID',
    code            VARCHAR(64)  NOT NULL                COMMENT '历法代号（全局唯一）',
    name            VARCHAR(100) NOT NULL                COMMENT '历法名称，如 公历、精灵历',
    description     TEXT                                 COMMENT '历法说明（解释名称本身的含义与内容）',
    calendar_type   VARCHAR(20)  NOT NULL DEFAULT 'SOLAR' COMMENT '历法类型：SOLAR太阳历/LUNAR月亮历/LUNISOLAR日月合历/STELLAR星历/STELLUNAR星月合历',
    epoch_name      VARCHAR(50)  NOT NULL DEFAULT '元年' COMMENT '纪元名称，如 公元、精灵纪元',
    epoch_offset    INT          NOT NULL DEFAULT 0       COMMENT '历法第1年对应的绝对年份；越小代表元年越早',
    months_per_year INT          NOT NULL DEFAULT 12      COMMENT '每年月数',
    days_per_month  INT          NOT NULL DEFAULT 30      COMMENT '每月天数（简化模型）',
    month_aliases   TEXT         NULL                     COMMENT '月份别称 JSON 数组，第1项对应第1月',
    year_alias_mode VARCHAR(20)  NOT NULL DEFAULT 'NONE'  COMMENT '年份别称模式：NONE/SEXAGENARY/EARTHLY_BRANCH/CUSTOM',
    year_aliases    TEXT         NULL                     COMMENT '自定义年份别称循环 JSON 数组',
    color           VARCHAR(20)  NOT NULL DEFAULT '#d8b45a' COMMENT '时间轴上的标识色',
    sort_order      INT          NOT NULL DEFAULT 0       COMMENT '展示顺序',
    enabled         TINYINT(1)   NOT NULL DEFAULT 1       COMMENT '是否启用（停用的历法不进入时间轴）',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_calendar_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='历法表';

-- 示例历法：以公历为统一基准，其余历法用元年纪元偏移体现彼此的先后关系；五种类型各取一例
INSERT INTO t_calendar (code, name, description, calendar_type, epoch_name, epoch_offset, months_per_year, days_per_month, month_aliases, year_alias_mode, year_aliases, color, sort_order)
SELECT * FROM (
    SELECT 'GREGORIAN' AS code, '公历' AS name,
           '以公元纪年为基准的通用太阳历，一年分十二月，是其他历法换算的统一参照。' AS description,
           'SOLAR' AS calendar_type,
           '公元' AS epoch_name, 0 AS epoch_offset, 12 AS months_per_year, 30 AS days_per_month,
           '["孟春","仲春","季春","孟夏","仲夏","季夏","孟秋","仲秋","季秋","孟冬","仲冬","季冬"]' AS month_aliases,
           'NONE' AS year_alias_mode, '[]' AS year_aliases, '#3b82f6' AS color, 1 AS sort_order
    UNION ALL SELECT 'ELVEN', '精灵历',
           '精灵文明以远古大分裂之年为起点的纪年方式，依月相盈亏编排岁月，元年远早于公历，悠长的纪年映照其绵延的传承。',
           'LUNAR', '精灵纪元', -1200, 12, 30,
           '["新芽月","嫩枝叶月","繁花月","暖风月","长日月","烈焰月","金色月","丰收月","落叶月","晦暗月","寒霜月","静谧月"]',
           'SEXAGENARY', '[]', '#22c55e', 2
    UNION ALL SELECT 'DWARVEN', '矮人历',
           '矮人以群山铸城之年为元首的纪年法，兼顾日轮与月相安排十二个月，强调岩层与锻造的节律。',
           'LUNISOLAR', '山岩纪元', -800, 12, 30,
           '["霜月","雾月","寒月","雪月","冰月","风月","花月","雨月","雷月","炎月","星月","朔月"]',
           'EARTHLY_BRANCH', '[]', '#d8b45a', 3
    UNION ALL SELECT 'DRACONIC', '龙裔历',
           '龙裔以巨龙之星降临之约为纪元开端的星历，元年晚于公历，以星轨与龙的蜕变周期标识年代。',
           'STELLAR', '龙纪', 350, 12, 30,
           '["初焰月","炽鳞月","焚风月","熔岩月","曜金月","裂谷月","暮炎月","灰烬月","寒鳞月","蛰伏月","醒龙月","祭龙月"]',
           'CUSTOM', '["龙初","龙腾","龙翔","龙盛","龙隐","龙寂"]', '#ef4444', 4
    UNION ALL SELECT 'ASTRAL', '星辉历',
           '观星者以星辰连线大成之年为零点的星历，兼采月相定节令，元年晚于公历，用星象更替标记岁月流转。',
           'STELLUNAR', '星辉纪元', 1200, 12, 30,
           '["星遥月","星寂月","星辉月","星芒月","星轨月","星陨月","星兴月","星灿月","星渡月","星隐月","星幻月","星归月"]',
           'CUSTOM', '["星纪","玄枵","娵訾","降娄","大梁","实沈","鹑首","鹑火","鹑尾","寿星","大火","析木"]', '#a855f7', 5
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_calendar);
