-- ============================================================
-- 角色特质库扩充种子（幂等）
-- 按稳定 code 判重；已有特质不覆盖，避免冲掉用户在页面上的编辑。
-- 互斥关系按特质代码成对建立，仅在未包含对方 ID 时追加，双向写入。
-- ============================================================

INSERT INTO t_character_trait
    (code, name, description, color, kind,
     effect_destruction, effect_fusion, effect_order, effect_reason, effect_nature, sort_order)
SELECT * FROM (
    SELECT 'TR_RESILIENT' AS code, '坚韧' AS name, '在挫折与伤痛中仍能维持行动能力，不因短暂失败而退出。' AS description, '#22c55e' AS color, 'GOOD' AS kind, 1 AS d, 0 AS f, 2 AS o, 0 AS r, 1 AS n, 130 AS sort_order
    UNION ALL SELECT 'TR_JUST', '公正', '按同一准则衡量亲疏，不因私情改变裁决的尺度。', '#eab308', 'GOOD', 0, 1, 3, 1, 0, 140
    UNION ALL SELECT 'TR_HONEST', '诚信', '言说与事实相符，承诺不因局势变化而轻易改口。', '#38bdf8', 'GOOD', 0, 1, 2, 1, 0, 150
    UNION ALL SELECT 'TR_DILIGENT', '勤勉', '愿意长期投入重复劳动，直到任务确实完成而非仅仅开始。', '#f59e0b', 'GOOD', 0, 0, 2, 1, 1, 160
    UNION ALL SELECT 'TR_HUMBLE', '谦逊', '清楚自身限度，愿意承认他人的长处与贡献。', '#14b8a6', 'GOOD', 0, 2, 1, 1, 0, 170
    UNION ALL SELECT 'TR_WISE', '睿智', '能从经验中抽取规律，在复杂局势里作出稳妥而克制的判断。', '#8b5cf6', 'GOOD', 0, 1, 1, 3, 0, 180
    UNION ALL SELECT 'TR_FORESIGHT', '远见', '习惯评估长期后果，愿意为未来承担眼前的代价。', '#60a5fa', 'GOOD', 0, 0, 2, 2, 1, 190
    UNION ALL SELECT 'TR_TEMPERATE', '节制', '能控制欲望与冲动，使行为维持在可承受的尺度内。', '#2dd4bf', 'GOOD', 0, 1, 2, 1, 1, 200
    UNION ALL SELECT 'TR_EMPATHIC', '同理心', '能体会他人的处境，并据此调整自己的言辞与行动。', '#4ade80', 'GOOD', 0, 2, 0, 1, 2, 210
    UNION ALL SELECT 'TR_TRUSTING', '信任', '在没有确凿反证之前，愿意相信同伴的承诺与善意。', '#a3e635', 'GOOD', 0, 2, 1, 0, 0, 220

    UNION ALL SELECT 'TR_CURIOUS', '好奇', '对未知保持探究欲，愿意为获得新知付出额外的时间。', '#a78bfa', 'NEUTRAL', 0, 1, -1, 2, 1, 230
    UNION ALL SELECT 'TR_PRAGMATIC', '务实', '以可行性与代价衡量方案，较少被抽象原则牵着走。', '#94a3b8', 'NEUTRAL', 1, -1, 1, 2, 0, 240
    UNION ALL SELECT 'TR_WANDERER', '漂泊', '不长期安居一地，习惯在迁徙与旅途中寻找机会。', '#38bdf8', 'NEUTRAL', 0, 1, -1, 0, 2, 250
    UNION ALL SELECT 'TR_SECRETIVE', '隐秘', '倾向隐藏真实意图与信息，不轻易向外人袒露心事。', '#64748b', 'NEUTRAL', 0, -1, -1, 1, 0, 260
    UNION ALL SELECT 'TR_FRANK', '直言', '不回避冲突地表达意见，即使话锋不利也照实说出。', '#fb923c', 'NEUTRAL', 1, 0, -1, 1, 0, 270
    UNION ALL SELECT 'TR_NOSTALGIC', '怀旧', '以过去的标准衡量当下，珍视旧日传统与旧识。', '#c084fc', 'NEUTRAL', 0, 1, 1, 0, 1, 280

    UNION ALL SELECT 'TR_ARROGANT', '傲慢', '高估自身价值并轻视他人意见，把不同声音视作冒犯。', '#dc2626', 'BAD', 1, -2, 1, -1, 0, 290
    UNION ALL SELECT 'TR_DECEITFUL', '虚伪', '表面迎合而另有打算，言行与真实信念彼此不符。', '#9f1239', 'BAD', 0, -2, -1, -1, 0, 300
    UNION ALL SELECT 'TR_LAZY', '懈怠', '缺乏持续投入的意愿，遇到阻碍便搁置任务。', '#78716c', 'BAD', 0, 0, -2, -1, -1, 310
    UNION ALL SELECT 'TR_RECKLESS', '鲁莽', '未评估后果便仓促行动，常把风险转嫁给同伴。', '#ea580c', 'BAD', 2, 0, -2, -2, 0, 320
    UNION ALL SELECT 'TR_BIASED', '偏袒', '按亲疏而非准则作判断，使裁决失去一致性。', '#be123c', 'BAD', 0, -1, -2, -2, 0, 330
    UNION ALL SELECT 'TR_APATHETIC', '冷漠', '对他人处境缺乏回应，只保留最低限度的交流。', '#475569', 'BAD', -1, -2, 0, -1, -1, 340
    UNION ALL SELECT 'TR_FANATIC', '狂热', '把单一信念推向极端，拒绝任何妥协与修正。', '#b91c1c', 'BAD', 3, -2, 2, -2, -1, 350
    UNION ALL SELECT 'TR_SUSPICIOUS', '多疑', '习惯从善意行为中寻找隐藏动机，难以建立稳定合作。', '#7c3aed', 'BAD', 0, -2, -1, -1, 0, 360
    UNION ALL SELECT 'TR_STUBBORN', '固执', '一旦形成看法便拒绝新证据，即使计划失效也不改弦更张。', '#a16207', 'BAD', 0, -1, 1, -2, 0, 370
    UNION ALL SELECT 'TR_WASTEFUL', '挥霍', '无视存量与代价地消耗资源，常使后续计划失去支撑。', '#c2410c', 'BAD', 0, -1, -2, 0, -2, 380
    UNION ALL SELECT 'TR_TREACHEROUS', '背信', '为眼前利益背弃承诺与盟约，使合作关系难以维系。', '#991b1b', 'BAD', 2, -2, -2, 0, 0, 390
    UNION ALL SELECT 'TR_VAIN', '虚荣', '过度在意他人评价，决策常服务于表面声望。', '#db2777', 'BAD', 0, -1, -1, -1, 0, 400
    UNION ALL SELECT 'TR_RADICAL', '激进', '主张迅速推翻既有秩序，低估过渡阶段的代价。', '#e11d48', 'BAD', 3, -1, -2, -1, 0, 410
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM t_character_trait WHERE code = seed.code);

