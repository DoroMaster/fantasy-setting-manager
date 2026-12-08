# 奇幻设定管理器（Fantasy Setting Manager）

一个用于管理原创奇幻世界设定的本地 Web 应用：阵营档案、政体演化图谱（DAG）、科技树（DAG）与价值观体系四位一体。前端 Vue 3，后端 Spring Boot，数据落 MySQL。

> 当前状态：阵营管理 / 种族 / 社会发展 / 阵营联盟 / 历法 / 事件 / 角色 / 地图 / 全局配置九个顶层模块已可用；社会发展内含政体、科技树、价值观、文化、信仰、单位与装备、建筑七个标签页；地图模块含「世界地图」与「定居点地图」两个子模块。全局配置提供九项业务规则参数与「启用社会理念」双模式开关。

## 技术栈

| 层 | 技术 | 版本 |
|---|---|---|
| 前端 | Vue 3 + Vite | 3.4 / 5.2 |
| UI | Element Plus（暗色主题）+ Vue Flow + dagre | 2.7 / 1.48 / 3.1 |
| HTTP | axios | 1.6 |
| 后端 | Spring Boot + MyBatis-Plus | 3.2.5 / 3.5.7 |
| 数据库 | MySQL | 8.0 |
| 运行环境 | JDK 17 / Maven 3.9 / Node 22 | — |

## 目录结构

```
fantasy-setting-manager/
├── README.md                 # 本文件：项目总览与快速开始
├── backend/                  # Spring Boot 后端 → backend/README.md
│   ├── pom.xml
│   ├── docs/                 # 后端模块文档
│   │   ├── faction/         # 阵营模块 README
│   │   ├── polity/          # 政体模块 README
│   │   ├── tech/            # 科技树模块 README
│   │   ├── value/           # 价值观模块 README
│   │   ├── race/            # 种族模块 README
│   │   └── database/        # 数据库脚本 README
│   └── src/main/
│       ├── java/com/fantasy/world/
│       │   ├── common/       # 统一返回体、异常处理、类型枚举
│       │   ├── config/       # 跨域配置
│       │   ├── controller/   # REST 接口
│       │   ├── entity/       # 数据库实体
│       │   ├── mapper/       # MyBatis-Plus Mapper
│       │   ├── service/      # 业务逻辑（含 impl/）
│       │   └── FantasySettingApplication.java
│       └── resources/
│           ├── application.yml
│           └── db/           # 建库与迁移脚本
└── frontend/                 # Vue 3 前端 → frontend/README.md
    ├── vite.config.js
    ├── index.html
    ├── docs/                 # 前端模块文档（faction / polity / tech / value / race / world-map / autosave / shared）
    └── src/
        ├── api/              # 请求封装与各模块 API
        ├── components/       # 政体 DAG 与科技 DAG 选择弹窗
        ├── styles/           # 全局主题样式
        ├── utils/            # 配色法典、科技树/价值观/地图几何计算、统一自动保存
        ├── views/            # 六个页面
        ├── App.vue           # 顶部导航
        └── main.js           # 应用入口
```

## 快速开始

### 1. 数据库准备

本机 MySQL 的 root 密码已重置为 `root`（原密码 `123456` 已失效）。依次执行：

```bash
MYSQL=/c/dev/mysql-8.0.29-winx64/bin/mysql
$MYSQL -uroot -proot < backend/src/main/resources/db/init.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/tech_tree_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/tech_tree_branch_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/value_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/race_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/race_gender_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/portrait_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/race_right_migration.sql
$MYSQL -uroot -proot < backend/src/main/resources/db/culture_migration.sql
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
```

`init.sql` 已包含阵营表（含政体引用列）、政体节点表与 20 个示例节点、4 个示例阵营；`tech_tree_migration.sql` 补上科技表与 16 个示例科技；`tech_tree_branch_migration.sql` 建科技树标签卡表 `t_tech_tree`、给节点加 `tree_id`，历史节点归入默认「基础科技」并预置「战争」「探索」两张空卡（每张卡一张独立 DAG）；`ideology_tech_tree_migration.sql` 删除基础科技下 16 个旧节点及阵营研发引用，按社会理念新建 20 张科技组卡（卡名为短名如「征伐」「共生」，单一理念各 2 组、两两组合各 1 组），每组生成深度 4 的 DAG（10 节点，产出合计 2 点，幂等且不覆盖已有编辑）；`tech_tree_ideology_branch_migration.sql` 再把这 200 个种子节点原地升级为无科技组前缀的具体科技名与「纯理念主干 + 混合理念分支」结构（保留节点 ID 与研发引用，四种拓扑轮换，幂等）；`value_migration.sql` 补上价值观轴/尺度/选择三张表与 10 套通用轴、50 档尺度；`race_migration.sql` 补上种族/种族特性/种族-特性关联/互斥四张表与 5 个示例种族（含 2 个亚种）、8 项特性；`race_gender_migration.sql` 给种族表补 `gender_limit` 性别限制列（BOTH 男女两性 / MALE_ONLY 只有男性 / FEMALE_ONLY 只有女性 / HERMAPHRODITE 双性别 / NONE 无性别，默认 BOTH，幂等加列）；`portrait_migration.sql` 建立角色形象模块三表 `t_portrait_template` / `t_portrait_part` / `t_character_portrait`、给 `t_race` 加 `portrait_template_id`，并把角色性别历史写法归一为 `MALE` / `FEMALE` / `UNDEFINED`（幂等）；`race_right_migration.sql` 补上种族权利/档位/阵营种族/阵营种族权利四张表与公民权解锁链示例（公民权→奴隶解锁奴役类型、→不可接触者解锁净化方式）；`culture_migration.sql` 补上文化/文化价值选择/习俗/引用关系四张表、3 条文化专用价值轴与示例文化，并把旧种族特性类型迁移为 6 类生理类型；`culture_sub_migration.sql` 为文化表增加 `parent_id`，支持主文化 / 亚文化树形层级（幂等加列，并补一条示例亚文化）；`custom_library_migration.sql` 把文化独占的习俗升级为全局习俗库 `t_culture_custom` 与文化引用表 `t_culture_custom_link`（按标题去重，多个文化共享同一条习俗，幂等）；`custom_library_seed_migration.sql` 按标题判重补入 30 条通用习俗（礼仪 / 婚俗 / 丧葬 / 节庆 / 膳食 / 服饰各 5 条，不自动加入文化引用，幂等）；`culture_gaia_seed_migration.sql` 依据盖亚世界行省与定居点按名称 / 标题判重导入 10 个主文化、17 个亚文化与 24 条地图风物习俗，并为每个种子文化配置习俗引用（幂等，不覆盖已有编辑）；`culture_ethos_migration.sql` 给文化表补 `ethos` 精神特质编码列（十五种选项：五项单项 + 五项相邻两两组合 + 五项跨位组合，每种文化至多选一，幂等）；`value_axis_culture_migration.sql` 把价值观轴的「阵营特有」改为「文化特有」（`faction_id` → `culture_id`、`FACTION` → `CULTURE`，并按主流文化判定开放），补一条示例文化特有轴；`faction_culture_migration.sql` 给阵营表补 `official_culture_id`（历史字段，仅为兼容旧库保留）；`faction_culture_attitude_migration.sql` 给文化引用表补 `attitude` 阵营态度列（官方文化 / 认可 / 容忍 / 反对），把旧 `official_culture_id` 回填到态度列；`faction_culture_ratio_migration.sql` 给文化引用表补 `ratio` 占比列（同一阵营合计必须为 100%），并把 `reference_level` 改为按占比与父子层级派生：主文化与亚文化合计超过 50% 时为主流文化，单个亚文化超过 50% 时以该亚文化为主流文化；`faith_migration.sql` 建立信仰模块四张表（信仰 / 派系组织库 / 信仰-派系组织关联 / 信仰价值观），给价值观轴补 `faith_id` 支持信仰特有轴、给阵营补 `official_faith_id` 官方信仰，并写入 3 个示例信仰、27 条 CK3 风格派系组织与 2 条信仰特有价值观轴；`faith_advanced_migration.sql` 删除狂热度列、为信仰增加 `parent_id` 支持分支复制、新建信仰经典表与阵营信仰引用表（占比 + 态度），并把历史 `official_faith_id` 迁移为国教记录；`faith_classic_library_migration.sql` 把按信仰独占的经典去重为全局经典库，新建信仰-经典引用表，使多个信仰可引用同一部经典；`faith_deity_removal_migration.sql` 删除已下线的神祇数据表 `t_faith_deity`（幂等 DROP）；`faith_ideal_library_migration.sql` 新建全局信仰理念库 `t_faith_ideal` 与经典-理念关联表 `t_faith_classic_ideal`，写入 50 条理念及按经典标题匹配的初始关联，使一部经典可包含多个理念、同一理念也可被多部经典引用；`faith_ideal_effect_migration.sql` 给理念增加五项社会理念增减（每项 -5~5、合计 0）并写入初始值，经典会叠加所含理念的影响展示在信仰经典卡片上；`faith_sect_migration.sql` 把信仰与派系拆成两种对象，建 `t_faith_sect` 并把派系组织、价值观与阵营引用迁移到派系；`faith_sect_classic_migration.sql` 建 `t_faith_sect_classic_link` 派系认可经典表，首次执行按所属信仰的经典清单回填，派系可独立增删且可添加信仰未收录的经典；`faith_organization_category_migration.sql` 把派系组织分类统一为派系目标 / 组织方式 / 礼仪戒律 / 生活方式四类，历史条目映射并保留组内顺序；`faith_doctrine_group_migration.sql` 新增派系组织分组表并给选项加 `group_id`，形成大类 → 分组（如婚姻制度）→ 选项（如一夫一妻）三级结构，分组与选项均可增删改；`faith_sect_relation_migration.sql` 新建 `t_faith_sect_relation` 派系关系表，记录分歧度总分与信仰/经典/价值观拆分、外交态度及备注；`faith_sect_external_classic_migration.sql` 为旧库补 `divergence_external` 异典分歧列（同信仰内独占的非本信仰经典，首部 50、每增一部 +10、最高 70）；`faith_sect_doctrine_divergence_migration.sql` 补 `divergence_doctrine` 组织分歧列（派系组织选项差异，Jaccard 距离最高 10）；`faith_sect_seed_migration.sql` 为三个示例信仰各补 3 个立场不同的派系并配置各自的经典 / 组织 / 价值观；`faith_sect_orthodoxy_migration.sql` 给派系加 `is_orthodox`（单信仰唯一正统）、给关系表加 `divergence_base / orthodox_modifier`（正统六种外交态度的全局修正：结盟 −40% / 友好 −30% / 容忍 −25% / 冷漠 0% / 敌对 +15% / 异端 +25%），历史主派系默认设为正统；基础迁移脚本也已同步移除神祇与狂热度相关建表/种子语句；`unit_migration.sql` 建训练操典 / 制造图纸 / 阵营资源 / 装备 / 单位五表，`unit_library_migration.sql` 建全局单位列表并加来源列，`unlock_requirement_migration.sql` 给操典与图纸加 `unlock_type` + `unlock_node_id` 单节点解锁需求，旧科技数组的首个 ID 幂等迁入；`equipment_type_migration.sql` 建装备类型两级树全局库 `t_equipment_type`，写入 4 个装备类型（武器 / 护甲 / 道具 / 能源核心）与 13 个装备类别（单手剑 / 长矛 / 饰品等，按父节点 + 名称判重，幂等）；`unit_tag_migration.sql` 建单位标签全局库 `t_unit_tag`（12 个通用标签种子），给操典 / 单位图纸 / 全局单位 / 阵营单位各加 `tag_ids` JSON 列（幂等）；`unit_source_migration.sql` 给全局单位表 `t_unit` 加 `drill_id` / `blueprint_id` 来源列，操典单位关联训练操典、制造单位关联 UNIT 图纸，按种子稳定代码回填已有单位（幂等）；`drill_equip_category_migration.sql` 把操典 `weapon_type` / `armor_type` 的历史单值文本转为 JSON 数组，供使用武器/护甲类别多选（幂等）；`equip_category_map_migration.sql` 给操典与单位图纸加 `equip_category_map`，把历史武器/护甲类别回填为「装备类型 → 类别数组」映射（幂等）；`crafted_unit_race_migration.sql` 清空制造单位的历史 `race_id`（幂等）；`unit_skill_migration.sql` 建单位技能全局库并给操典 / 图纸 / 全局单位 / 阵营单位加 `skill_ids` 列（幂等，16 个技能种子）。各脚本的插入均做了「无数据时才写入」处理，重复执行不会覆盖已有数据。

