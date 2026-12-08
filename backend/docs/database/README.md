# 数据库脚本说明

所有脚本位于 `backend/src/main/resources/db/`，目标库 `fantasy_world`（utf8mb4 / utf8mb4_unicode_ci）。本机 MySQL 路径：`C:/dev/mysql-8.0.29-winx64/bin/mysql`，root 密码 `root`。

## 脚本清单与执行场景

| 脚本 | 用途 | 新库是否执行 |
|---|---|---|
| `init.sql` | 建库；建 `t_faction`（含政体引用列）与 `t_polity_node`；写入 4 个示例阵营 + 20 个政体节点 | ✅ 必须 |
| `tech_tree_migration.sql` | 建 `t_tech_node` 与 `t_faction_tech`；写入 16 个示例科技 | ✅ 必须 |
| `tech_tree_branch_migration.sql` | 建 `t_tech_tree` 标签卡表、给 `t_tech_node` 加 `tree_id` 并回填默认卡，预置「战争」「探索」两张空卡（幂等） | ✅ 必须（须在 `tech_tree_migration.sql` 之后） |
| `ideology_tech_tree_migration.sql` | 删除基础科技旧节点及研发引用，按社会理念建 20 张标签卡与四层 DAG（每卡 10 节点，卡名为短名） | ✅ 必须（须在 `tech_tree_branch_migration.sql` 之后） |
| `tech_tree_ideology_branch_migration.sql` | 原地升级 20 张卡的 200 个种子节点：无科技组前缀的具体科技名、纯理念主干 + 混合理念分支、四种 4 层 DAG 拓扑（保留节点 ID 与研发引用，幂等） | ✅ 必须（须在 `ideology_tech_tree_migration.sql` 之后） |
| `value_migration.sql` | 建 `t_value_axis`、`t_value_option`、`t_faction_value`；写入 10 套通用轴与 50 档尺度 | ✅ 必须 |
| `polity_migration.sql` | 给政体模块上线前的老库补 3 个引用列 + 补建政体表与节点 | ❌ 仅老库升级 |
| `race_migration.sql` | 建种族 / 特性 / 关联 / 互斥四表；写入 5 种族与 8 项生理特性 | ✅ 必须 |
| `race_right_migration.sql` | 建种族权利 / 档位 / 阵营种族 / 阵营种族权利四表与解锁链种子 | ✅ 必须 |
| `culture_migration.sql` | 建文化 / 价值选择 / 习俗 / 引用四表、3 条文化轴；迁移旧特性类型为 6 类生理类型 | ✅ 必须 |
| `custom_library_migration.sql` | 建 `t_culture_custom_link` 引用表，旧习俗按标题去重为全局库并移除 `culture_id`（幂等） | ✅ 必须（须在 `culture_migration.sql` 之后） |
| `custom_library_seed_migration.sql` | 按标题判重补入 30 条通用习俗（礼仪 / 婚俗 / 丧葬 / 节庆 / 膳食 / 服饰各 5 条），不自动加入文化引用（幂等） | ✅ 必须（须在 `custom_library_migration.sql` 之后） |
| `culture_gaia_seed_migration.sql` | 按盖亚世界行省 / 定居点导入 10 个主文化、17 个亚文化、24 条地图风物习俗及文化-习俗引用（名称 / 标题判重，幂等且不覆盖已有编辑） | ✅ 必须（须在 `custom_library_seed_migration.sql` 与 `culture_ethos_migration.sql` 之后） |
| `culture_sub_migration.sql` | 给文化表补 `parent_id` 与索引（幂等）；写入一条示例亚文化 | ✅ 必须（须在 `culture_migration.sql` 之后） |
| `culture_ethos_migration.sql` | 给 `t_culture` 补 `ethos` 精神特质编码列（幂等，NULL 表示未选择） | ✅ 必须（须在 `culture_migration.sql` 之后） |
| `value_axis_culture_migration.sql` | `t_value_axis.faction_id` 更名 `culture_id`、`FACTION` 改 `CULTURE`（幂等）；补一条文化特有轴示例 | ✅ 必须（须在 `culture_migration.sql` 之后） |
| `faction_culture_migration.sql` | 给 `t_faction` 补 `official_culture_id` 与索引（幂等加列，历史兼容字段） | ✅ 必须（须在 `init.sql` 之后） |
| `faction_culture_attitude_migration.sql` | 给 `t_culture_reference` 补 `attitude` 阵营态度列、回填旧官方文化、归一规模为 MAIN/PARTIAL（幂等） | ✅ 必须（须在 `culture_migration.sql` 之后） |
| `faction_culture_ratio_migration.sql` | 给 `t_culture_reference` 补 `ratio` 占比列（合计 100），把 `reference_level` 改为按占比派生（幂等回填） | ✅ 必须（须在 `culture_migration.sql` 之后） |
| `faith_migration.sql` | 建立信仰 / 派系组织库 / 关联 / 价值选择四表，给价值观轴补 `faith_id`、阵营补 `official_faith_id`，写入示例信仰与派系组织（幂等） | ✅ 必须（须在 `value_migration.sql` 之后） |
| `faith_advanced_migration.sql` | 删除狂热度列、信仰加 `parent_id` 支持分支，建信仰经典表与阵营信仰引用表，历史官方信仰迁移为国教（幂等） | ✅ 必须（须在 `faith_migration.sql` 之后） |
| `faith_classic_library_migration.sql` | 建信仰-经典引用表，旧经典按著作名去重为全局经典库并删除 `faith_id`（幂等） | ✅ 必须（须在 `faith_advanced_migration.sql` 之后） |
| `faith_deity_removal_migration.sql` | 删除已下线的神祇表 `t_faith_deity`（幂等 DROP），基础脚本不再建表 | ✅ 必须（须在 `faith_migration.sql` 之后） |
| `faith_ideal_library_migration.sql` | 建全局理念库 `t_faith_ideal` 与经典-理念关联 `t_faith_classic_ideal`，写入 50 条理念与按经典标题匹配的初始关联（幂等） | ✅ 必须（须在 `faith_classic_library_migration.sql` 之后） |
| `faith_ideal_effect_migration.sql` | 给理念加五项社会理念增减（每项 -5~5、合计 0）并写入初始值，最终列为 NOT NULL（幂等，不覆盖已有编辑） | ✅ 必须（须在 `faith_ideal_library_migration.sql` 之后） |
| `faith_sect_migration.sql` | 建 `t_faith_sect`；为派系组织引用 / 价值选择 / 阵营引用补 `sect_id` 并改唯一键；每信仰建默认派系，旧分支信仰转派系，信仰特有轴挂回所属信仰（幂等） | ✅ 必须（须在 `faith_ideal_effect_migration.sql` 之后） |
| `faith_sect_classic_migration.sql` | 建 `t_faith_sect_classic_link`（派系认可经典）；首次执行按所属信仰经典回填，重复执行不覆盖派系独立编辑（幂等） | ✅ 必须（须在 `faith_sect_migration.sql` 之后） |
| `faith_organization_category_migration.sql` | 把派系组织 `category` 从历史八个子分类收敛为 GOAL / ORGANIZATION / RITUAL / LIFESTYLE 四类，按原分类与顺序重排 `sort_order`（幂等） | ✅ 必须（须在 `faith_sect_migration.sql` 之后） |
| `faith_doctrine_group_migration.sql` | 建 `t_faith_doctrine_group`、给 `t_faith_doctrine` 加 `group_id`，历史选项归入默认分组（生活方式 → 婚姻制度等），形成三级结构（幂等） | ✅ 必须（须在 `faith_organization_category_migration.sql` 之后） |
| `faith_sect_relation_migration.sql` | 建 `t_faith_sect_relation`（派系关系）：分歧度总分与信仰/经典/价值观三项拆分、外交态度、备注，唯一键 `(sect_a_id, sect_b_id)`（幂等）；基础脚本已包含异典、组织分歧与正统修正列 | ✅ 必须（须在 `faith_sect_migration.sql` 之后） |
| `faith_sect_external_classic_migration.sql` | 给旧库补 `divergence_external` 列（异典分歧：同信仰内独占的非本信仰经典，最高 70），幂等加列 | ✅ 必须（老库升级用，须在 `faith_sect_relation_migration.sql` 之后） |
| `faith_sect_doctrine_divergence_migration.sql` | 给旧库补 `divergence_doctrine` 列（派系组织选项差异，Jaccard 距离最高 10），幂等加列 | ✅ 必须（老库升级用，须在 `faith_sect_relation_migration.sql` 之后） |
| `faith_sect_seed_migration.sql` | 为三个示例信仰各补 3 个立场不同的派系，并配置认可经典、派系组织与价值观（按业务 code / 经典标题引用，幂等且复跑不覆盖已有编辑） | ✅ 必须（须在 `faith_sect_relation_migration.sql` 之后） |
| `faith_sect_orthodoxy_migration.sql` | 给 `t_faith_sect` 加 `is_orthodox`，给关系表加 `divergence_base / orthodox_modifier`；历史主派系默认设为正统，已有正统的信仰不覆盖（幂等） | ✅ 必须（须在 `faith_sect_relation_migration.sql` 之后） |
| `era_migration.sql` | 给科技节点 / 价值观轴 / 政体节点 / 种族权利档位补 `era`、`req_tech_ids` 与五项 `min_*` 列，存量归入部落时代并清理越界下限（幂等） | ✅ 必须（须在 `tech_tree_migration.sql`、`value_migration.sql`、`polity_migration.sql`、`race_right_migration.sql` 之后） |
| `tech_era_by_level_migration.sql` | 按 DAG 层级重设 200 个科技节点的时代：1/2/3 层为部落/城邦/帝国，第 4 层按科技树序号在工业与界域间交替（各树有差异），幂等 | ✅ 必须（须在 `era_migration.sql` 之后） |
| `tech_realm_level5_migration.sql` | 将界域科技下沉至 DAG 第 5 层：界域节点前置改为本树工业节点；原「全界域」树拆为 2 个工业（第 4 层）+ 2 个界域（第 5 层），最终部落 20 / 城邦 40 / 帝国 60 / 工业 55 / 界域 25（幂等） | ✅ 必须（须在 `tech_era_by_level_migration.sql` 之后） |
| `unit_migration.sql` | 建单位模块五张表：训练操典 / 制造图纸全局库、阵营资源库存、阵营装备库与单位库；写入 6 条操典、6 条图纸与阵营 1 资源库存示例（按名称/键判重，幂等） | ✅ 必须（须在 `era_migration.sql` 之后，资源 code 引用世界地图目录） |
| `unit_library_migration.sql` | 建全局单位库 `t_unit`（单位列表）：时代 / 科技 / 种族加入需求，写入 8 个单位模板种子；给 `t_faction_unit` 加 `source_unit_id` 列（幂等） | ✅ 必须（须在 `unit_migration.sql` 之后） |
| `unlock_requirement_migration.sql` | 给 `t_drill` / `t_blueprint` 加 `unlock_type` + `unlock_node_id`，把旧 `req_tech_ids` 的第一个科技 ID 迁为单节点解锁需求并留空旧列（幂等） | ✅ 必须（须在 `unit_migration.sql` 之后） |
| `equipment_type_migration.sql` | 建装备类型两级树全局库 `t_equipment_type`，写入 4 个装备类型（武器 / 护甲 / 道具 / 能源核心）与 13 个装备类别（单手剑 / 长矛 / 饰品等，根节点按名称、子节点按父节点 + 名称判重，幂等） | ✅ 必须 |
| `unit_tag_migration.sql` | 建单位标签全局库 `t_unit_tag`，写入 12 个通用标签；给 `t_drill` / `t_blueprint` / `t_unit` / `t_faction_unit` 各加 `tag_ids` JSON 列（幂等） | ✅ 必须（须在 `unit_library_migration.sql` 之后） |
| `unit_source_migration.sql` | 给全局单位表 `t_unit` 加 `drill_id` / `blueprint_id`，操典单位关联训练操典、制造单位关联 UNIT 图纸，按种子稳定代码回填已有单位（幂等） | ✅ 必须（须在 `unit_tag_migration.sql` 之后） |
| `drill_equip_category_migration.sql` | 把 `t_drill.weapon_type` / `armor_type` 的历史单值文本转为 JSON 字符串数组（如 `"长柄武器"` → `["长柄武器"]`），供使用武器/护甲类别多选；已转换值与空值跳过，幂等 | ✅ 必须（须在 `unit_migration.sql` 之后） |
| `equip_category_map_migration.sql` | 给 `t_drill` / `t_blueprint` 加 `equip_category_map` JSON 列（装备类型 → 类别名数组），把历史 `weapon_type` / `armor_type` 回填为「武器 / 护甲」两项，图纸初始化为 `{}`；列已存在或映射非空则跳过，幂等 | ✅ 必须（须在 `equipment_type_migration.sql` 与 `drill_equip_category_migration.sql` 之后） |
| `culture_unit_seed_migration.sql` | 为 32 个现有文化各写入 1 条文化特有训练操典与 1 条制造图纸（含 4 张 UNIT 图纸），解锁需求指向对应文化，按稳定 code 判重（幂等） | ✅ 必须（须在文化种子、单位技能、装备类型与资源目录脚本之后） |
| `equipment_enhancement_migration.sql` | 建装备强化全局库 `t_equipment_enhancement`（主要 / 次要强化、适用装备类别、科技 / 文化解锁需求），给 `t_faction_equipment` 加 `primary_enhancement_id` / `secondary_enhancement_ids`，写入 12 项按 code 判重的强化种子（幂等） | ✅ 必须（须在 `equipment_type_migration.sql` 与科技 / 文化种子之后） |
| `unit_rank_migration.sql` | 给 `t_unit` / `t_faction_unit` 加 `unit_rank` 位阶列（核心 / 精英 / 冠军 / 传奇 / 神话），历史数据默认核心，列名避开 `RANK` 保留字（幂等） | ✅ 必须（须在两张单位表建好后） |
| `character_module_migration.sql` | 建角色主表 `t_character`、身份 / 特质 / 职业 / 传奇 / 理念特技 / 野心六类全局库与技能树节点表 `t_character_skill_node`，写入身份 12 / 特质 12 / 职业 6 / 传奇 5 / 特技 8 / 野心 6 / 技能节点 33 / 示例角色 1（按 code 判重，幂等） | ✅ 必须（建议放在种族与职业相关表之后） |
| `character_culture_migration.sql` | 给 `t_character` 增加唯一 `culture_id`，历史角色回填「城邦契约文化」，建立索引并补入 6 位不同文化的角色（按 code 判重，幂等） | ✅ 必须（须在 `character_module_migration.sql` 与文化种子之后） |
| `character_faith_migration.sql` | 给 `t_character` 增加可空 `faith_id`（至多一个信仰，来自 `t_faith`），不回填历史数据，建立 `idx_character_faith` 索引（幂等） | ✅ 必须（须在 `character_culture_migration.sql` 与信仰脚本之后） |
| `character_value_selection_migration.sql` | 给 `t_character` 增加 `value_selections`（JSON 对象「价值观轴ID -> 档位ID」），把 `value_notes` 重命名为 `value_beliefs`（个人信条）并把旧的 JSON 数组文本转为自然语言，未选择的角色初始化为 `{}`（幂等） | ✅ 必须（须在 `character_faith_migration.sql` 之后） |
| `character_skill_pre_level_migration.sql` | 给 `t_character_skill_node` 增加 `pre_level_requirements`（JSON 对象「前置节点ID -> 所需等级」），历史节点初始化为 `{}` 表示全部前置按 Lv1 处理（幂等） | ✅ 必须（须在 `character_module_migration.sql` 之后） |
| `character_identity_effect_migration.sql` | 给 `t_character_identity` 增加五项理念影响列（`-10 ~ 10`，默认 0），种子身份在全零时填入主题化初始值（幂等、不覆盖已编辑身份） | ✅ 必须（须在 `character_module_migration.sql` 之后） |
| `character_goal_progress_migration.sql` | 给 `t_character` 增加 `goal_progress`（每个目标的完成状态 / 次数 / 说明），按旧 `small_goal_completions` / `final_goal_completed` 与当前野心目标顺序迁移历史进度；已有进度不覆盖，并按新规则重算兼容汇总与野心等级（幂等） | ✅ 必须（须在 `character_module_migration.sql` 之后） |
| `character_ambition_renown_migration.sql` | 给野心库目标 JSON 增加 `experience`（小目标 100/150/200/250、终极目标 300，可按序回填且不覆盖已有配置），并按累计声望重算角色 `ambition_level`（100/250/450/700/1000 → 1~5 级，幂等） | ✅ 必须（须在 `character_goal_progress_migration.sql` 之后） |
| `faith_sect_trait_migration.sql` | 建派系美德 / 罪恶关联表 `t_faith_sect_trait`（引用角色特质，按 `VIRTUE` / `VICE` 分类，唯一键防止同一派系重复引用，幂等） | ✅ 必须（须在 `faith_sect_migration.sql` 与 `character_module_migration.sql` 之后） |
| `character_trait_seed_migration.sql` | 按稳定 code 补入 29 个角色特质（正面 10 / 中性 6 / 负面 13），含说明、倾向、五项理念影响与双向互斥；已存在特质不覆盖，互斥已存在则不追加（幂等） | ✅ 必须（须在 `character_module_migration.sql` 之后） |
| `faction_diplomacy_migration.sql` | 建外交姿态 / 态度 / 固定影响 / 影响表 / 阵营外交关系 / 互动库 / 互动记录 / 互动表八表，按 code 幂等写入 8 姿态、6 态度、10 影响、480 个默认影响单元格、10 条外交互动与 480 个默认互动单元格（含对方社会发展度高于 / 低于我方）；给 `t_faction` 加 `diplomacy_stance_id` 并回填默认姿态（幂等） | ✅ 必须（须在 `init.sql` 之后） |
| `alliance_migration.sql` | 建联盟 / 成员 / 目的 / 团结度条目 / 原则库 / 原则选择 / 自定义团结度条目 / 规则八表，按 code 幂等写入 5 项目的、6 项团结度条目与 6 项联盟原则；原则库含 `purpose_codes` 目的限制列（幂等） | ✅ 必须（须在 `init.sql` 与外交脚本之后） |
| `alliance_ideology_purpose_migration.sql` | 给老库补 `t_alliance_ideology.purpose_codes`，首次加列时按六个种子理念回填适用目的，复跑不覆盖用户编辑；空数组表示不限目的（幂等） | ✅ 必须（须在 `alliance_migration.sql` 之后） |
| `alliance_purpose_cohesion_modifier_migration.sql` | 建 `t_alliance_purpose_cohesion_modifier`（目的 → 非自定义团结度条目的百分比，唯一键 `(purpose_id, cohesion_item_code)`），首次执行按内置五项的旧修正折算为百分比，复跑不覆盖用户编辑（幂等） | ✅ 必须（须在 `alliance_migration.sql` 之后） |
| `alliance_purpose_level_effect_migration.sql` | 给 `t_alliance_purpose` 加 `level_effects` 五级社会理念加成 JSON 列，首次按旧规则「等级 × 2 对应理念」回填，复跑不覆盖用户编辑（幂等） | ✅ 必须（须在 `alliance_migration.sql` 之后） |
| `alliance_cohesion_rule_migration.sql` | 给 `t_alliance_cohesion_item` 加 `base_value` 与 `rule_config`，六项非自定义条目首次写入基础值与特有计算规则（文化 / 种族亚系比例、信仰异端、理念最高项、外交态度、时代规模），复跑不覆盖用户编辑（幂等） | ✅ 必须（须在 `alliance_migration.sql` 之后） |
| `alliance_cohesion_base_halved_migration.sql` | 团结度改为条目之和且取消 100 上限后，把仍为旧默认值的六项基础值下调为 30 / 30 / 30 / 35 / 30 / 50；自定义过的基础值不覆盖（幂等） | ✅ 必须（须在 `alliance_cohesion_rule_migration.sql` 之后） |
| `alliance_value_purpose_migration.sql` | 给 `t_value_axis` 增加 `purpose_id` 并支持 `ALLIANCE_PURPOSE` 类别；建 `t_alliance_value_selection`（联盟价值观选择，唯一键 `(alliance_id, axis_id)`）；按五个内置目的幂等写入 5 条目的特有轴与 25 档尺度 | ✅ 必须（须在 `alliance_migration.sql` 与 `value_migration.sql` 之后） |
| `alliance_value_consistency_migration.sql` | 新增第七项非自定义团结度条目「价值观一致性」（基础值 15，偏离 1/2/3/4 档扣 0/0/1/2），并为已有联盟按当前目的补齐所有可用价值观轴的中立选择；已有基础值、规则与选择不覆盖（幂等） | ✅ 必须（须在 `alliance_value_purpose_migration.sql` 之后） |
| `alliance_seed_migration.sql` | 按阵营名幂等写入 4 个示例联盟及 8 条成员关系，目的互不重复；团结度与等级留空由 `/api/alliances/recalculate` 计算（幂等） | ✅ 建议（须在 `alliance_ideology_purpose_migration.sql` 之后） |

