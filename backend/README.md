# 后端模块（Spring Boot）

为奇幻设定管理器提供 REST API：阵营档案、政体 DAG、科技树 DAG、价值观体系、单位与装备、角色模块与世界地图的持久化与业务校验。端口 `8080`，数据库 `fantasy_world`。

## 技术栈与关键版本

| 依赖 | 版本 | 说明 |
|---|---|---|
| Spring Boot | 3.2.5 | 使用 `jakarta.*` 命名空间 |
| Java | 17 | `java.version` 配置于 pom.xml |
| MyBatis-Plus | 3.5.7 | Mapper / 条件构造器 / 自动主键 |
| mybatis-spring | **3.0.3（显式覆盖）** | MP 3.5.7 传递依赖的 2.1.2 与 Spring 6.1 不兼容，不可删除该覆盖 |
| MySQL Connector/J | 由 BOM 管理 | 运行时依赖 |
| Lombok / Validation | 由 BOM 管理 | 简化代码 / 参数校验 |

## 目录结构

```
backend/
├── pom.xml
├── docs/                                     # 按业务模块拆分的 README
└── src/main/
    ├── java/com/fantasy/world/
    │   ├── FantasySettingApplication.java   # 启动类
    │   ├── common/
    │   │   ├── Result.java                   # 统一返回体 {code,message,data}
    │   │   ├── GlobalExceptionHandler.java   # IllegalArgumentException → HTTP 400
    │   │   └── PolityType.java               # 政体类型枚举与校验
    │   ├── config/CorsConfig.java            # 跨域（开发期放行前端）
    │   ├── controller/                       # Faction / PolityNode / TechNode / ValueAxis / WorldMap
    │   ├── entity/                           # 阵营/政体/科技/价值观实体 + HexWorld / HexTile
    │   ├── mapper/                           # 9 个 MyBatis-Plus Mapper
    │   └── service/
    │       ├── FactionService / PolityNodeService / TechNodeService / ValueAxisService / HexWorldService
    │       └── impl/                         # 业务实现（校验与事务都在这里）
    └── resources/
        ├── application.yml                   # 数据源、MyBatis-Plus、日志
        └── db/                               # init.sql、模块迁移与种子脚本
```

## 配置要点

`src/main/resources/application.yml`：

- 服务端口 `8080`，context-path `/`。
- 数据源：`jdbc:mysql://localhost:3306/fantasy_world`，账号 `root` / 密码 `root`。
- MyBatis-Plus：开启下划线转驼峰、表名前缀 `t_`、自增主键；开发环境开启了 SQL 打印（`StdOutImpl`），生产建议关闭。
- 时区 `Asia/Shanghai`。

## 构建与启动

```bash
mvn -DskipTests clean package
java -jar target/fantasy-setting-backend-0.0.1-SNAPSHOT.jar
```

> Windows 下重新打包前，请先停止正在运行的后端进程（任务管理器或 `Stop-Process`），否则 jar 被占用会导致打包失败。

## 分层约定

1. **Controller**：只做路由与参数传递，返回 `Result<T>`，不写业务逻辑。
2. **Service**：所有校验、事务（`@Transactional`）与跨表操作都在这里；业务错误统一抛 `IllegalArgumentException`，由全局异常处理器转成 HTTP 400 + 中文 message。
3. **Mapper**：继承 `BaseMapper<T>`；需要自定义 SQL 时在 Mapper 中声明（目前仅 `FactionTechMapper` 有按阵营/科技删除的方法）。
4. **Entity**：与 `t_` 前缀表一一对应；计算属性用 `@TableField(exist = false)` 标记，不落库。`order` 字段需用 `@TableField("`order`")` 转义。

## 业务模块