`faith_sect_trait_migration.sql` 建立信仰派系的「美德与罪恶」关联表 `t_faith_sect_trait`，每条记录引用一个角色特质并标记 `VIRTUE` / `VICE`，按派系限制两类各最多 7 项且同一特质不可同时归入两类。`character_trait_seed_migration.sql` 在角色模块 12 个初始特质之外再补入 29 个（正面 10 / 中性 6 / 负面 13），按稳定 code 判重，互斥关系双向写入且不重复追加。

`faction_diplomacy_migration.sql` 同时建立外交互动库 `t_diplomacy_action`、单向互动记录表 `t_faction_diplomacy_action` 与外交互动表 `t_diplomacy_action_matrix`，幂等写入 10 条互动（宣称友谊 / 宣称宿敌 / 保障独立 / 派遣使者 / 外交羞辱 / 改善关系 / 损害关系 / 签订贸易协定 / 文化交流 / 宗教谴责）与 480 个默认互动单元格。发起互动时按当前姿态与目标态度查表取增减值并写成快照，未手调时默认按「互动基础值 × 态度倍率 × 姿态倍率」计算；互动可逐条撤销，删除关系或阵营时自动清理。

> `polity_migration.sql` 是**历史升级脚本**，只给政体模块上线前的老库补列/补表使用。新库**不要**再执行它，否则会因重复列报错。详见 [数据库脚本说明](backend/docs/database/README.md)。

### 2. 启动后端（端口 8080）

```bash
cd backend
mvn -DskipTests clean package
java -jar target/fantasy-setting-backend-0.0.1-SNAPSHOT.jar
```

接口基地址：`http://localhost:8080/api`。

### 3. 启动前端（端口 5173）

```bash
cd frontend
npm install
npm run dev
```

打开 <http://localhost:5173/>。Vite 已把 `/api` 代理到 8080，前端无需关心后端地址。

## 功能模块