新库执行顺序：

```bash
MYSQL=/c/dev/mysql-8.0.29-winx64/bin/mysql
$MYSQL -uroot -proot < backend/src/main/resources/db/init.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/tech_tree_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/tech_tree_branch_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/ideology_tech_tree_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/tech_tree_ideology_branch_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/value_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/race_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/race_right_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/culture_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/custom_library_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/custom_library_seed_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/culture_ethos_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/culture_gaia_seed_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/culture_sub_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/value_axis_culture_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faction_culture_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faction_culture_attitude_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faction_culture_ratio_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_advanced_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_classic_library_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_deity_removal_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_ideal_library_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_ideal_effect_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_sect_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_sect_classic_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_organization_category_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_doctrine_group_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_sect_relation_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_sect_external_classic_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_sect_doctrine_divergence_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_sect_seed_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_sect_orthodoxy_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/era_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/tech_era_by_level_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/tech_realm_level5_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/unit_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/unit_library_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/unlock_requirement_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/equipment_type_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/unit_tag_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/unit_source_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/drill_equip_category_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/equip_category_map_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/crafted_unit_race_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/unit_skill_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/unit_ability_skill_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/culture_unit_seed_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/equipment_enhancement_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/unit_rank_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/character_module_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/character_culture_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/character_faith_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/character_value_selection_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/character_skill_pre_level_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/character_identity_effect_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/character_goal_progress_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/character_ambition_renown_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faith_sect_trait_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/character_trait_seed_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/faction_diplomacy_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/alliance_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/alliance_ideology_purpose_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/alliance_purpose_cohesion_modifier_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/alliance_purpose_level_effect_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/alliance_cohesion_rule_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/alliance_cohesion_base_halved_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/alliance_value_purpose_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/alliance_value_consistency_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/alliance_seed_migration.sql
$MYSQL -uroot -proot --default-character-set=utf8mb4 < backend/src/main/resources/db/calendar_migration.sql
$MYSQL -uroot -proot --default-character-set=utf8mb4 < backend/src/main/resources/db/calendar_type_migration.sql
$MYSQL -uroot -proot --default-character-set=utf8mb4 < backend/src/main/resources/db/calendar_alias_migration.sql
$MYSQL -uroot -proot --default-character-set=utf8mb4 < backend/src/main/resources/db/war_treaty_migration.sql
$MYSQL -uroot -proot --default-character-set=utf8mb4 < backend/src/main/resources/db/war_event_faction_migration.sql
$MYSQL -uroot -proot --default-character-set=utf8mb4 < backend/src/main/resources/db/world_event_migration.sql
```

