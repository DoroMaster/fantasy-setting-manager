# 文化模块（后端）

文化（Culture）是独立的**社群意识形态**模块，不与种族绑定。种族特性只描述生理事实，社群如何思考与组织生活由文化表达。

## 数据表

迁移脚本：`backend/src/main/resources/db/culture_migration.sql`（幂等，可重复执行）；亚文化层级由 `culture_sub_migration.sql` 补列（须在其之后执行）；习俗库由 `custom_library_migration.sql` 把文化独占习俗升级为全局库 + 引用表（须在 `culture_migration.sql` 之后，同样幂等），再由 `custom_library_seed_migration.sql` 按标题判重补入 30 条通用习俗（六类各 5 条，须在 `custom_library_migration.sql` 之后，幂等且不改文化引用）；精神特质由 `culture_ethos_migration.sql` 给 `t_culture` 增加 `ethos` 列（须在 `culture_migration.sql` 之后，幂等）；盖亚种子数据由 `culture_gaia_seed_migration.sql` 依据盖亚世界行省与定居点补入 10 个主文化、17 个亚文化及 24 条地图风物习俗（须在 `custom_library_seed_migration.sql` 与 `culture_ethos_migration.sql` 之后，幂等且不覆盖已有编辑）。

| 表 | 说明 |
|---|---|
| `t_culture` | 文化主表：`id / name / description / community_scale / creed / origin / region / carrier / ethos / parent_id`（`parent_id` 为空为主文化，非空为亚文化，可多级；`ethos` 为精神特质编码，NULL 表示未选择） |
| `t_culture_value` | 文化价值选择：`culture_id / axis_id / option_id`，复合主键（文化 + 轴） |
| `t_culture_custom` | 全局习俗库（已无 `culture_id`）：`category / title / content / sort_order`，可被多个文化共享 |
| `t_culture_custom_link` | 文化-习俗引用：`culture_id / custom_id / sort_order`，同一文化同一习俗唯一；各文化独立排序 |
| `t_culture_reference` | 引用关系：`culture_id / faction_id / ratio / reference_level / attitude / note`，同一文化同一阵营唯一；`ratio` 为占比（同一阵营合计 100），`reference_level` 为按占比派生的主流缓存（MAIN / PARTIAL，用户不再设置），`attitude` 为阵营态度（OFFICIAL / RECOGNIZED / TOLERATED / OPPOSED） |

同一脚本还把旧种族特性类型迁移为六类生理类型：`ENVIRONMENT / TOLERANCE / MOTION / COGNITION / PHYSIOLOGY / ARCANE`，并新增三条文化专用通用价值轴（契约与情义 / 开放与排外 / 尚武与崇文，各五档、每档五项之和为 0）。

## 业务规则