| 导航 | 页面 | 说明 | 模块文档 |
|---|---|---|---|
| 阵营管理 | `FactionView.vue` | 阵营列表、基础设定（基本信息 + 政体 + 社会发展只读展示）、文化归属（百分比分配合计 100%，主流按占比派生，官方文化按态度指定）、信仰构成（百分比分配合计 100%，主流派系按占比与所属信仰派生，国教派系按态度指定）、价值观、科技研发、种族构成（主体/次要种族占比饼图、种族权利与预设次要种族权利）、外交（姿态配置、双向关系、影响表与互动表、全阵营外交星图、单方面评价与可撤销的外交互动）、联盟（已加入联盟及其目的/等级/团结度/理念加成，加成计入社会发展） | [前端](frontend/docs/faction/README.md) · [后端](backend/docs/faction/README.md) |
| 种族 | `RaceView.vue` | 种族（含亚种）管理与种族特性管理；可设性别限制（男女两性/只有男性/只有女性/双性别/无性别），并可绑定可复用的角色形象模板（含头部与身体服饰贴片，亚种未绑定时继承主种族）；特性仅描述生理事实，产生五大社会理念、互斥与亚种约束校验 | [前端](frontend/docs/race/README.md) · [后端](backend/docs/race/README.md) |
| 社会发展 | `SocialDevelopmentView.vue` 内嵌 `PolityView.vue` / `TechTreeView.vue` / `ValueView.vue` / `CultureView.vue` / `FaithView.vue` / `UnitView.vue` / `BuildingView.vue` | 七个标签页：**政体**（三条 DAG 演化路线与种族权利）、**科技树**（多标签卡 DAG）、**价值观**（价值观轴与五档尺度）、**文化**（主 / 亚文化树、价值尺度、习俗与解锁内容）、**信仰**（信仰 / 派系树、经典、教义与派系关系）、**单位与装备**（单位、操典、图纸、装备类型 / 标签 / 技能 / 强化）、**建筑**（建筑全局库，七类解锁条件取「且」关系）；五项有效理念由政体、科技与价值观共同决定 | [政体前端](frontend/docs/polity/README.md) · [科技前端](frontend/docs/tech/README.md) · [价值前端](frontend/docs/value/README.md) · [文化前端](frontend/docs/culture/README.md) · [信仰前端](frontend/docs/faith/README.md) · [单位前端](frontend/docs/unit/README.md) |
| 阵营联盟 | `AllianceView.vue` | 单阵营发起、多阵营加入的联盟组织：联盟目的库可维护五项目的（军事同盟 / 商贸联合 / 神圣契约 / 研究合作 / 至高秩序）及自定义目的，目的可多选，同一阵营不可加入重复目的联盟；「团结度管理」子页可管理七项非自定义条目的基础值与特有计算规则（文化 / 种族多样性与亚系比例、信仰派系与异端、理念最高项成对增减、外交态度影响、成员时代规模、价值观偏离档位扣分）；每项目的可配置七项团结度条目的百分比影响，多目的时每项只取首个目的在该条目的修正作为增长基准并按目的数量衰减，后续目的只展示百分比、不抬高任何单项条目，管理页展示每项基础分、各目的修正、首个目的基准、衰减比例与调整后分值；七项团结度条目按成员文化 / 信仰 / 种族 / 理念 / 外交互信 / 规模 / 价值观偏离及目的修正计算并求和，再叠加自定义条目增减（等级门槛仍为 40 / 60 / 75 / 90）；每项目的的 1~5 级五项社会理念加成可在目的库自由编辑，按联盟当前等级逐目的累加给全体成员；2 级起可配置联盟原则（每级 1 个、最多 4 个、每项 5 级文字效果、可限定适用联盟目的），联盟管理编辑页在联盟原则下方默认中立地选择联盟价值观（通用轴与联盟目的特有轴，一条轴一档，作为价值观一致性条目的基准参与团结度计算），加入联盟的成员阵营也会在阵营页获得对应目的的特有价值观轴，并维护纯文字联盟规则 | [前端](frontend/docs/faction/README.md) · [后端](backend/docs/faction/README.md) |
| 事件 | `WarView.vue` | 统一管理战争、合约与通用事件：战争含名称、参战方（阵营/联盟）、背景、重大事件年表、结果、影响；合约含名称、主体、内容、签订与撕毁时间；通用事件可添加参与者（阵营/联盟/角色），时间关联历法年月日并按绝对年份排序。阵营、联盟、角色均有「事件」标签页按时间轴展示，联盟成员共享所属联盟的战史 | [前端](frontend/docs/war/README.md) · [后端](backend/docs/war/README.md) |
| 历法 | `CalendarView.vue` | 历法管理与关系时间轴：**历法管理**子页维护多套历法（名称 / 代号 / 历法类型（太阳历 / 月亮历 / 日月合历 / 星历 / 星月合历）/ 说明 / 纪元名称 / 元年偏移 / 每年月数 / 每月天数 / 月份别称 / 年份别称模式与循环 / 轴标识色 / 排序 / 启用），新建即落库、改动自动保存；**历法时间轴**子页在一条统一绝对年份轴上按元年偏移画出各历法的先后关系，可拖动观测年份实时换算为每套历法的对应年份与别称，并附换算对照表 | [前端](frontend/docs/calendar/README.md) · [后端](backend/docs/calendar/README.md) |
| 文化（社会发展子标签） | `CultureView.vue` | 社群意识形态：主文化 / 亚文化树、基础设定、价值尺度、五项理念汇总、习俗（全局习俗库引用）、引用阵营，以及以该文化为解锁需求的操典、图纸与装备强化（亚文化可从主文化复制）；独立于种族 | [前端](frontend/docs/culture/README.md) · [后端](backend/docs/culture/README.md) |
| 信仰（社会发展子标签） | `FaithView.vue` | 参考 CK3 宗教：信仰树（父节点为信仰、子节点为派系，创建派系时复制所选派系的内容）、信仰基础设定（类型 / 起源 / 圣徽）、信仰经典（全局经典库多选，多个信仰共享同一著作，经典可包含多个理念）、信仰理念库（按类型分组的全局理念，每项产生合计 0 点的五项社会理念，经典可多选引用并展示叠加影响）；派系默认认可信仰经典，可独立增删并添加信仰未收录的经典，另持有**大类 → 分组 → 选项**三级派系组织（如生活方式 → 婚姻制度 → 一夫一妻，分组与选项均可增删改）与价值观；派系支持正统标记（单信仰唯一），正统派系对同信仰派系的六种外交态度会对这些派系与其他同信仰派系的分歧度产生全局百分比修正；派系关系支持分歧度（信仰 / 经典 / 异典 / 组织 / 价值观加权 0~100 + 正统修正）与外交关系（结盟 / 友好 / 容忍 / 冷漠 / 敌对 / 异端，同信仰且分歧 ≥ 50 才可标异端、正统可直认）；阵营可配置多派系与态度 | [前端](frontend/docs/faith/README.md) · [后端](backend/docs/faith/README.md) |
| 单位与装备（社会发展子标签） | `UnitView.vue` | 七个子标签：单位列表、训练操典、制造图纸、装备类型树、单位标签、技能与装备强化。单位列表为「全部阵营单位 + 未被导入的独立单位」的统一视图，阵营单位条目复用阵营单位库编辑器并以阵营库数据为准；操典 / 单位图纸 / 单位均可多选单位标签与单位技能，单位与阵营单位的特有能力也从技能库选择；操典单位固定继承操典标签、制造单位固定继承单位图纸标签；操典与图纸的解锁需求支持科技 / 政体 / 文化（文化需阵营官方或认可）；阵营页「单位库」按操典派生 / 图纸制造 / 原生录入 / 从单位库导入管理三类单位，「装备库」维护资源库存与装备编辑/删除，装备仅可由图纸制造，并可按解锁情况与装备类别选择主要强化（1 项）/ 次要强化（多项） | [前端](frontend/docs/unit/README.md) · [后端](backend/docs/unit/README.md) |
| 装备类型（单位与装备子标签） | `UnitView.vue` 内嵌 `EquipmentTypeView.vue` | 两级树形全局库：父节点为装备类型（武器 / 护甲 / 道具 / 能源核心），子节点为装备类别（单手剑 / 长矛 / 饰品等）；树形展开/折叠、搜索、同级排序、节点增删改与说明编辑，删除类型时级联删除其类别 | [前端](frontend/docs/equipment-type/README.md) · [后端](backend/docs/equipment-type/README.md) |
| 单位标签（单位与装备子标签） | `UnitView.vue` 内嵌 `UnitTagView.vue` | 全局标签库（步兵 / 骑兵 / 远程 / 法术 / 轻甲 / 重甲 / 界域等 12 个种子），支持名称、色值、排序与说明编辑；操典 / 单位图纸 / 单位多选引用，删除标签时清理四处引用 | [前端](frontend/docs/unit-tag/README.md) · [后端](backend/docs/unit-tag/README.md) |
| 技能（单位与装备子标签） | `UnitView.vue` 内嵌 `UnitSkillView.vue` | 全局技能库（冲锋 / 骑射 / 盾墙 / 施法 / 号令等 18 个种子，含历史特有能力「野外生存 / 林间隐蔽」），支持名称、稳定代码、色值、排序与说明编辑；训练操典、单位图纸、全局单位与阵营单位的固有技能均从技能库卡片多选，全局单位与阵营单位的特有能力同样从技能库卡片选择；改名与删除会同步清理各处引用 | [前端](frontend/docs/unit/README.md) · [后端](backend/docs/unit/README.md) |
| 装备强化（单位与装备子标签） | `UnitView.vue` 内嵌 `EquipmentEnhancementView.vue` | 全局强化库（12 项种子）：主要强化每件装备最多 1 项、次要强化可多项；适用范围从装备类型树的装备类别多选，解锁需求仅支持科技或文化；阵营装备库编辑时按当前装备类别与解锁状态选择强化 | [前端](frontend/docs/unit/README.md) · [后端](backend/docs/unit/README.md) |
| 角色 | `CharacterView.vue` | 八个子标签：角色列表、传奇类型、职业、理念特技、身份、特质、野心、角色形象。角色性别为 `MALE/FEMALE/UNDEFINED` 枚举；「角色形象」页签按种族绑定模板选择 PNG 头部与身体服饰贴片，Canvas 实时预览并只保存部件 ID（不生成图片文件），部件按种族性别限制过滤。角色拥有五档位阶、唯一所属文化、多阵营归属、多选身份 / 特质、单项职业 / 野心 / 传奇类型与按位阶开放的理念特技槽位；职业与传奇类型各带一棵可加点的 DAG 技能树，价值观在「归属」区块通过弹窗按三组选择；特质 / 特技 / 技能加点 / 价值观 / 野心等级共同汇总五项社会理念；互斥特质、传奇限制、理念下限与技能前置均在服务端校验 | [前端](frontend/docs/character/README.md) · [后端](backend/docs/character/README.md) |
| 地图 → 世界地图 | `MapView.vue`（子模块壳） / `WorldMapView.vue` | 六边形网格世界设计器：地块 = 1 地形 + 0/1 地貌 + 多资源，行省编辑（编组、着色、边界与统计）与定居点编辑（村庄 / 乡镇 / 城市 / 城市群，多地块），定居点列表每项可一键跳转到定居点地图布置建筑，Canvas 离屏缓存与笔刷批量保存；内置 180×94 盖亚世界 | [前端](frontend/docs/world-map/README.md) · [后端](backend/docs/world-map/README.md) · [方案](docs/world-map/README.md) |
| 统一交互 | `utils/autosave.js` | 新建即落库拿 ID；失焦 / 选中即保存、校验拦截与失败回滚 | [文档](frontend/docs/autosave/README.md) |
| 时代体系 | `Era.java` / `utils/eras.js` | 部落 → 城邦 → 帝国 → 工业 → 界域；科技 / 价值观 / 政体 / 种族权利均接入时代门槛 | [前端](frontend/docs/era/README.md) · [后端](backend/docs/era/README.md) |