> ⚠️ `init.sql` 已经包含政体引用列与政体节点表，因此新库**不要**再跑 `polity_migration.sql`（`ALTER TABLE ... ADD COLUMN` 会报重复列）。该脚本是为早期只有阵营表的老库准备的。

## 表关系

```
t_faction (阵营)
   │  organization_form_id / power_system_id / council_system_id
   └──────────────► t_polity_node.type = ORGANIZATION_FORM / POWER_SYSTEM / COUNCIL_SYSTEM

t_faction (阵营)  ──◄── t_faction_tech ──►  t_tech_node (科技节点)
     (faction_id)        (tech_id)

t_faction (阵营)  ──◄── t_faction_value ──► t_value_option (五档尺度之一)
     (faction_id)        (option_id)              │
                                                  └──► t_value_axis (价值观轴)
                        (axis_id) ──────────────────────┘

t_character (角色) ──► t_character_career (职业) ──► t_character_skill_node (CAREER 树)
     │                      └──────────────────────────────────┘
     ├────────────────► t_character_legend (传奇类型) ──► t_character_skill_node (LEGEND 树)
     ├────────────────► t_culture（culture_id，唯一所属文化）
     ├────────────────► t_character_identity / t_character_trait / t_character_perk
     ├────────────────► t_character_ambition（小目标 / 终极目标 / 五级理念影响）
     └────────────────► t_faction（faction_ids JSON 数组，可为空）
```

