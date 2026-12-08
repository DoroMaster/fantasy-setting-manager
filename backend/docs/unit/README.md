# 单位与装备模块（后端）

单位分三类：**DRILL 操典单位**（训练操典 + 种族 + 装备派生）、**CRAFTED 制造单位**（单位图纸 + 资源 + 装备 + 解锁需求产出）、**NATIVE 原生单位**（手动录入，突出特有能力）。训练操典、制造图纸、独立单位模板、单位标签、单位技能与装备强化为全局库，在「单位与装备」页面七个子标签下管理（另有装备类型树）；单位库、装备库、资源库存归属阵营，在阵营编辑页对应标签管理。页面上的「单位列表」是前端聚合视图，覆盖全部阵营单位与未被任何阵营导入的独立单位模板，并不对应单张表或单个接口。

训练操典与制造图纸的解锁需求指向**单个节点**：科技节点须研发，组织形态 / 权力制度 / 议政制度节点须阵营采用，文化节点须阵营引用该文化且态度为 `OFFICIAL` 官方文化或 `RECOGNIZED` 认可；可留空表示无限制。对应的科技、政体与文化入口会反显能解锁哪些操典和图纸。`culture_unit_seed_migration.sql` 为 32 个现有文化各补 1 条文化特有训练操典与 1 条制造图纸（其中 4 张为 UNIT 图纸），按稳定 code 判重、可重复执行。

装备强化同样是全局库，分 `PRIMARY` 主要强化（每件装备最多 1 项）与 `SECONDARY` 次要强化（可多选多项）；适用范围从装备类型树第二级「装备类别」多选，解锁需求仅支持科技或文化（参考制造图纸的单节点解锁需求）。阵营在装备库编辑装备时按当前装备类别与阵营解锁状态选择强化，主要强化存 `primary_enhancement_id`，次要强化存 `secondary_enhancement_ids` JSON 数组。

单位另有五档位阶：**核心 / 精英 / 冠军 / 传奇 / 神话**（`CORE` / `ELITE` / `CHAMPION` / `LEGENDARY` / `MYTHIC`），用于表达单位在阵营中的定位与象征高度，不影响单位类型、时代与加入需求。全局单位模板与阵营单位各自保存位阶；新建、操典派生与图纸制造默认核心，从单位列表导入阵营时继承模板位阶，之后可在编辑台单独调整。数据库列名为 `unit_rank`（避开 MySQL 8 的 `RANK` 保留字），Java 实体属性为 `unitRank`（`@TableField("unit_rank")`），通过 `@JsonProperty("rank")` 保持接口字段仍为 `rank`；这样 MyBatis-Plus 生成的列别名为 `unitRank`，不会触发保留字语法错误。

独立单位模板集中定义可导入阵营的单位及其加入需求（`era` 时代 / `req_tech_ids` 科技 / `req_race_ids` 种族，其中种族需求仅用于判断阵营能否加入）。**操典单位必须关联一张训练操典（`drill_id`），制造单位必须关联一张 UNIT 类型图纸（`blueprint_id`），原生单位不保留来源**；切换单位类型时自动清空另一种来源。阵营单位库可从中导入满足全部需求的单位，导入后生成独立的阵营单位记录（`source_unit_id` 记录模板来源，`drill_id` / `blueprint_id` 记录操典/图纸来源），来源标签随关联自动继承。模板一旦被导入，前端单位列表不再重复显示该模板，改由对应阵营单位条目展示，且字段以 `t_faction_unit` 为准。

## 数据表