## 核心概念

- **五大社会理念**：毁灭（赤红）、融合（墨黑）、秩序（纯白）、理性（湛蓝）、自然（苍翠）。配色法典统一定义在 `frontend/src/utils/ideologies.js`，黑色/白色附带光晕以适配暗色主题。
- **时代体系**：世界按部落 → 城邦 → 帝国 → 工业 → 界域五个时代递进，社会发展度每 20 点晋升一级：0~20 部落 / 21~40 城邦 / 41~60 帝国 / 61~80 工业 / 81 以上界域，对应社会发展度下限 0 / 21 / 41 / 61 / 81；阵营当前时代由社会发展度（五项有效理念合计）推导，并在编辑页「社会发展」栏显示。科技节点研发时阵营时代须不低于节点时代（节点选择下限按单项独立设置，合计不限）；价值观轴、政体节点与种族权利档位均可设时代限制（政体与种族权利另可设所需科技与理念下限），选择时统一校验。目录由后端 `/api/eras` 下发，详见 [前端](frontend/docs/era/README.md) · [后端](backend/docs/era/README.md)。
- **政体贡献 vs 有效理念**：阵营引用的三个政体节点（组织形态 / 权力制度 / 议政制度）各自的五项理念值累加，构成「政体贡献」；科技产出与价值观增减继续叠加，得到「有效理念」。社会发展度 = 五项有效理念之和 = 政体贡献 + 科技产出 + 价值观增减。阵营页的社会发展区块为**只读展示**，用五维雷达图呈现五项有效理念；理念调整通过政体节点、科技研发与价值观选择完成。表中原有的五项基础理念字段为历史遗留，保留兼容但不再参与计算。
- **历法体系**：所有历法共用一条「绝对年份」时间轴（正整数为公元后，负数为公元前）；每套历法以 `epoch_offset` 记录自身第 1 年落在绝对轴上的位置，偏移越小代表元年越早。换算：历法年份 = 绝对年份 − 偏移 + 1，绝对年份 = 偏移 + 历法年份 − 1（前后端同构，前端 `utils/calendars.js`、后端 `CalendarServiceImpl`）。时间轴子页据此把各历法元年画在同一横轴上、直观呈现先后关系，并可输入任一观测绝对年份实时读出各历法对应年份（含纪元名称），内置公历 / 精灵历 / 矮人历 / 龙裔历 / 星辉历五套示例。历法分五种类型：太阳历 / 月亮历 / 日月合历 / 星历 / 星月合历；停用的历法不进入时间轴；历法名称与代号唯一。**别称**随历法直接配置：月份可逐月命名（霜月、雾月等），年份可用六十甲子 / 十二地支预设或自定义循环（按 `(年份-1) mod 长度` 循环，纪元前同样适用），别称只影响展示、不参与换算。
- **事件**：战争与合约的参与方为阵营或联盟；通用事件的参与者可为阵营、联盟或角色。背景 / 事件 / 内容 / 签订撕毁 / 事件发生时间都关联某套历法的年月日，查询时按该历法偏移换算为绝对年份统一排序。战争年表可记录起因、重大战役、其他阵营加入或退出、战争结束等事件；合约可记录签订与撕毁。阵营时间轴包含其直接参与及所属联盟参与的全部内容（联盟成员共享同一份战史），角色时间轴展示其参与的事件，联盟成员另可设置关联历法的加入时间。
- **单位体系**：单位分操典单位（训练操典 + 种族 + 装备派生）、制造单位（单位图纸 + 资源 + 装备 + 解锁需求产出，型号可调，无所属种族）、原生单位（手动录入、突出特有能力）。阵营装备库的装备仅能通过装备图纸消耗阵营资源制造，不再提供手动新建入口（历史登记数据保留可编辑/删除）；操典单位在单位库与编辑区显示关联操典，其配备装备只能是操典「使用X类别」允许的阵营装备；制造单位显示关联图纸，其配备装备同样只能取单位图纸可用类别内的阵营装备。训练操典记录武器/护甲框架与技能，制造图纸分装备图纸（消耗资源产出装备到阵营装备库）与单位图纸（框架 + 资源产出单位）；两者均可配置单节点解锁需求：科技节点需研发，组织形态 / 权力制度 / 议政制度节点需阵营采用，文化节点需阵营引用且态度为官方或认可，留空表示不限，并在社会发展的科技树 / 政体标签与阵营管理页的科技树节点卡片及文化编辑页反显可解锁内容；阵营制造弹窗仅列出当前阵营已满足时代与解锁需求的图纸。阵营时代须不低于内容时代，制造按图纸资源清单扣除阵营资源库存（不足整体回滚）。单位列表是统一视图，覆盖所有阵营单位库单位与未被任何阵营导入的独立单位；阵营单位条目直接复用阵营单位库编辑器并以阵营库数据为准，独立单位条目继续维护全局模板及时代 / 科技 / 种族加入需求，阵营单位库可导入满足需求的独立单位。装备强化为全局库，分主要强化（每件装备最多 1 项）与次要强化（可多项），适用装备类别从装备类型树第二级多选，解锁需求仅支持科技或文化；阵营在装备库编辑装备时只能选择适用于当前装备类别且已解锁的强化，强化参与科技树 / 文化入口反显，删除强化会清理装备引用。单位另设核心 → 精英 → 冠军 → 传奇 → 神话五档位阶，全局单位模板与阵营单位各自保存；新建 / 派生 / 制造默认核心，从单位列表导入时继承模板位阶，之后可单独调整，并在单位列表卡片上以对应色标显示。
- **单位标签**：作为「单位与装备」页的第五个标签。`t_unit_tag` 保存全局标签（名称 / 色值 / 排序 / 说明），训练操典、单位图纸与单位各自可多选标签；操典单位固定拥有操典的标签，制造单位固定拥有图纸的标签，继承项由后端按来源动态回填，前端只读展示且不可手动移除；删除标签会清理操典 / 图纸 / 全局单位 / 阵营单位上的所有引用。
- **装备类型树**：作为「单位与装备」页的第四个标签，与单位列表 / 训练操典 / 制造图纸并列。装备类型与装备类别统一存放于 `t_equipment_type`，采用两层结构：顶层为装备类型（武器 / 护甲 / 道具 / 能源核心），其下为装备类别（单手剑 / 长矛 / 饰品等）。同级名称唯一，类别必须隶属于一个类型；列表支持展开/折叠与搜索，删除类型时级联删除其类别。
- **政体 DAG**：一张 `t_polity_node` 表用 `type` 区分三类节点，`pre_ids` 存 JSON 数组构成边。节点理念值可为 `-10 ~ 10`，负数表示逆向倾向；后端校验无环。
- **科技 DAG**：按标签卡分成多张独立画布，每个节点的五项产出各为 0~10 点、合计不限（种子节点仍为合计 2），前置科技必须同卡，可设置每项理念的选择下限（0~200，留空不限；不设上限）。研发时按拓扑序检查前置与下限，政体贡献 + 全卡已选科技产出参与判断。存量 200 个节点按层级对应五个时代：第 1 层部落 / 第 2 层城邦 / 第 3 层帝国 / 第 4 层工业 / 第 5 层界域，界域节点位于工业节点之后。
- **价值观轴**：每条轴有极端 A / 一般 A / 中立 / 一般 B / 极端 B 五档，每档名称统一为四字成语（如「穷兵黩武 / 先发制人 / 按兵不动 / 以逸待劳 / 固若金汤」），说明包含成语释义与强弱方向；每档五项理念增减合计恒为 0，价值观参与构成五项有效理念，只重新分配倾向。内置 10 套通用轴，并支持绑定文化创建「文化特有轴」——当阵营把该文化设为主流文化或官方文化时，这条轴才对该阵营开放；阵营逐轴选择一档尺度、点击即保存。
- **种族与亚种**：种族拥有名称、描述与多项特性；`parent_id` 指向主种族即成为亚种。创建或更新亚种时**必须保留至少一个主种族的特性**，主种族关系禁止成环，有亚种的主种族禁止删除。特性分环境适应 / 身体耐受 / 行动机能 / 认知机能 / 生理异能 / 魔力亲和六类，均为生理层事实，各自产生五大社会理念增减（`-10 ~ 10`，可正可负，不强制合计为 0）；特性互斥双向维护，同一种族不可同时拥有互斥特性；删除作为亚种「最后一项主种族特性」的特性会被阻止。当前种族特性仅作设定管理，尚未计入阵营社会发展度计算。
- **文化**：文化是独立的社群意识形态模块，不属于种族。每个文化可配置名称、载体规模、核心信条、流传地域、通用价值尺度选择（五档、每档五项增减合计为 0）、一项精神特质（十五选一：好战 / 包容 / 守序 / 求知 / 顺应，狂热 / 礼法 / 清明 / 和谐 / 野性，铁律 / 会通 / 循常 / 锐断 / 共生）、从全局习俗库引用的习俗（礼仪 / 婚俗 / 丧葬 / 节庆 / 膳食 / 服饰等，多个文化共享同一条）和引用它的阵营；同一文化可被不同种族的阵营共同采用，种族特性不再表达文化或社会习得内容。文化可建立**亚文化**（可多级），新建时继承主文化的价值尺度、精神特质与习俗作为起点，之后独立编辑；列表以树形展开/折叠，可改挂主文化，有下级亚文化的文化不能直接删除。阵营编辑页的「文化」标签用百分比分配文化构成（合计必须为 100%），主流文化按占比派生：某文化与其亚文化合计超过 50% 即为主流，单个亚文化超过 50% 则以该亚文化为主流；官方文化通过「阵营态度」单独指定且最多一个。主流与官方文化的特有轴加入该阵营，归属变更后失效的轴选择会自动清除。
- **种族权利**：在社会发展的「政体」标签中新增第四个标签「种族权利」，每项权利含多个档位（如公民权的完整公民权 / 居留权 / 奴隶 / 不可接触者）。档位可配置「解锁的种族权利」——选中「奴隶」后才可选「奴役类型」，选中「不可接触者」后才可选「净化方式」；解锁关系禁止自解锁与成环，删除权利时自动摘除其他档位对它的引用。
- **阵营种族构成**：每个阵营设一个主体种族与若干次要种族，各自配置人口占比（无需凑满 100%，但主体 + 次要之和不得超过 100，其余计为「其他种族」），页面用饼图展示；主体 / 各次要种族 / 预设次要种族分别配置种族权利。「预设次要种族权利」（`race_id=0`）是未加入次要种族列表的其他种族默认采用的权利，服务端按解锁链校验每个种族的权利选择合法性。
- **统一创建与自动保存**：各编辑页共用 `frontend/src/utils/autosave.js`——点击「新建」立即创建实体并拿到真实 ID，之后文本框失焦即保存、选择型控件（下拉、开关、滑块、数字框、DAG 节点、价值观档位）选中即保存；校验不通过时保留草稿并提示，后端失败时回滚。详见 [统一自动保存机制](frontend/docs/autosave/README.md)。
- **角色体系**：角色独立于阵营与单位，位阶复用核心 → 精英 → 冠军 → 传奇 → 神话五档。每个角色必须且只能属于一个文化（`culture_id`），文化删除前须先改绑角色；信仰至多一个（`faith_id`），信仰删除前须先改绑角色。角色可属于多个阵营或不属于任何阵营，身份与特质数量不限（互斥特质不能共存），职业与野心各只能选择一个，传奇类型仅传奇及以上可选，理念特技按位阶开放 0/1/2/3/4 个槽位。职业技能树与传奇技能树均以 `pre_ids` 构成 DAG，加点等级受节点最大等级与前置节点约束；野心分五级（默默无闻 / 初露锋芒 / 声名渐起 / 名扬四海 / 无远弗届），小目标每完成一次升一级，终极目标完成直达五级。价值观通过弹窗按「通用 / 所属文化特色 / 所属信仰特色」三组选择，一条轴一档，落库为 `value_selections`；文化与信仰的尺度选择会限制可选档位。角色社会理念 = 职业技能加点 + 传奇技能加点 + 价值观选择 + 特质 + 理念特技 + 当前野心等级影响，前端实时预览、后端最终计算并校验传奇 / 特技限制。
- **世界地图**：六边形网格设计器，是项目唯一的世界地图模块（原三图层 SVG 地图已删除）。世界由 180×94 = 16,920 个尖顶六边形地块组成（odd-r 偏移坐标）；每格拥有 1 种地形（初始 13 类，原海洋已拆分为海岸 / 深海 / 海沟 / 洋中脊）、0/1 种与地形匹配的地貌、多种与地形匹配的资源。兼容矩阵由后端目录表 `t_hex_catalog` 单点定义（`hex-catalog.json` 仅作首次初始化种子），前端笔刷预过滤、后端批量接口强制校验；页面「目录管理」可新增、编辑与删除地形 / 地貌 / 资源（代码与地图槽位稳定且不复用；兼容地形收窄或删除时自动清理历史地块；地形删除需指定替换地形，资源上限 31 种）；地貌可配地图符号、地貌与资源可单独隐藏，画布顶部也可临时开关标记；目录管理列表以等距立体模型（山脉、火山、海岸、森林、晶簇、古堡、传送门等）替代原有平面图标，预览总览见 `frontend/docs/world-map/catalog-model-preview.png`。渲染采用 Canvas 离屏缓存 + 局部重绘，顶栏可切换 2D 平面六边形与 3D 等距地形模型两种风格（3D 按地形代码缓存模型精灵逐格贴图，不影响笔刷与缩放）；笔刷停止后 250ms 批量提交（单次 ≤300 格）。内置盖亚世界，可按种子重新生成；生成栏支持一键随机种子，并可勾选「自动划省」「自动生成定居点」按新地形重建编组；底层六边形实现细节不体现在对外命名中。顶层模块名为「地图」，其下另有「定居点地图」子模块：每个定居点一张独立**六边形**地图（尖顶 + odd-r，与世界地图同口径），在世界地图地形基础上，世界地图上该定居点占用的每一个 hex 都展开为一个**六环同心六边形（半径 6，中心 1 + 6 圈 = 127 个本地子格）**，通过 det=+127 的**保向**轴向线性变换（世界六方向一致旋转约 27.5°、不镜像）把世界 hex 映射为本地块中心，相邻世界格的六环块恰好无缝拼接且相邻关系与世界地图一致；每个子格继承所属世界地块的地形底色、地貌符号与河流边掩码 `river_edges`（地貌符号铺满继承该地貌的所有子格，可用画布顶部「地貌」开关隐藏；蓝色河流线仍每世界格块中心绘制一次，方向随保向变换旋转、与世界地图方位一致，格块间沿六边形外轮廓描粗边界；画布顶部「河流」开关可临时隐藏）。世界地图占格后来变化时可用「从世界地图同步」重建，建筑占格按精确子格坐标（world_col/world_row/sub_q/sub_r）保留；世界地图尚未给该定居点画格子时回退为按规模生成的默认网格（同样每格六环 127）。旧版 6×6 方格地图在首次进入时自动升级为六环（形状不变、旧建筑占格映射到对应格块）。在地图上可直接用笔刷编辑地形与地貌（地貌按目录兼容矩阵校验，切换地形会清除不兼容地貌）；从建筑全局库挑选建筑在六边形子格上布置，也可创建仅存于本图的自定义建筑（名称/颜色/符号），支持一格一建筑（占用格再次放置会提示是否替换）及放置/擦除/选择/地形/地貌/区划六种模式；区划参照世界地图行省，可创建/编辑/删除并用笔刷划入或移出格子，画布叠加半透明着色与「深色+金色」边界，顶部开关可临时隐藏；建筑名称集中在画布「已用建筑」图例，不在地图符号旁重复显示；并可按需查看建筑对某阵营的解锁状态（仅提示不强制）。
- **行省编辑**：若干地块可编入同一行省统一管理，一个地块至多属于一个行省；**陆地与海洋地形均可建省，同一行省可陆海混合**（统计拆分 `landTiles / oceanTiles`）。行省拥有名称、类型、颜色、所属阵营与统计（不设首府地块，标签按成员几何中心绘制），不改变地块地形/地貌/资源，也不参与社会发展计算。画布按「地形底色 → 行省半透明着色与边界 → 标签 → 地貌/资源 → 悬浮/选中」顺序绘制，成员变更只更新归属列不覆盖地块属性。盖亚世界现有 65 个行省（47 陆省 + 18 海省，其中 42 个陆省含海岸格），生成脚本 `tools/generate_gaia_provinces.py` 与 `tools/generate_gaia_ocean_provinces.py`。
- **定居点编辑**：按规模分为村庄、乡镇、城市、城市群四级，一个定居点可占多格地块；与行省归属相互独立。定居点拥有名称、代号、规模、颜色、所属阵营与统计，不改变地块地形/地貌/资源。画布用不同分级图标（村庄小屋 / 乡镇烟囱屋舍 / 城市城堡 / 城市群三塔，列表与地图一致）与半透明着色区分，多格定居点另绘「深色 + 自身颜色」边界线勾勒范围，标签落在成员几何中心；行省与定居点名称带碰撞避让（定居点优先占位，行省标签改选省内空位，实在无位则暂隐），两类标签样式也明显区分；成员变更只更新 `settlement_id`，不覆盖地块属性。盖亚世界已按行省与地形导入 120 个定居点（生成脚本 `tools/generate_gaia_settlements.py`，方案 `tools/gaia_settlement_plan.json`）。