- [阵营模块](docs/faction/README.md) — 阵营 CRUD、政体节点引用、科技加成回填。
- [政体模块](docs/polity/README.md) — 三类 DAG 节点、无环校验、删除重接边。
- [科技树模块](docs/tech/README.md) — 多标签卡 DAG、节点 CRUD、产出合计、同卡前置、理念限制、研发校验。
- [价值观模块](docs/value/README.md) — 轴与五档尺度、合计为 0 校验、阵营选择与特有轴扩展。
- [文化模块](docs/culture/README.md) — 社群意识形态、价值尺度选择、精神特质、习俗库与引用阵营；独立于种族。
- [信仰模块](docs/faith/README.md) — CK3 风格宗教设定：信仰 / 派系树、全局经典库、理念库、派系认可经典（默认继承信仰经典，可独立增删）、派系组织三级结构（派系目标 / 组织方式 / 礼仪戒律 / 生活方式 → 分组 → 选项）与价值观、派系关系（分歧度 + 外交态度）、正统派系（单信仰唯一，六种外交态度带来全局分歧修正）、阵营多派系联动。
- [单位与装备模块](docs/unit/README.md) — 训练操典与制造图纸全局库（科技 / 政体 / 文化单节点解锁需求）、阵营资源库存、操典派生单位、图纸制造装备/单位、原生单位录入；单位位阶分核心 / 精英 / 冠军 / 传奇 / 神话，导入继承模板位阶且可独立调整。
- [装备类型模块](docs/equipment-type/README.md) — 两级装备类型树全局库：装备类型 / 装备类别 CRUD、同级唯一校验、父节点约束与级联删除。
- [单位标签模块](docs/unit-tag/README.md) — 全局单位标签库：标签 CRUD、操典 / 单位图纸 / 单位的多选引用校验、派生与制造单位的固定继承、删除时清理引用。
- [装备强化（单位与装备子模块）](docs/unit/README.md) — 全局强化库（主要 / 次要、适用装备类别多选、科技 / 文化解锁），阵营装备库按解锁与类别选择强化。
- [角色模块](docs/character/README.md) — 角色 CRUD、六类全局库、职业 / 传奇技能树无环校验、位阶槽位、特质互斥、野心等级与五项社会理念汇总。
- [世界地图模块](docs/world-map/README.md) — 六边形世界/地块 CRUD、兼容矩阵校验、批量 upsert 与按种子生成。
- [数据库脚本](docs/database/README.md) — 表结构与初始化顺序。

## 接口一览

| 模块 | 方法 | 路径 | 说明 |
|---|---|---|---|
| 阵营 | GET | `/api/factions` | 列表（含科技加成与有效理念） |
| 阵营 | GET | `/api/factions/{id}` | 详情 |
| 阵营 | POST | `/api/factions` | 新建（名称必填；社会发展由政体引用与科技决定） |
| 阵营 | PUT | `/api/factions/{id}` | 更新基本信息与政体引用 |
| 阵营 | DELETE | `/api/factions/{id}` | 删除（级联清理科技关联） |
| 阵营 | PUT | `/api/factions/{id}/techs` | 设置已研发科技（`{"techIds":[1,2]}`） |
| 阵营 | PUT | `/api/factions/{id}/values` | 设置价值观选择（`{"optionIds":[1,6,11]}`） |
| 价值观 | GET | `/api/value/axes` | 全部轴（含五档尺度） |
| 价值观 | GET | `/api/value/axes/available?factionId=1` | 某阵营可用轴 |
| 价值观 | GET/POST | `/api/value/axes` | 详情 / 新建 |
| 价值观 | PUT/DELETE | `/api/value/axes/{id}` | 更新 / 删除 |
| 价值观 | PUT | `/api/value/axes/{axisId}/options/{optionId}` | 更新一档尺度 |
| 政体 | GET | `/api/polity/nodes?type=XXX` | 按类型查询（type 见 PolityType） |
| 政体 | GET/POST | `/api/polity/nodes` | 详情 / 新增 |
| 政体 | PUT/DELETE | `/api/polity/nodes/{id}` | 更新 / 删除 |
| 科技树标签卡 | GET/POST | `/api/tech/trees` | 标签卡列表 / 新增 |
| 科技树标签卡 | PUT/DELETE | `/api/tech/trees/{id}` | 更新 / 删除（可迁移节点） |
| 科技 | GET | `/api/tech/nodes?treeId=` | 全部节点（可按标签卡过滤） |
| 科技 | GET/POST | `/api/tech/nodes` | 详情 / 新增 |
| 科技 | PUT/DELETE | `/api/tech/nodes/{id}` | 更新 / 删除 |
| 角色 | GET/POST | `/api/characters` | 角色列表 / 新建 |
| 角色 | GET/PUT/DELETE | `/api/characters/{id}` | 角色详情 / 更新 / 删除 |
| 角色价值观 | GET | `/api/characters/{id}/value-axes` | 角色可用价值观轴（通用 + 所属文化特有 + 所属信仰特有） |
| 角色价值观 | PUT | `/api/characters/{id}/values` | 保存角色价值观选择（个人信条在角色主编辑页保存） |
| 角色库 | GET/POST | `/api/character-{identities,traits,careers,legends,perks,ambitions}` | 六类全局库列表 / 新建 |
| 角色库 | GET/PUT/DELETE | `/api/character-{identities,traits,careers,legends,perks,ambitions}/{id}` | 六类全局库详情 / 更新 / 删除 |
| 角色技能树 | GET | `/api/character-skill-nodes?ownerType=&ownerId=` | 按职业 / 传奇类型查询技能节点 |
| 角色技能树 | GET/POST/PUT/DELETE | `/api/character-skill-nodes` | 节点 CRUD（同树前置与无环校验） |
| 世界地图 | GET | `/api/world-map/catalog` | 目录与兼容矩阵 |
| 世界地图 | GET/POST | `/api/world-map/worlds` | 世界列表 / 新建 |
| 世界地图 | GET/PUT/DELETE | `/api/world-map/worlds/{id}` | 世界详情 / 更新 / 删除 |
| 世界地图 | GET | `/api/world-map/worlds/{worldId}/tiles` | 地块列表，可按行分块 |
| 世界地图 | PUT | `/api/world-map/worlds/{worldId}/tiles/batch` | 批量更新地块（≤300 格） |
| 世界地图 | POST | `/api/world-map/worlds/{worldId}/generate` | 按种子生成整张世界 |
| 世界地图 | GET | `/api/world-map/worlds/{worldId}/stats` | 地形/地貌/资源统计 |