- 文化价值尺度只开放 `category=COMMON` 且启用的价值观轴；一条轴至多选一个尺度，`optionId=null` 表示清除。
- 尺度必须存在且归属于该轴；五项增减合计为 0 由价值观模块保证，文化只重新分配倾向。
- **精神特质**：`CultureEthos` 定义十五种固定选项——五项单项（毁灭-好战 / 融合-包容 / 秩序-守序 / 理性-求知 / 自然-顺应）、五项循环相邻组合（毁灭+融合-狂热 / 融合+秩序-礼法 / 秩序+理性-清明 / 理性+自然-和谐 / 自然+毁灭-野性）与五项跨位组合（毁灭+秩序-铁律 / 融合+理性-会通 / 秩序+自然-循常 / 理性+毁灭-锐断 / 自然+融合-共生）。每种文化至多选择一项，`ethos` 存编码，传空值可清除；非法编码返回 400。选项通过 `GET /ethoses` 下发，前端不硬编码。`updateById` 会忽略 null，清除时须用显式 `set` 更新。
- **习俗库**：`t_culture_custom` 为全局共享条目，提供列表 / 新增 / 更新 / 删除接口；删除库条目会同步清理所有文化对该习俗的引用。文化习俗按库条目 ID 列表整体重写，重复 ID 去重，库条目必须存在；详情返回带 `customId`（库 ID）与 `linkSortOrder` 的引用视图，各文化独立排序。
- 引用关系按列表整体重写；阵营必须存在，`ratio` 为 0~100 的整数，重复阵营去重。文化页可修改占比与说明，重建引用行时保留原有 `attitude`，保存后会校验受影响阵营的占比合计必须为 100%，并重算派生主流文化。
- 主流文化由占比与父子层级派生：某文化与其所有亚文化的占比合计 > 50% 时为主流；单个亚文化 > 50% 时以该亚文化为主流。派生结果写回 `reference_level`（`MAIN` / `PARTIAL`）作为缓存，用户不再直接设置。没有任何文化超过半数时主流为空。
- 阵营态度由阵营编辑页「文化」标签统一维护：官方文化 / 认可 / 容忍 / 反对，官方文化至多一个。
- 派生主流文化与态度为「官方文化」的文化，其文化特有轴对该阵营开放；认可 / 容忍 / 反对仅作态度记录，不开放轴。训练操典与制造图纸也可将「文化」设为解锁需求：仅当阵营引用该文化且态度为 `OFFICIAL` 官方或 `RECOGNIZED` 认可时才能派生 / 制造；容忍与反对不解锁。
- 文化在每条轴上选择的尺度还会限制阵营的可选档位：从该档位到中立（含中立），两个文化都有选择时取交集，对所有轴生效。修改文化尺度或父链时会自动清理受影响阵营中越界或不再开放的旧选择。
- 删除文化时级联清理价值选择、习俗引用与引用关系（不删除习俗库条目）；仍被阵营引用、被角色设为唯一所属文化，或仍绑定以该文化为解锁需求的操典 / 图纸 / 装备强化的文化禁止删除，需先在各阵营移除并重新分配占比、在角色编辑页改选文化，或在文化编辑页改绑 / 删除这些内容。删除阵营时自动清理其文化引用；删除价值观轴时清理文化对该轴的选择。
- **亚文化**：`parent_id` 指向主文化，支持多级；新建亚文化时复制主文化的价值尺度、精神特质与习俗引用（共享库条目，不复制内容），之后各自独立编辑。修改归属时校验父级存在、不可指向自身、且沿父链不能形成循环；父链变化会重算所有阵营的派生主流。存在直接下级亚文化的文化禁止删除。列表与详情回填 `parentName`、`subCultureCount`。
- **盖亚种子数据**：`culture_gaia_seed_migration.sql` 依据盖亚世界（world_id=1）的行省与定居点写入 10 个主文化与 17 个亚文化（如苍野契约文化 / 金穗田畴亚文化、焰峰炉火文化 / 焦土熔铸亚文化、沧澜远洋文化 / 幽渊潜航亚文化），并补入 24 条地图风物习俗、为每个种子文化配置 3~4 条引用。按名称 / 标题 / 引用关系判重，用户之后对文化或习俗的编辑不会被复跑覆盖；原有文化、习俗与地图数据均不改动，仍可通过现有 CRUD 自由增删改。

## REST 接口

基地址 `/api/cultures`。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/` | 文化列表（含引用数量） |
| GET | `/axes` | 文化可用的通用价值轴（含五个尺度） |
| GET | `/{id}` | 文化详情（含价值选择、习俗、引用与可选轴） |
| POST | `/` | 新建主文化（默认「未命名文化」）；带 `?parentId=1` 时新建亚文化并继承主文化价值与习俗 |
| PUT | `/{id}` | 更新基本信息 |
| DELETE | `/{id}` | 删除文化并级联清理 |
| PUT | `/{id}/values` | 设置一条价值轴选择：`{"axisId":1,"optionId":2}`；`optionId` 为 null 表示清除 |
| PUT | `/{id}/customs` | 重写文化引用的习俗（请求体为库条目 ID 列表） |
| GET | `/ethoses` | 十五种精神特质选项（编码 / 名称 / 组成理念 / 说明） |
| PUT | `/{id}/ethos` | 设置精神特质：`{"ethos":"HARMONIOUS"}`；`ethos` 为 null 或空字符串表示清除 |
| GET | `/customs` | 全局习俗库列表 |
| POST | `/customs` | 新增习俗库条目 |
| PUT | `/customs/{customId}` | 更新习俗库条目 |
| DELETE | `/customs/{customId}` | 删除习俗库条目（级联清理引用） |
| PUT | `/{id}/references` | 重写引用阵营列表 |
| GET | `/{id}/unlock-content` | 查询以该文化为解锁需求的训练操典、制造图纸与装备强化 |
| POST | `/{id}/unlock-content/copy` | 亚文化从主文化复制操典、图纸与装备强化，复制件解锁需求指向该亚文化 |

前端页面见 [前端文化模块文档](../../../frontend/docs/culture/README.md)。