## REST 接口一览

| 模块 | 方法与路径 | 说明 |
|---|---|---|
| 阵营 | `GET/POST /api/factions` | 列表 / 新建 |
| 阵营 | `GET/PUT/DELETE /api/factions/{id}` | 详情 / 更新 / 删除 |
| 阵营 | `PUT /api/factions/{id}/techs` | 设置已研发科技（含前置与限制校验） |
| 阵营 | `PUT /api/factions/{id}/values` | 按轴设置价值观选择（`{"optionIds":[1]}`，只替换该轴；空数组清空） |
| 阵营文化 | `GET/PUT /api/factions/{id}/cultures` | 文化占比（合计 100%，主流自动派生）与官方文化态度配置，保存时清理失效的价值观选择 |
| 阵营信仰 | `GET/PUT /api/factions/{id}/faiths` | 查询 / 保存信仰构成（`{"faiths":[{"sectId":1,"ratio":100,"attitude":"STATE"}]}`），主流派系与国教派系影响可用轴 |
| 价值观 | `GET /api/value/axes`、`GET /api/value/axes/available?factionId=1` | 全部轴 / 某阵营可用轴（通用 + 主流 / 官方文化与主流 / 国教派系所属信仰的特有轴，取并集） |
| 价值观 | `GET/POST /api/value/axes`、`PUT/DELETE /api/value/axes/{id}` | 轴 CRUD |
| 价值观 | `PUT /api/value/axes/{axisId}/options/{optionId}` | 更新一档尺度 |
| 历法 | `GET/POST /api/calendars`、`GET/PUT/DELETE /api/calendars/{id}` | 历法列表 / 新建 / 详情 / 更新 / 删除（名称与代号唯一，含一年天数回填） |
| 历法 | `GET /api/calendars/convert?absoluteYear=0` | 绝对年份换算为各启用历法年份（时间轴用） |
| 历法 | `GET /api/calendars/absolute?calendarId=1&year=1` | 某历法年份换算为绝对年份 |
| 事件 | `GET/POST /api/war/wars`、`GET/PUT/DELETE /api/war/wars/{id}` | 战争 CRUD（含参战方与事件年表） |
| 事件 | `GET/POST /api/war/treaties`、`GET/PUT/DELETE /api/war/treaties/{id}` | 合约 CRUD（含主体与签订/撕毁时间） |
| 事件 | `GET/POST /api/events`、`GET/PUT/DELETE /api/events/{id}` | 通用事件 CRUD（参与者可为阵营/联盟/角色） |
| 事件 | `GET /api/war/timeline?partyType=FACTION&partyId=1` | 某阵营/联盟/角色的统一时间轴（含联盟成员共享） |
| 事件 | `GET /api/war/timeline/global` | 全局时间轴（全部启用的战争/合约/通用事件） |
| 事件 | `PUT /api/war/alliances/{allianceId}/members/{factionId}/join-date` | 设置联盟成员加入时间（关联历法） |
| 政体 | `GET /api/polity/nodes?type=XXX` | 按类型查询节点 |
| 政体 | `GET/POST /api/polity/nodes`、`PUT/DELETE /api/polity/nodes/{id}` | 节点 CRUD |
| 科技树标签卡 | `GET/POST /api/tech/trees`、`GET/PUT/DELETE /api/tech/trees/{id}` | 标签卡 CRUD（删除可迁移节点） |
| 科技 | `GET/POST /api/tech/nodes`、`GET/PUT/DELETE /api/tech/nodes/{id}` | 科技节点 CRUD（`GET` 支持 `treeId` 过滤） |
| 种族 | `GET/POST /api/race`、`GET/PUT/DELETE /api/race/{id}` | 种族 CRUD（含亚种与互斥校验） |
| 种族特性 | `GET/POST /api/race/traits`、`GET/PUT/DELETE /api/race/traits/{id}` | 种族特性 CRUD（互斥双向维护、删除约束保护） |
| 种族权利 | `GET/POST /api/race/rights`、`GET/PUT/DELETE /api/race/rights/{id}` | 种族权利 CRUD |
| 种族权利档位 | `POST /api/race/rights/{rightId}/options`、`PUT/DELETE /api/race/rights/{rightId}/options/{optionId}` | 档位 CRUD（含解锁目标） |
| 阵营种族 | `GET/PUT /api/factions/{id}/races` | 主体/次要种族与占比（总和≤100） |
| 阵营种族权利 | `PUT /api/factions/{id}/race-rights` | 某种族（raceId=0 为预设次要种族）的权利选择，带解锁校验 |
| 文化 | `GET/POST /api/cultures`、`GET/PUT/DELETE /api/cultures/{id}` | 文化列表 / 新建 / 详情 / 更新 / 删除；`POST` 带 `parentId` 时创建亚文化并继承主文化价值与习俗 |
| 文化 | `GET /api/cultures/axes` | 文化可用的通用价值轴（含五档尺度） |
| 文化 | `PUT /api/cultures/{id}/values` | 设置一条价值轴选择（`{"axisId":1,"optionId":2}`，`optionId` 为空表示清除） |
| 文化 | `PUT /api/cultures/{id}/customs`、`PUT /api/cultures/{id}/references` | 重写文化引用的习俗（库 ID 列表）/ 引用阵营列表 |
| 文化解锁内容 | `GET /api/cultures/{id}/unlock-content`、`POST /api/cultures/{id}/unlock-content/copy` | 查询该文化解锁的操典、图纸与装备强化；亚文化从主文化复制内容 |
| 精神特质 | `GET /api/cultures/ethoses`、`PUT /api/cultures/{id}/ethos` | 十五种固定选项（五项单项 + 十项两两组合）/ 设置或清除文化精神特质 |
| 习俗库 | `GET/POST /api/cultures/customs`、`PUT/DELETE /api/cultures/customs/{id}` | 全局习俗条目 CRUD（删除级联清理引用） |
| 信仰 | `GET/POST /api/faiths`、`GET/PUT/DELETE /api/faiths/{id}`、`POST /api/faith-sects/faiths/{faithId}` | 信仰列表 / 新建 / 详情 / 更新 / 删除 / 创建派系 |
| 信仰 | `GET/POST /api/faiths/doctrine-groups`、`PUT/DELETE /api/faiths/doctrine-groups/{id}`、`GET/POST /api/faiths/doctrines`、`PUT/DELETE /api/faiths/doctrines/{id}` | 派系组织分组与选项的列表 / 新建 / 更新 / 删除（三级结构） |
| 信仰 | `GET/POST /api/faiths/classics`、`PUT/DELETE /api/faiths/classics/{id}` | 全局经典库列表 / 新建 / 更新 / 删除 |
| 信仰 | `GET/PUT /api/faiths/{id}/classics`、`PUT /api/faith-sects/{id}/classics`、`POST /api/faith-sects/{id}/classics/reset`、`PUT /api/faith-sects/{id}/doctrines` | 信仰经典引用、派系认可经典重写 / 重置 / 派系组织关联重写 |
| 信仰理念 | `GET/POST /api/faiths/ideals`、`PUT/DELETE /api/faiths/ideals/{id}` | 全局理念库列表 / 新建 / 更新 / 删除 |
| 信仰理念 | `GET/PUT /api/faiths/classics/{id}/ideals` | 某部经典包含的理念 / 重写经典理念（理念库 ID 列表） |
| 信仰 | `GET /api/faith-sects/{id}/axes`、`PUT /api/faith-sects/{id}/values` | 可用价值观轴 / 设置一条轴的选择 |
| 信仰 | `PUT /api/faith-sects/{id}/orthodox` | 设置 / 取消正统派系（单信仰唯一，触发同信仰分歧度全量重算） |
| 信仰 | `GET/PUT /api/faith-sects/{id}/relations`、`DELETE /api/faith-sects/{id}/relations/{targetSectId}`、`POST /api/faith-sects/relations/recalculate` | 派系关系：分歧度（信仰 / 经典 / 异典 / 组织 / 价值观加权 + 正统修正，0~100）、外交态度（结盟 / 友好 / 容忍 / 冷漠 / 敌对 / 异端）与全量重算 |
| 阵营外交 | `GET/POST /api/diplomacy/stances`、`PUT/DELETE /api/diplomacy/stances/{id}` | 外交姿态 CRUD（姿态为影响表分页维度，决定阵营评价倍率） |
| 阵营外交 | `GET/POST /api/diplomacy/attitudes`、`PUT/DELETE /api/diplomacy/attitudes/{id}` | 外交态度 CRUD（影响表纵轴与评价权重） |
| 阵营外交 | `GET /api/diplomacy/bootstrap`、`GET /api/diplomacy/impacts`、`GET /api/diplomacy/matrix?stanceId=` | 姿态 / 态度 / 固定影响 / 互动库基础库与指定姿态的影响表 |
| 阵营外交 | `PUT /api/diplomacy/matrix/cell`、`POST /api/diplomacy/matrix/{stanceId}/reset` | 单格覆盖影响增减值 / 恢复该姿态默认影响表 |
| 外交互动表 | `GET /api/diplomacy/action-matrix?stanceId=`、`PUT /api/diplomacy/action-matrix/cell`、`POST /api/diplomacy/action-matrix/{stanceId}/reset` | 按姿态读取互动表、单格覆盖互动增减值 / 恢复该姿态默认互动表 |
| 阵营外交 | `GET/POST /api/factions/{id}/diplomacy/relations`、`PUT/DELETE /api/factions/{id}/diplomacy/relations/{targetId}`、`PUT /api/factions/{id}/diplomacy/stance` | 双向外交关系、单方面态度与评价、阵营外交姿态 |
| 外交互动 | `GET /api/diplomacy/actions`、`POST /api/factions/{id}/diplomacy/relations/{targetId}/actions`、`DELETE /api/factions/{id}/diplomacy/relations/{targetId}/actions/{recordId}` | 互动库列表、发起单向互动并结算评价、撤销互动并回落评价 |
| 角色 | `GET/POST /api/characters` | 角色列表 / 新建（含五档位阶、位阶槽位与理念汇总） |
| 角色 | `GET/PUT/DELETE /api/characters/{id}` | 角色详情 / 更新 / 删除 |
| 角色价值观 | `GET /api/characters/{id}/value-axes` | 角色可用价值观轴（通用 + 所属文化特有 + 所属信仰特有） |
| 角色价值观 | `PUT /api/characters/{id}/values` | 保存角色价值观选择（个人信条在角色主编辑页保存） |
| 角色形象 | `GET/POST/PUT/DELETE /api/portrait/templates`、`GET/POST /api/portrait/templates/{id}/parts`、`PUT/DELETE /api/portrait/parts/{id}` | 形象模板与头部/身体服饰部件 CRUD（模板可复用，删除时清理引用） |
| 角色形象 | `POST /api/portrait/files`、`GET /api/portrait/files/{filename}` | PNG 素材上传（≤2MB）与读取 |
| 角色形象 | `GET /api/portrait/resolve?raceId=&gender=`、`GET/PUT /api/portrait/characters/{characterId}` | 按种族绑定（含亚种继承）与性别限制解析可用部件；角色组合只存部件 ID |
| 角色库 | `GET/POST /api/character-{identities,traits,careers,legends,perks,ambitions}` | 六类全局库列表 / 新建 |
| 角色库 | `GET/PUT/DELETE /api/character-{identities,traits,careers,legends,perks,ambitions}/{id}` | 六类全局库详情 / 更新 / 删除 |
| 角色技能树 | `GET /api/character-skill-nodes?ownerType=CAREER\|LEGEND&ownerId=` | 按职业 / 传奇类型查询技能树 |
| 角色技能树 | `GET/POST /api/character-skill-nodes`、`PUT/DELETE /api/character-skill-nodes/{id}` | 节点 CRUD（同树前置与无环校验） |
| 定居点地图 | `POST /api/settlement-map/worlds/{worldId}/settlements/{settlementId}/ensure`、`GET /api/settlement-map/maps?worldId=`、`GET /api/settlement-map/maps/{mapId}` | 初始化/列出/获取定居点地图（优先按世界地图占格与地形地貌预设，无占格时回退默认网格） |
| 定居点地图 | `POST /api/settlement-map/maps/{mapId}/resync` | 世界地图占格变化后重建预设形状并继承地形地貌，保留仍存在的建筑归属 |
| 定居点地图 | `GET /api/settlement-map/maps/{mapId}/cells`、`PUT /api/settlement-map/maps/{mapId}/cells` | 格子读取与批量更新（ADD/REMOVE/CLEAR 建筑归属，TERRAIN/LANDFORM 改地形地貌，DISTRICT_ADD/DISTRICT_REMOVE 改区划归属；地貌按目录兼容矩阵校验，空串清除地貌） |
| 定居点地图 | `GET/POST /api/settlement-map/maps/{mapId}/buildings`、`PUT/DELETE /api/settlement-map/maps/{mapId}/buildings/{instanceId}` | 建筑实例 CRUD（可关联全局库或使用 `buildingId=null` 的地图内自定义建筑；一座建筑只占一格，提交多格返回 400） |
| 定居点地图 | `GET/POST /api/settlement-map/maps/{mapId}/districts`、`PUT/DELETE /api/settlement-map/maps/{mapId}/districts/{districtId}` | 区划 CRUD（名称/类型/颜色/代号/说明，成员格数统计，删除时清空格子归属） |
| 定居点地图 | `GET /api/settlement-map/maps/{mapId}/stats` | 地图统计（总格/占用/空地/建筑数/区划数） |
| 世界地图 | `GET /api/world-map/catalog` | 地形/地貌/资源目录与兼容矩阵 |
| 世界地图 | `POST /api/world-map/catalog/{kind}`、`PUT /api/world-map/catalog/{kind}/{code}`、`DELETE /api/world-map/catalog/{kind}/{code}?replacement=...` | 新增 / 编辑 / 删除目录项（`kind=terrain\|landform\|resource`） |
| 世界地图 | `GET/POST /api/world-map/worlds`、`GET/PUT/DELETE /api/world-map/worlds/{id}` | 世界 CRUD（新建即生成网格） |
| 世界地图 | `GET /api/world-map/worlds/{worldId}/tiles?rowFrom=&rowTo=` | 地块全量或按行分块读取 |
| 世界地图 | `PUT /api/world-map/worlds/{worldId}/tiles/batch` | 批量更新地块（≤300 格，兼容校验） |
| 世界地图 | `POST /api/world-map/worlds/{worldId}/generate`、`GET /api/world-map/worlds/{worldId}/stats` | 按种子生成（可带 `autoProvinces` / `autoSettlements` 自动编组）/ 统计 |
| 行省 | `GET/POST /api/world-map/worlds/{worldId}/provinces` | 行省列表（含地块数） / 新建 |
| 行省 | `GET/PUT/DELETE /api/world-map/worlds/{worldId}/provinces/{provinceId}` | 行省详情 / 局部更新 / 删除（只清归属） |
| 行省 | `PUT /api/world-map/worlds/{worldId}/provinces/{provinceId}/tiles` | 批量划入 / 移出成员（`{"tiles":[{"col":0,"row":0}],"mode":"ADD"}`） |
| 行省 | `GET /api/world-map/worlds/{worldId}/provinces/{provinceId}/stats` | 行省统计（地块数、占比、陆海拆分、地形/海域地形/资源分布） |
| 定居点 | `GET/POST /api/world-map/worlds/{worldId}/settlements` | 定居点列表（含地块数） / 新建 |
| 定居点 | `GET/PUT/DELETE /api/world-map/worlds/{worldId}/settlements/{settlementId}` | 定居点详情 / 局部更新 / 删除（只清归属） |
| 定居点 | `PUT /api/world-map/worlds/{worldId}/settlements/{settlementId}/tiles` | 批量划入 / 移出成员（`{"tiles":[{"col":0,"row":0}],"mode":"ADD"}`） |
| 定居点 | `GET /api/world-map/worlds/{worldId}/settlements/{settlementId}/stats` | 定居点统计（地块数、占比、地形/资源分布） |