-- 互斥关系：按成对代码双向建立，已包含则跳过。
-- 拆成两组，保证每组内同一特质只出现一次，避免一条 UPDATE 对同一行多次匹配时漏配。
UPDATE t_character_trait a
JOIN (
    SELECT 'TR_RESILIENT' AS ca, 'TR_COWARD' AS cb UNION ALL
    SELECT 'TR_JUST', 'TR_BIASED' UNION ALL
    SELECT 'TR_HONEST', 'TR_DECEITFUL' UNION ALL
    SELECT 'TR_DILIGENT', 'TR_LAZY' UNION ALL
    SELECT 'TR_HUMBLE', 'TR_ARROGANT' UNION ALL
    SELECT 'TR_FORESIGHT', 'TR_RECKLESS' UNION ALL
    SELECT 'TR_TEMPERATE', 'TR_FANATIC' UNION ALL
    SELECT 'TR_EMPATHIC', 'TR_CRULEL' UNION ALL
    SELECT 'TR_TRUSTING', 'TR_SUSPICIOUS' UNION ALL
    SELECT 'TR_CURIOUS', 'TR_STUBBORN' UNION ALL
    SELECT 'TR_SECRETIVE', 'TR_FRANK' UNION ALL
    SELECT 'TR_NOSTALGIC', 'TR_RADICAL' UNION ALL
    SELECT 'TR_LOYAL', 'TR_TREACHEROUS'
) p ON a.code = p.ca OR a.code = p.cb
JOIN t_character_trait b ON b.code = CASE WHEN a.code = p.ca THEN p.cb ELSE p.ca END
SET a.conflict_ids = JSON_ARRAY_APPEND(COALESCE(a.conflict_ids, '[]'), '$', b.id)
WHERE a.id <> b.id
  AND NOT JSON_CONTAINS(COALESCE(a.conflict_ids, '[]'), CAST(b.id AS CHAR));

UPDATE t_character_trait a
JOIN (
    SELECT 'TR_HUMBLE' AS ca, 'TR_VAIN' AS cb UNION ALL
    SELECT 'TR_TEMPERATE', 'TR_WASTEFUL' UNION ALL
    SELECT 'TR_EMPATHIC', 'TR_APATHETIC' UNION ALL
    SELECT 'TR_TRUSTING', 'TR_TREACHEROUS' UNION ALL
    SELECT 'TR_PRAGMATIC', 'TR_STUBBORN'
) p ON a.code = p.ca OR a.code = p.cb
JOIN t_character_trait b ON b.code = CASE WHEN a.code = p.ca THEN p.cb ELSE p.ca END
SET a.conflict_ids = JSON_ARRAY_APPEND(COALESCE(a.conflict_ids, '[]'), '$', b.id)
WHERE a.id <> b.id
  AND NOT JSON_CONTAINS(COALESCE(a.conflict_ids, '[]'), CAST(b.id AS CHAR));

-- 核对
SELECT kind, COUNT(*) AS total FROM t_character_trait GROUP BY kind;
SELECT COUNT(*) AS with_conflicts FROM t_character_trait
WHERE conflict_ids IS NOT NULL AND conflict_ids <> '[]' AND conflict_ids <> 'null';