`t_polity_node.pre_ids` 与 `t_tech_node.pre_ids` 都是 JSON 数组字符串，节点之间通过它构成有向无环图（DAG）；引用完整性由应用层校验，数据库未设外键。

## 表结构速查

### t_faction（阵营）

| 字段 | 类型 | 说明 |
|---|---|---|
| `id` | BIGINT AI | 主键 |
| `name` / `description` | VARCHAR(100) / TEXT | 名称 / 简介 |
| `organization_form` / `power_system` / `council_system` | VARCHAR(500) | 政体文本（兼容旧数据） |
| `*_id`（3 个） | BIGINT | 对应政体节点 ID |
| `destruction` / `fusion` / `order` / `reason` / `nature` | INT | 五项理念字段（历史遗留，不再参与社会发展计算） |
| `created_at` / `updated_at` | DATETIME | 时间戳 |

### t_polity_node（政体节点）

| 字段 | 类型 | 说明 |
|---|---|---|
| `id` | BIGINT AI | 主键 |
| `type` | VARCHAR(32) | 三类之一，有索引 `idx_type` |
| `name` / `description` | VARCHAR(100) / TEXT | 名称 / 说明 |
| `pre_ids` | VARCHAR(500) | 前置 ID 的 JSON 数组 |
| 五项理念 | INT | -10 ~ 10，负数表示逆向倾向 |