| 表 | 说明 |
|---|---|
| `t_drill` | 训练操典全局库：`equip_slots` 为「可配置装备类型」JSON 数组（装备类型树 TYPE 节点名），`equip_category_map` 为按所选类型分组的使用类别 JSON 对象（`{"武器":["长矛"],"道具":["工具"]}`，类别名兼容历史自由文本）；`weapon_type` / `armor_type` 为历史兼容列，保存时由映射同步；`skill_ids` 为可用技能 ID 的 JSON 数组，`skills` 为由其同步的历史名称列；`era` 时代，`unlock_type` + `unlock_node_id` 单节点解锁需求（`req_tech_ids` 为历史兼容列，不再使用） |
| `t_blueprint` | 制造图纸全局库：`type=EQUIPMENT` 装备图纸、`type=UNIT` 单位图纸；`resources` JSON 数组 `[{code,name,amount}]` 记录消耗；单位图纸另有 `energy` / `material` / `equip_slots`（可配置装备类型）/ `equip_category_map`（类型→类别映射）/ `skill_ids` / `skills`（固有技能 ID 与名称列）；界面已不展示 `output_category` / `energy` / `material`，后端字段保留兼容历史数据；解锁需求同 `t_drill` |
| `t_faction_resource` | 阵营资源库存，键 `resource_code` 对应世界地图资源目录 code，制造时按图纸扣除 |
| `t_faction_equipment` | 阵营装备库，仅通过图纸制造（`source=BLUEPRINT` 且记 `blueprint_id`）；`source=MANUAL` 仅为历史登记数据，保留可编辑/删除；`primary_enhancement_id` / `secondary_enhancement_ids` 记录所选主要 / 次要强化 |
| `t_unit` | 独立单位模板（供单位列表中的独立条目与阵营导入使用）：`type` 三类，`unit_rank` 记录位阶（实体字段 `rank`），`drill_id` / `blueprint_id` 记录操典/图纸来源，`era` / `req_tech_ids` / `req_race_ids` 为加入需求，`skill_ids` / `skills` 为固有技能 ID 与名称列，`ability_skill_ids` / `abilities` 为特有能力 ID 与名称列 |
| `t_faction_unit` | 阵营单位库，`type` 三类，`unit_rank` 记录位阶（实体字段 `rank`；导入时继承模板位阶，之后可独立编辑），`race_id` / `drill_id` / `blueprint_id` / `source_unit_id` 记录来源（`race_id` 仅操典 / 原生单位可设，制造单位强制为空），`equipment_ids` / `skill_ids` / `skills` / `ability_skill_ids` / `abilities` / `tag_ids` 为 JSON；`inherited_tag_ids` 为查询回填的来源标签 |
| `t_unit_tag` | 单位标签全局库：`code` / `name` 唯一，`color` 色值，`sort_order` 排序，`description` 解释名称含义与内容 |
| `t_unit_skill` | 单位技能全局库：`code` / `name` 唯一，`color` 色值，`sort_order` 排序，`description` 解释名称含义与内容；操典 / 图纸 / 全局单位 / 阵营单位以 `skill_ids` 引用固有技能，全局单位与阵营单位另以 `ability_skill_ids` 引用特有能力 |
| `t_equipment_enhancement` | 装备强化全局库：`enhancement_type` 为 `PRIMARY` / `SECONDARY`，`allowed_categories` 为适用装备类别 JSON 数组，`unlock_type` / `unlock_node_id` 仅支持科技 / 文化单节点解锁，`code` / `name` 唯一，`color` / `sort_order` / `description` 同其他全局库 |

## 业务约束（ServiceImpl）

- 操典 / 图纸名称非空，时代合法，JSON 字段格式校验；解锁需求须「类型 + 节点 ID」成对出现，节点真实存在且类型匹配（`TECH` 科技、`ORGANIZATION_FORM` / `POWER_SYSTEM` / `COUNCIL_SYSTEM` 政体、`CULTURE` 文化）。
- 派生命中：阵营时代 ≥ 操典时代、单节点解锁需求已满足（科技已研发 / 政体已采用 / 文化为官方或认可）、种族属于阵营种族构成（必选）、装备属于阵营装备库，且装备类别须落在操典的可用装备类别内（按 `equip_category_map` 中已配置装备类型的类别汇总，兼容历史 `weapon_type` / `armor_type`；操典未配置任何类别时不允许配备装备）；编辑操典单位时同样按关联操典复核。单位时代继承操典，技能继承操典，名称缺省为「种族名 + 操典名」。
- 制造命中：阵营时代 ≥ 图纸时代、单节点解锁需求已满足（含文化态度判定）、资源库存满足图纸 `resources` 清单（不足整体回滚）；配备装备须属于单位图纸「可配置装备类型 → 使用类别」汇总的可用类别（图纸未配置任何类别时不允许配备装备），编辑制造单位时同样按关联图纸复核；制造单位不设所属种族（忽略旧客户端提交的 `raceId`，编辑时也会清空历史 `race_id`），装备记入装备库，单位记入单位库（型号可自定义）。
- 阵营制造弹窗只列出可用图纸：`GET /api/factions/{id}/available-blueprints?type=` 按时代与单节点解锁需求过滤并返回图纸 ID，制造前仍由 `craftEquipment` / `craftUnit` 再次校验，防止绕过前端限制。
- 删除科技 / 政体节点时自动摘除操典与图纸对该节点的解锁需求，保留内容本身；删除文化时若仍有操典 / 图纸以其为解锁需求则拒绝删除，需先改绑或删除这些内容。
- 原生单位手动录入时校验名称与配备装备归属；阵营单位库界面不再展示或编辑单位自身的时代，派生 / 制造 / 导入时仅从来源继承时代字段用于记录。
- 单位列表校验：操典单位须有有效 `drill_id`，制造单位须有有效且 `type=UNIT` 的 `blueprint_id`，原生单位两个来源字段均清空。
- 阵营单位列表：按位阶由低到高返回（核心 → 精英 → 冠军 → 传奇 → 神话），同位阶保留原 ID 顺序；前端也按同一规则展示，切换类型过滤不改变位阶顺序。
- 单位位阶：保存全局单位与阵营单位时，`rank` 须为 `CORE` / `ELITE` / `CHAMPION` / `LEGENDARY` / `MYTHIC` 之一；留空归一为核心，非法值返回 400。更新时旧客户端未提交 `rank` 保留原值，避免误降级；全局单位导入阵营时继承位阶，派生 / 制造 / 手动新建默认核心并在请求体中接受 `rank`。
- 单位列表导入：阵营时代 ≥ 单位时代、所需科技全部已研发、阵营拥有需求种族之一（满足其一即可，操典/原生单位归属种族取第一个匹配项；制造单位不设归属种族）；同一单位禁止重复导入；模板的操典/图纸来源随导入带入阵营单位。
- 删除操典 / 图纸 / 全局单位时不清空已产出或已导入的单位，只摘除来源 ID（用 `UpdateWrapper` 显式 `SET NULL`，避免 MyBatis-Plus `updateById` 跳过 null 字段）；删除装备时从所有单位的 `equipment_ids` 中移除。
- 单位标签：`tag_ids` 须为 JSON 数组且每个 ID 存在；操典单位固定继承操典标签、制造单位固定继承图纸标签。**修改操典/图纸标签时同步替换所有关联单位的标签**：带该来源的全局单位、直接由该来源派生/制造的阵营单位，以及经 `source_unit_id` 导入这些全局单位的阵营单位；替换只移除旧来源标签并补入新来源标签，单位自有标签保持不变。全局单位切换来源同样替换旧来源标签。来源标签还会由查询时动态回填到 `inherited_tag_ids`（`t_unit` 与 `t_faction_unit` 均有），前端据此将来源标签标为只读继承项；从单位库导入时带入模板标签；删除标签会清理四处引用。

