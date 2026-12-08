-- ----------------------------------------------------------------------------
-- 阵营联盟示例种子（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 依据现有四个阵营的设定生成四组联盟：
-- 1. 苍穹议会 + 星辉商会：至高秩序 / 研究合作
-- 2. 苍穹议会 + 赤焰教团：军事同盟
-- 3. 赤焰教团 + 森罗同盟：神圣契约
-- 4. 星辉商会 + 森罗同盟：商贸联合 / 自然（通过商贸联合对应的自然理念目的）
--
-- 每个阵营参与的联盟目的互不重复，符合「一个阵营不能加入重复目的联盟」规则。
-- 团结度与等级不在本脚本硬编码，执行后调用 /api/alliances/recalculate 按实际阵营数据计算。
-- ----------------------------------------------------------------------------

INSERT INTO t_alliance (code, name, description, founder_faction_id, purpose_ids, cohesion, level, color)
SELECT seed.code, seed.name, seed.description,
       (SELECT f.id FROM t_faction f WHERE f.name = seed.founder_name LIMIT 1),
       seed.purpose_ids, 0, 1, seed.color
FROM (
    SELECT 'ASTRAL_CODE_COVENANT' AS code,
           '星界法典同盟' AS name,
           '由苍穹议会与星辉商会共同订立的规章同盟，以成文法典维系秩序，并以共享研究推动理性。' AS description,
           '苍穹议会' AS founder_name,
           '["SUPREME_ORDER","RESEARCH_COOP"]' AS purpose_ids,
           '#d8b45a' AS color
    UNION ALL
    SELECT 'ASTRAL_EMBER_PACT',
           '苍焰防御协定',
           '苍穹议会与赤焰教团面对共同外敌时缔结的军事协定，将理性调度与毁灭战力纳入统一防线。',
           '苍穹议会',
           '["MILITARY_PACT"]',
           '#e5484d'
    UNION ALL
    SELECT 'EMBER_GROVE_COVENANT',
           '焚林再造圣约',
           '赤焰教团与森罗同盟承认焚尽与新生的共同循环，以神圣誓约约束彼此的战争与祭祀。',
           '赤焰教团',
           '["SACRED_COVENANT"]',
           '#a855f7'
    UNION ALL
    SELECT 'GROVE_STAR_TRADE',
           '森辉商贸联合',
           '森罗同盟与星辉商会开辟的跨森林商路，以互市换取资源，并共同维护自然环境的承载边界。',
           '星辉商会',
           '["TRADE_UNION"]',
           '#22c55e'
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_alliance a WHERE a.code = seed.code)
  AND EXISTS (SELECT 1 FROM t_faction f WHERE f.name = seed.founder_name);

-- 成员：发起阵营与共同加入阵营
INSERT INTO t_alliance_member (alliance_id, faction_id)
SELECT a.id, f.id
FROM t_alliance a
JOIN (
    SELECT 'ASTRAL_CODE_COVENANT' AS alliance_code, '苍穹议会' AS faction_name
    UNION ALL SELECT 'ASTRAL_CODE_COVENANT', '星辉商会'
    UNION ALL SELECT 'ASTRAL_EMBER_PACT', '苍穹议会'
    UNION ALL SELECT 'ASTRAL_EMBER_PACT', '赤焰教团'
    UNION ALL SELECT 'EMBER_GROVE_COVENANT', '赤焰教团'
    UNION ALL SELECT 'EMBER_GROVE_COVENANT', '森罗同盟'
    UNION ALL SELECT 'GROVE_STAR_TRADE', '星辉商会'
    UNION ALL SELECT 'GROVE_STAR_TRADE', '森罗同盟'
) AS pair ON pair.alliance_code = a.code
JOIN t_faction f ON f.name = pair.faction_name
WHERE NOT EXISTS (
    SELECT 1 FROM t_alliance_member m
    WHERE m.alliance_id = a.id AND m.faction_id = f.id
);

-- 供核对：
-- SELECT a.code, a.name, a.purpose_ids, GROUP_CONCAT(f.name) FROM t_alliance a
-- LEFT JOIN t_alliance_member m ON m.alliance_id = a.id
-- LEFT JOIN t_faction f ON f.id = m.faction_id
-- GROUP BY a.id;