### t_tech_tree（科技树标签卡）

| 字段 | 类型 | 说明 |
|---|---|---|
| `id` | BIGINT AI | 主键 |
| `name` | VARCHAR(100) | 标签卡名称，唯一键 `uk_tech_tree_name` |
| `description` / `color` / `sort_order` | TEXT / VARCHAR(32) / INT | 说明、主题色、展示顺序 |

### t_tech_node（科技节点）

| 字段 | 类型 | 说明 |
|---|---|---|
| `id` | BIGINT AI | 主键 |
| `tree_id` | BIGINT | 所属标签卡 ID，索引 `idx_tech_node_tree`；前置科技必须同卡 |
| `name` / `description` / `pre_ids` | — | 名称、说明、前置 JSON 数组 |
| 五项产出 | INT | 各 0~10，合计不限 |
| `min_*` / `max_*`（10 项） | INT NULL | 理念限制；仅 `min_*` 下限生效（0~200，`NULL` 不限），`max_*` 上限列已弃用不再读写 |

### t_faction_tech（阵营-科技关联）

复合主键 `(faction_id, tech_id)`，`created_at` 记录研发时间；`tech_id` 上有索引 `idx_tech`。

### t_value_axis（价值观轴）

| 字段 | 类型 | 说明 |
|---|---|---|
| `code` | VARCHAR(64) | 轴代号，唯一索引 `uk_value_axis_code` |
| `name` / `description` | VARCHAR(100) / TEXT | 轴名称与说明 |
| `category` | VARCHAR(20) | `COMMON` 通用 / `CULTURE` 文化特有 / `FAITH` 信仰特有 / `ALLIANCE_PURPOSE` 联盟目的特有 |
| `culture_id` | BIGINT NULL | 仅文化特有轴使用；该文化是阵营按占比派生的主流文化，或阵营对其态度为「官方文化」时开放 |
| `faith_id` | BIGINT NULL | 仅信仰特有轴使用；阵营将该信仰设为官方信仰时开放 |
| `purpose_id` | BIGINT NULL | 仅联盟目的特有轴使用；只有采用该目的的联盟可选，不向阵营 / 文化 / 派系 / 角色开放 |
| `left_name` / `right_name` | VARCHAR(50) | 两端倾向名称 |
| `sort_order` / `enabled` | INT / TINYINT(1) | 展示顺序与启用状态 |