统一返回体：`{ code, message, data }`；业务校验失败返回 HTTP 400 并在 `message` 中给出中文原因。

## 河流与界面调整

- **生成弹窗**：顶栏第二行收拢为「重新生成世界 / 地下」按钮，点击后弹窗配置列数、行数、随机种子、自动划省与自动生成定居点；地下世界尺寸锁定与地表一致，弹窗内明确提示重建影响。
- **河流边**：每个地块用 6 位边掩码 `riverEdges` 记录河流（bit 0..5 依次对应右上、右、右下、左下、左、左上），地块详情里的六边形编辑器点击边即可切换；相邻地块自动写入反向边，Canvas 沿边绘制蓝色河流线，可用画布上方「河流」开关隐藏。
- **目录图标**：地形 / 地貌 / 资源 / 地标（含地下条目）的目录列表都会用与地图相同的绘制函数生成图标预览，隐藏条目灰显并标注「地图隐藏」。

迁移脚本：`backend/src/main/resources/db/world_river_migration.sql`（幂等，历史地块默认无河流）。

## 地标与地下世界

- **层级**：每个世界都有 `layer`（`SURFACE` / `UNDERGROUND`）；地表世界通过 `surface_world_id` 关联唯一地下世界。页面顶栏用「地表世界 / 地下世界」标签切换，首次切到地下会自动创建同尺寸地图；地下地图与地表一一对应，但使用独立的地下地形与地貌目录。
- **地标**：`t_hex_catalog` 新增 `LANDMARK` 类目，支持新增 / 编辑 / 删除、颜色、符号、适用地形、所属层级与 `portal` 通道标记；每个地块最多一个地标（`t_hex_tile.landmark`）。通道地标（如「地下世界入口」「地表出口」）可在两界对应坐标间往返，标签切换则不依赖通道。
- **地下生成**：地下地形（洞窟 / 地道 / 深渊裂谷 / 岩浆 / 地下湖 / 菌菇林 / 水晶洞 / 矿坑 / 冰洞）与地下地貌（钟乳石 / 石笋 / 熔岩池 / 菌丝毯 / 暗河 / 晶簇 / 塌方）拥有独立槽位和兼容矩阵；地表重新生成时地下按派生种子同步重建，保持两界网格一致。