## 数据库初始化顺序

新环境按以下顺序执行脚本（均位于 `src/main/resources/db/`）：

1. `init.sql` — 建库、`t_faction` 表（已含 3 个政体引用列）、`t_polity_node` 表与 20 个示例节点、4 个示例阵营。
2. `tech_tree_migration.sql` — 建 `t_tech_node`、`t_faction_tech` 与 16 个示例科技。
3. `value_migration.sql` — 建 `t_value_axis`、`t_value_option`、`t_faction_value`，写入 10 套通用轴与 50 档尺度。
4. `race_migration.sql`、`race_right_migration.sql`、`culture_migration.sql` 及其子脚本、`faction_culture_*.sql` — 种族、种族权利、文化与阵营文化相关的表与种子数据。
5. `faith_migration.sql` — 建信仰 / 派系组织库 / 关联 / 价值选择四表，补 `faith_id` 与 `official_faith_id`，写入示例信仰与派系组织。
6. `faith_advanced_migration.sql` — 删除狂热度列、补 `parent_id` 支持分支信仰，建信仰经典与阵营信仰引用表，历史官方信仰迁移为国教。
7. `faith_classic_library_migration.sql` — 建信仰-经典引用表，把旧经典按著作名去重为全局经典库并删除经典表的 `faith_id`。
8. `faith_deity_removal_migration.sql` — 删除已下线的神祇表 `t_faith_deity`（幂等 DROP）。
9. `faith_ideal_library_migration.sql` — 建全局理念库 `t_faith_ideal` 与经典-理念关联 `t_faith_classic_ideal`，写入 50 条理念及按经典标题匹配的初始关联。
10. `faith_ideal_effect_migration.sql` — 给理念增加五项社会理念增减（-5~5、合计 0）并写入初始值。
11. `faith_sect_migration.sql` — 建全局派系表 `t_faith_sect`，把派系组织 / 价值观 / 阵营引用迁移到派系，原分支信仰转为派系。
12. `faith_sect_classic_migration.sql` — 建 `t_faith_sect_classic_link`，首次执行按所属信仰的经典清单回填，派系认可经典从此可独立编辑。
13. `faith_organization_category_migration.sql` — 把派系组织分类收敛为派系目标 / 组织方式 / 礼仪戒律 / 生活方式四类，历史数据映射并保留组内顺序。
14. `faith_doctrine_group_migration.sql` — 建派系组织分组表并给选项加 `group_id`，形成大类 → 分组（如婚姻制度）→ 选项三级结构。
15. `faith_sect_relation_migration.sql` — 建 `t_faith_sect_relation`，记录派系之间的分歧度、信仰/经典/价值观拆分与外交态度（基础脚本已含异典与组织分歧列）。
16. `faith_sect_external_classic_migration.sql` — 为旧库补 `divergence_external` 列，记录同信仰内独占的非本信仰经典造成的异典分歧（最高 70）。
17. `faith_sect_doctrine_divergence_migration.sql` — 为旧库补 `divergence_doctrine` 列，记录派系组织选项差异造成的分歧（最高 10）。
18. `faith_sect_seed_migration.sql` — 为三个示例信仰各补 3 个差异化派系，并配置各自的认可经典、派系组织与价值观。
19. `faith_sect_orthodoxy_migration.sql` — 给派系加 `is_orthodox`（单信仰唯一正统），给关系表加 `divergence_base / orthodox_modifier`（正统六种外交态度的全局修正：结盟 −40% / 友好 −30% / 容忍 −25% / 冷漠 0% / 敌对 +15% / 异端 +25%），历史主派系默认设为正统。
20. `hex_world_migration.sql` + `hex_world_seed.sql` — 建 `t_hex_world` / `t_hex_tile`，导入盖亚世界 180×94 = 16,920 个地块。
21. `unit_migration.sql` → `unit_library_migration.sql` → `unlock_requirement_migration.sql` → `equipment_type_migration.sql` → `unit_tag_migration.sql` → `unit_source_migration.sql` → `drill_equip_category_migration.sql` → `equip_category_map_migration.sql` → `crafted_unit_race_migration.sql` → `unit_skill_migration.sql` → `unit_ability_skill_migration.sql` → `culture_unit_seed_migration.sql` → `equipment_enhancement_migration.sql` — 单位与装备相关表、全局单位库、单节点解锁需求、装备类型树、单位标签、全局单位来源关联、操典类别多选、按装备类型分组的类别映射、制造单位清空种族、单位技能库、特有能力技能化、文化特有操典/图纸种子与装备强化全局库迁移（均幂等）。
22. `character_module_migration.sql` — 建角色主表、身份 / 特质 / 职业 / 传奇 / 理念特技 / 野心六类全局库与技能树节点表，写入对应种子数据（按稳定 code 判重，幂等）。
23. `character_culture_migration.sql` — 给角色主表增加唯一所属文化 `culture_id`，历史角色回填城邦契约文化并补入 6 位不同文化的角色（按稳定 code 判重，幂等）。
24. `character_faith_migration.sql` — 给角色主表增加可空 `faith_id`（至多一个信仰，来自 `t_faith`），不回填历史数据，建立 `idx_character_faith` 索引（幂等）。
25. `character_value_selection_migration.sql` — 给角色主表增加 `value_selections`（JSON 对象「价值观轴ID -> 档位ID」），把 `value_notes` 重命名为 `value_beliefs`（个人信条）并把旧的 JSON 数组文本转为自然语言，未选择的角色初始化为 `{}`（幂等）。
26. `character_skill_pre_level_migration.sql` — 给技能树节点表增加 `pre_level_requirements`（JSON 对象「前置节点ID -> 所需等级」），历史节点初始化为 `{}` 表示前置按 Lv1 处理（幂等）。
27. `character_identity_effect_migration.sql` — 给身份全局库增加五项理念影响列（`-10 ~ 10`，默认 0），种子身份在全零时填入主题化初始值（幂等、不覆盖已编辑身份）。
28. `character_goal_progress_migration.sql` — 给角色主表增加 `goal_progress`（每个目标的完成状态 / 次数 / 说明），按旧 `small_goal_completions` / `final_goal_completed` 与当前野心目标顺序迁移历史进度；已有进度不覆盖，并按新规则重算兼容汇总与野心等级（幂等）。
29. `character_ambition_renown_migration.sql` — 给野心目标 JSON 增加 `experience`（小目标 100/150/200/250、终极目标 300，不覆盖已有配置），并把角色野心等级改为按累计声望 100/250/450/700/1000 映射到 1~5 级（幂等）。
30. `faith_sect_trait_migration.sql` — 建派系美德 / 罪恶关联表 `t_faith_sect_trait`（引用角色特质，`VIRTUE` / `VICE` 分类，唯一键防重复，幂等）。
31. `character_trait_seed_migration.sql` — 按稳定 code 补入 29 个角色特质（正面 10 / 中性 6 / 负面 13），含说明、倾向、五项理念影响与双向互斥；已有特质与已有互斥不覆盖、不重复追加（幂等）。

`polity_migration.sql` 仅用于政体模块上线前的**老库升级**（补列 + 补表）。新库执行 `init.sql` 后再执行它会因列已存在而报错，不要在新库上运行。所有脚本的插入均使用 `INSERT ... SELECT ... WHERE NOT EXISTS`，已有数据时不会重复插入。