### t_value_option（价值观尺度）

每轴固定 5 条，`code` 在轴内唯一（`EXTREME_A / MODERATE_A / NEUTRAL / MODERATE_B / EXTREME_B`）；五项理念增减**合计必须为 0**，单项在 `-10 ~ 10`；`sort_order` 取 1-5。

### t_faction_value（阵营-价值观选择）

复合主键 `(faction_id, axis_id)`，`option_id` 记录该轴选中的尺度。每条轴最多一档选择；适用性与完整性由 Service 层校验。

### t_alliance_value_selection（联盟-价值观选择）

唯一键 `(alliance_id, axis_id)`，`option_id` 记录该轴选中的尺度。可选范围为通用轴与联盟已采用目的对应的 `ALLIANCE_PURPOSE` 轴；每条轴最多一档，选择只用于展示，不参与团结度与理念加成计算。联盟目的变更时会清理不再适用的轴选择。

### t_equipment_type（装备类型树）

两级树：`parent_id` 为空表示装备类型（`node_type=TYPE`），非空指向所属类型表示装备类别（`node_type=CATEGORY`）。`name` 在同级内唯一，`sort_order` 控制同级展示顺序；删除装备类型时由 Service 级联删除其下类别。

### t_unit_tag（单位标签）

全局标签库：`code` 唯一，`name` 唯一，`color` 为标签色值，`sort_order` 控制展示顺序。操典 / 单位图纸 / 全局单位 / 阵营单位各自用 `tag_ids`（JSON 数组）引用标签；删除标签时 Service 会清理这四张表的引用。阵营单位的 `inherited_tag_ids` 为查询回填字段（来自操典或单位图纸，不落库）。