| 类别 | 接口 | 说明 |
|---|---|---|
| 地下世界 | `POST /api/world-map/worlds/{worldId}/underworld` | 为地表世界创建 / 获取对应地下世界 |
| 目录 | `GET/POST/PUT/DELETE /api/world-map/catalog/{kind}` | `kind` 可选 `terrain` / `landform` / `resource` / `landmark`，支持 `layer` 与 `portal` |

迁移脚本：`backend/src/main/resources/db/world_landmark_underground_migration.sql`（可重复执行）。

## 环境与踩坑备忘

- **8080 端口**：曾被 IIS 站点 `taimanin` 通过 HTTP.sys 占用并加入系统排除列表；已停站并删除排除规则。如需恢复：`appcmd start site "taimanin"`。
- **依赖兼容**：MyBatis-Plus 3.5.7 会传递旧版 `mybatis-spring 2.1.2`，与 Spring 6.1 不兼容，`pom.xml` 中已显式升级为 `3.0.3`，升级依赖时请保留该覆盖。
- **SQL 保留字**：`order` 是 MySQL 保留字，实体中用 `@TableField("`order`")` 转义；六边形地块的表字段改用 `col_no` / `row_no`，避免与 `row` 关键字冲突。
- **世界地图初始化**：依次执行 `backend/src/main/resources/db/hex_world_migration.sql`、`hex_world_seed.sql`、`world_province_migration.sql` 与 `world_settlement_migration.sql`，导入盖亚世界 16,920 地块并建立行省表、定居点表；四个脚本均可重复执行。原三图层地图的 `t_map*` 表与迁移脚本已删除。
- **角色形象初始化**：执行 `backend/src/main/resources/db/portrait_migration.sql`，建立形象模板 / 部件 / 角色组合三表，给种族加 `portrait_template_id`（可复用模板、亚种继承），并把角色性别历史写法归一为 `MALE` / `FEMALE` / `UNDEFINED`；脚本幂等可重复执行。
- **建筑模块初始化**：执行 `backend/src/main/resources/db/building_migration.sql`，建立 `t_building` 与 `t_building_condition`，并写入四座示例建筑；脚本可重复执行。建筑解锁条件支持阵营时代 / 科技 / 组织形态 / 权力制度 / 议政制度 / 文化 / 信仰七类，多条为「且」关系，按阵营时代、政体选择、已研发科技、文化 / 信仰态度实时判定。
- **全局配置初始化**：执行 `backend/src/main/resources/db/global_config_migration.sql`（幂等），建立 `t_global_config` / `t_global_config_history`，给 `t_faction` 增加 `manual_social_development`，并写入九项首批配置。`ideology.enabled=true` 时社会发展度 = 五项社会理念合计；改为 `false` 时把各阵营当前计算值快照到直录字段，个人理念、理念影响与理念限制一并停用，所有五维编辑项在界面上隐藏或置灰。时代阈值、声望阈值、团结度等级、外交评价等级、派系分歧权重等均从配置读取，代码内常量仅作兜底。
- **定居点地图初始化**：依次执行 `backend/src/main/resources/db/settlement_map_migration.sql`、`settlement_map_terrain_migration.sql`、`settlement_map_subdivision_migration.sql`、`settlement_map_hex_ring_migration.sql`、`settlement_map_river_migration.sql`、`settlement_map_custom_migration.sql` 与 `settlement_map_district_migration.sql`，建立地图 / 格子 / 建筑实例 / 区划四表，补上布局来源、世界原点、地形地貌字段、`subdivision`（同心六边形半径，默认 6）、`cell_mode`、格子的 `world_col/world_row/sub_q/sub_r`、`river_edges`（河流边掩码）与 `district_id`，并允许建筑实例 `building_id=NULL`（地图内自定义建筑）；七个脚本均可重复执行。地图格子表对外下发的 `terrain` / `landform` / `riverEdges` 直接继承世界地块，形状按世界定居点占格重建并把每格展开为六环 127 个子格；旧版 6×6 方格地图由后端在 `ensure` 时按 `cell_mode` 自动升级。最后的区划脚本会把历史多格建筑实例收敛为一格一建筑（每实例保留最小 cell id，其余格释放）。
- **Windows 文件锁**：重新打包前需先停止正在运行的后端进程，否则 jar 被占用会导致打包失败。
