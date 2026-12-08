-- ----------------------------------------------------------------------------
-- 联盟价值观一致性团结度条目 + 联盟价值观默认中立（幂等，可重复执行）
-- ----------------------------------------------------------------------------
-- 1. 新增第七项非自定义团结度条目「价值观一致性」，基础值 15；
--    特有规则为成员逐轴偏离联盟选择 1/2/3/4 档时分别扣 0/0/1/2 分。
-- 2. 为所有已有联盟按当前目的补齐可用价值观轴的中立选择，已有选择不覆盖。
-- 3. 已由用户调整过的基础值或规则不会被覆盖；复跑只补缺失项。
-- ----------------------------------------------------------------------------

USE fantasy_world;

SET @value_rule_json = JSON_OBJECT(
    'extraCulturePenalty', 15,
    'subcultureFactorPercent', 50,
    'extraSectPenalty', 15,
    'heresyPenalty', 20,
    'extraRacePenalty', 15,
    'subraceFactorPercent', 50,
    'sameTopIdeologyBonus', 5,
    'differentTopIdeologyPenalty', 5,
    'attitudeImpacts', JSON_OBJECT(
        'ALLIANCE', 10,
        'COOPERATIVE', 6,
        'INDIFFERENT', 0,
        'WARY', -3,
        'BULLYING', -8,
        'HOSTILE', -12),
    'eraPenalties', JSON_OBJECT(
        'TRIBE', 5,
        'CITY_STATE', 8,
        'EMPIRE', 12,
        'INDUSTRIAL', 15,
        'REALM', 20),
    'valueDeviationPenalties', JSON_OBJECT('1', 0, '2', 0, '3', 1, '4', 2)
);

INSERT INTO t_alliance_cohesion_item (code, name, description, base_value, rule_config, sort_order)
SELECT 'VALUE', '价值观一致性',
       '成员阵营价值观与联盟价值观的契合程度；逐成员、逐轴按偏离档数扣分。',
       15, CAST(@value_rule_json AS CHAR), 7
WHERE NOT EXISTS (SELECT 1 FROM t_alliance_cohesion_item i WHERE i.code = 'VALUE');

UPDATE t_alliance_cohesion_item
SET rule_config = JSON_SET(
        COALESCE(rule_config, JSON_OBJECT()),
        '$.valueDeviationPenalties', JSON_OBJECT('1', 0, '2', 0, '3', 1, '4', 2))
WHERE code = 'VALUE'
  AND (rule_config IS NULL OR TRIM(rule_config) = ''
       OR JSON_CONTAINS_PATH(rule_config, 'one', '$.valueDeviationPenalties') = 0);

-- 为已有联盟补齐中立选择：通用轴 + 该联盟目的对应的目的特有轴
INSERT INTO t_alliance_value_selection (alliance_id, axis_id, option_id)
SELECT a.id, axis.id, opt.id
FROM t_alliance a
JOIN t_value_axis axis
  ON axis.enabled = 1
 AND (
        axis.category = 'COMMON'
        OR (
            axis.category = 'ALLIANCE_PURPOSE'
            AND EXISTS (
                SELECT 1 FROM t_alliance_purpose p
                WHERE p.id = axis.purpose_id
                  AND JSON_SEARCH(a.purpose_ids, 'one', p.code) IS NOT NULL
            )
        )
     )
JOIN t_value_option opt
  ON opt.axis_id = axis.id AND opt.code = 'NEUTRAL'
WHERE NOT EXISTS (
    SELECT 1 FROM t_alliance_value_selection s
    WHERE s.alliance_id = a.id AND s.axis_id = axis.id
);

-- 核对：
-- SELECT code, base_value, rule_config FROM t_alliance_cohesion_item ORDER BY sort_order;
-- SELECT alliance_id, COUNT(*) FROM t_alliance_value_selection GROUP BY alliance_id;