### t_character（角色）

| 字段 | 类型 | 说明 |
|---|---|---|
| `unit_rank` | VARCHAR(20) | 五档位阶，接口字段名为 `rank`；列避开 `RANK` 保留字 |
| `race_id` / `culture_id` / `faith_id` / `career_id` / `legend_id` / `ambition_id` | BIGINT | 种族、唯一所属文化（必填）、至多一个信仰（来自 `t_faith`，可空）、唯一职业、传奇及以上可选的传奇类型、唯一野心 |
| `faction_ids` / `identity_ids` / `trait_ids` / `perk_ids` | TEXT | JSON 数组；阵营可为空，身份 / 特质数量不限，特技数量受位阶槽位限制 |
| `career_skills` / `legend_skills` | TEXT | JSON 对象 `nodeId -> level`，前置与最大等级由 Service 校验 |
| `goal_progress` | TEXT | 目标进度 JSON：`ambitionId` + `small`（索引 -> `{completed,count,note}`）+ `final`（同结构） |
| `small_goal_completions` / `final_goal_completed` / `ambition_level` | INT / TINYINT / INT | 兼容汇总字段；保存时由 `goal_progress` 与目标 `experience` 回写，等级 0~5 由累计声望派生 |
| `value_notes` / `appearance` / `title` | TEXT / VARCHAR | 价值观备注、外貌与称号 |
| `value_selections` / `value_beliefs` | TEXT | 价值观选择（JSON 对象「轴ID -> 档位ID」）与个人信条自由文本；原 `value_notes` 已重命名为 `value_beliefs` |