- 单位技能：`skill_ids` 须为 JSON 数组且每个 ID 在 `t_unit_skill` 中存在；保存操典 / 图纸 / 全局单位 / 阵营单位时由 ID 解析出技能名称并同步历史 `skills` 列（旧客户端未提交 `skill_ids` 时保留原 `skills`）。操典 / 图纸派生与制造单位、全局单位导入时随来源带入 `skill_ids`；修改操典 / 图纸技能时同步尚未单独改动的关联单位；改名会同步刷新各处的历史名称列，删除技能会清理四种对象的 `skill_ids` 与 `skills` 引用。全局单位与阵营单位的特有能力同样从技能库选择，保存 `ability_skill_ids` 时同步历史 `abilities` 名称列；派生 / 制造单位清空特有能力，导入全局单位时随模板带入；技能改名 / 删除会同步刷新或清理 `ability_skill_ids` 与 `abilities`。历史纯文本特有能力已迁移为技能引用。

- 装备强化：新建 / 编辑强化时校验名称与 code 唯一、类型须为 `PRIMARY` / `SECONDARY`、`allowed_categories` 须为 JSON 字符串数组且类别名存在于 `t_equipment_type` 的 `CATEGORY` 节点、解锁需求须成对出现且仅支持 `TECH` / `CULTURE`。阵营编辑装备时，主要强化须为 `PRIMARY` 单值，次要强化须为 `SECONDARY` 且去重；两类强化都必须 `allowed_categories` 包含当前装备类别、且阵营已满足解锁需求（科技已研发 / 文化为官方或认可），否则 400。`GET /api/factions/{id}/available-enhancements?category=` 返回当前可用强化 ID，保存时后端二次校验；旧客户端未提交强化字段时保留原值。删除强化会清理装备上的主 / 次引用；删除科技节点会摘除强化的科技解锁需求；删除文化时若仍有强化以其为解锁需求则拒绝删除；装备类别删除 / 改名会同步清理或更新强化适用范围。

## REST 接口