六类角色全局库（身份 / 特质 / 职业 / 传奇 / 理念特技 / 野心）均含 `code` 唯一码、`name` 唯一名、`description`、`color`、`sort_order` 与时间戳；特质另有 `conflict_ids` 与五项 `effect_*`，传奇与特技另有来源限制及五项 `min_*`，野心另有 `small_goals` / `final_goal` / `level_effects`。

`t_character_skill_node` 用 `owner_type=CAREER/LEGEND` + `owner_id` 区分职业树与传奇树，`pre_ids` 为同树前置 JSON 数组，`max_level` 为 1~5，五项 `effect_*` 为每级理念影响。

### 阵营外交

| 表 | 说明 |
|---|---|
| `t_diplomacy_stance` | 外交姿态：`code` 唯一，`factor` 为评价倍率百分比（100 = ×1.0）；种子 8 项，含「和平共处」默认姿态 |
| `t_diplomacy_attitude` | 外交态度：`code` 唯一，`weight` 为影响倍率百分比（可负）；影响表纵轴，可增删改 |
| `t_diplomacy_impact` | 固定外交影响（触发条件）：`code` 唯一，`base_value` 默认增减、`kind` 正负向；影响表横轴，只读。含「对方社会发展度高于我方」(-8) 与「对方社会发展度低于我方」(+8) |
| `t_diplomacy_matrix` | 影响表单元格：唯一键 `(stance_id, attitude_id, impact_id)`，`value` 为 -100~100 的评价增减；默认值由基础值 × 态度倍率 × 姿态倍率生成 |
| `t_faction_diplomacy` | 单向阵营外交关系：唯一键 `(faction_id, target_faction_id)`，`attitude_id` 本方态度、`evaluation` 本方评价、`note` 备注；建立关系时正反向成对写入 |
| `t_diplomacy_action` | 外交互动库：`code` 唯一，`value` 为固定评价增减，`kind` 正负向、`color`、`sort_order` 用于展示；按 code 幂等写入 10 条互动 |
| `t_faction_diplomacy_action` | 单向互动记录：`value` 为发起时从互动表取到的快照，`note` 备注，按 `created_at` 倒序展示；可撤销，索引 `(faction_id, target_faction_id)` |
| `t_diplomacy_action_matrix` | 外交互动表单元格：唯一键 `(stance_id, attitude_id, action_id)`，`value` 为 -100~100 的评价增减；默认值由互动基础值 × 态度倍率 × 姿态倍率生成 |

`t_faction.diplomacy_stance_id` 记录阵营采用的外交姿态，决定评价时读取哪张影响表与互动表；默认指向「和平共处」。删除姿态 / 态度时 Service 同步清理两张表中对应单元格；删除阵营时清理其全部外交关系与互动记录；删除外交关系时同步清理双方之间的互动记录。

## 数据约定

- **保留字**：`order` 是 MySQL 保留字，SQL 中必须写反引号 `` `order` ``；Java 实体用 `@TableField("`order`")` 映射。
- **幂等插入**：各脚本的示例数据都采用 `INSERT ... SELECT ... WHERE NOT EXISTS`，表中已有任意数据时不会重复写入；节点脚本会重置 `AUTO_INCREMENT` 到示例 ID 之后。
- **时间字段**：`created_at` 默认当前时间，`updated_at` 随更新自动刷新（MySQL `ON UPDATE CURRENT_TIMESTAMP`）。
- **无外键**：为方便节点删除时的级联清理，关联关系由 Service 层显式维护（见各业务模块 README 的「删除清理」章节）。