统一返回体 `{ code, message, data }`；业务校验失败返回 HTTP 400，message 为中文原因。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET/POST | `/api/drills` | 操典列表 / 新建 |
| GET/PUT/DELETE | `/api/drills/{id}` | 操典详情 / 更新 / 删除 |
| GET/POST | `/api/blueprints?type=` | 图纸列表（可按 type 过滤）/ 新建 |
| GET/PUT/DELETE | `/api/blueprints/{id}` | 图纸详情 / 更新 / 删除 |
| GET/POST | `/api/units` | 单位列表 / 新建全局单位 |
| GET/PUT/DELETE | `/api/units/{id}` | 单位详情 / 更新 / 删除 |
| GET | `/api/factions/{id}/available-blueprints?type=` | 当前阵营已解锁且时代达标的图纸 ID（`type=EQUIPMENT` / `UNIT`） |
| GET | `/api/factions/{id}/available-enhancements?category=` | 当前阵营已满足科技 / 文化解锁需求的装备强化 ID（可按装备类别过滤） |
| GET/PUT | `/api/factions/{id}/resources` | 阵营资源库存读取 / 整体保存 |
| GET | `/api/factions/{id}/equipments` | 装备库列表（仅图纸制造产出） |
| POST | `/api/factions/{id}/equipments` | 兼容旧客户端的手动新建入口，固定返回 400 拒绝（装备只能由图纸制造） |
| PUT/DELETE | `/api/factions/{id}/equipments/{eid}` | 装备更新 / 删除 |
| POST | `/api/factions/{id}/equipments/craft` | 按装备图纸制造装备 |
| GET/POST | `/api/factions/{id}/units` | 单位库列表 / 手动新建 |
| PUT/DELETE | `/api/factions/{id}/units/{uid}` | 单位更新 / 删除 |
| POST | `/api/factions/{id}/units/derive` | 操典派生单位 |
| POST | `/api/factions/{id}/units/craft` | 单位图纸制造单位 |
| POST | `/api/factions/{id}/units/import` | 从全局单位列表导入（body `{unitId}`） |
| GET | `/api/unlock-references` | 按解锁需求节点汇总可解锁的操典、图纸与装备强化（供科技 / 政体 / 文化入口反显） |
| GET | `/api/cultures/{id}/unlock-content` | 查询以该文化为解锁需求的操典、图纸与装备强化（文化编辑页维护入口） |
| POST | `/api/cultures/{id}/unlock-content/copy` | 亚文化从主文化复制操典、图纸与装备强化，复制件解锁需求指向该亚文化 |
| GET/POST | `/api/unit-skills` | 单位技能列表 / 新建 |
| GET/PUT/DELETE | `/api/unit-skills/{id}` | 单位技能详情 / 更新 / 删除 |
| GET/POST | `/api/equipment-enhancements` | 装备强化列表 / 新建 |
| GET/PUT/DELETE | `/api/equipment-enhancements/{id}` | 装备强化详情 / 更新 / 删除 |

## 关键源码

- `common/UnlockType.java` 定义五类解锁节点（装备强化仅用 `TECH` / `CULTURE`），`common/UnitRank.java` 定义五档单位位阶与名称 / 颜色；实体 `entity/Drill.java`、`Blueprint.java`、`Unit.java`、`FactionResource.java`、`FactionEquipment.java`、`FactionUnit.java`、`EquipmentEnhancement.java`
- `service/UnitLibraryService` / `impl/UnitLibraryServiceImpl`（全局库含单位列表与解锁反查）、`service/FactionUnitService` / `impl/FactionUnitServiceImpl`（阵营业务含导入校验、单节点解锁校验与继承标签回填）、`service/UnitTagService` / `impl/UnitTagServiceImpl`（单位标签库与引用清理）、`service/UnitSkillService` / `impl/UnitSkillServiceImpl`（单位技能库、名称同步与引用清理）、`service/EquipmentEnhancementService` / `impl/EquipmentEnhancementServiceImpl`（装备强化库、适用类别与解锁校验、阵营引用清理）
- `controller/UnitLibraryController.java`、`FactionUnitController.java`；DTO `dto/UnitImportRequest.java`、`dto/UnlockReference.java`
- 迁移脚本 `db/unit_migration.sql`（幂等，含 6 操典 / 6 图纸种子与阵营 1 资源库存）、`db/unit_library_migration.sql`（幂等，含 8 个单位模板种子与 `source_unit_id` 列）、`db/unlock_requirement_migration.sql`（幂等加列与旧科技 ID 迁移）、`db/unit_tag_migration.sql`（幂等建单位标签库并给四类单位对象加 `tag_ids`）、`db/unit_source_migration.sql`（幂等给 `t_unit` 加 `drill_id` / `blueprint_id` 并按稳定代码回填种子来源）、`db/drill_equip_category_migration.sql`（幂等把操典 `weapon_type` / `armor_type` 的历史单值转为 JSON 数组，供多选使用）、`db/equip_category_map_migration.sql`（幂等给操典/图纸加 `equip_category_map`，把历史武器/护甲类别回填为「类型 → 类别数组」映射）、`db/unit_skill_migration.sql`（幂等建单位技能库并给四类单位对象加 `skill_ids`）、`db/unit_ability_skill_migration.sql`（幂等给全局/阵营单位加 `ability_skill_ids`，补入历史特有能力技能并回填）、`db/equipment_enhancement_migration.sql`（幂等建装备强化库、给阵营装备加主 / 次强化列并写入 12 项强化种子）、`db/unit_rank_migration.sql`（幂等给两张单位表加 `unit_rank` 并回填核心）

前端说明见 [../../frontend/docs/unit/README.md](../../frontend/docs/unit/README.md)。
