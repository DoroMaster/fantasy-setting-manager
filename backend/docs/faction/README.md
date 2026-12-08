# 阵营模块（后端）

负责阵营档案的 CRUD、政体节点引用、科技研发后的加成回填，以及价值观选择的校验与贡献回填。对应前端页面：阵营管理。

## 相关文件

| 文件 | 职责 |
|---|---|
| `controller/FactionController.java` | `/api/factions` 路由 |
| `service/FactionService.java` | 接口定义 |
| `service/impl/FactionServiceImpl.java` | 业务实现：校验、科技研发校验、文化归属、加成回填 |
| `dto/FactionCultureConfig.java` / `dto/FactionCultureUpdate.java` | 文化归属读写 DTO |
| `entity/Faction.java` | 阵营实体（含计算属性；官方文化已收拢到文化引用表） |
| `entity/FactionTech.java` | 阵营-科技关联实体 |
| `entity/FactionValue.java` | 阵营-价值观选择关联实体 |
| `mapper/FactionMapper.java` / `mapper/FactionTechMapper.java` / `mapper/FactionValueMapper.java` | 数据访问 |

## 数据表

`init.sql` 创建 `t_faction`（含历史列 `official_culture_id`）；`faction_culture_migration.sql` 为老库幂等补该列与索引；`faction_culture_attitude_migration.sql` 给 `t_culture_reference` 增加 `attitude` 阵营态度列并回填旧官方文化；`faction_culture_ratio_migration.sql` 增加 `ratio` 占比列并把 `reference_level` 改为派生缓存；`official_culture_id` 只作历史兼容列保留；`polity_migration.sql` 增加 3 个政体引用列；`t_faction_tech` 由 `tech_tree_migration.sql` 创建；`t_faction_value` 由 `value_migration.sql` 创建。

| 字段 | 类型 | 说明 |
|---|---|---|
| `id` | BIGINT | 主键，自增 |
| `name` | VARCHAR | 阵营名称，必填 |
| `description` | VARCHAR | 阵营简介 |
| `organization_form` / `power_system` / `council_system` | VARCHAR | 政体文本值（兼容旧数据） |
| `organization_form_id` / `power_system_id` / `council_system_id` | BIGINT | 对应政体 DAG 节点 ID，前端弹窗选择后写入 |
| `official_culture_id` | BIGINT NULL | **历史遗留列**，不再由应用层读写；官方文化现由 `t_culture_reference.attitude = 'OFFICIAL'` 表示 |
| `destruction` / `fusion` / `order` / `reason` / `nature` | INT | 五项理念字段（**历史遗留**，保留兼容但不再参与社会发展计算）；`order` 为 SQL 保留字需转义 |
| `created_at` / `updated_at` | DATETIME | 时间戳 |

### 不落库的计算属性

`Faction` 上用 `@TableField(exist = false)` 标记，查询时由 `enrich()` 回填：

- `polityDestruction` / `polityFusion` / `polityOrder` / `polityReason` / `polityNature`：三项政体节点理念值的累加贡献，由 `polityContribution()` 查询 `t_polity_node` 得出；同一节点被多字段引用时只计一次。
- `techIds`：已研发科技 ID 列表（来自 `t_faction_tech`）。
- `techDestruction` / `techFusion` / `techOrder` / `techReason` / `techNature`：五项科技产出加成。
- `valueIds`：所选价值观尺度 ID 列表（来自 `t_faction_value`）。
- `valueDestruction` / `valueFusion` / `valueOrder` / `valueReason` / `valueNature`：所选尺度的五项理念增减；每项尺度自身合计为 0，只重新分配倾向。
- `socialDevelopment`：`getSocialDevelopment()` 计算，等于五项有效理念（政体贡献 + 科技产出 + 价值观增减）之和。

## 接口

| 方法 | 路径 | 请求体 | 说明 |
|---|---|---|---|
| GET | `/api/factions` | — | 列表，按 ID 升序，逐条回填政体贡献与科技字段 |
| GET | `/api/factions/{id}` | — | 详情 |
| POST | `/api/factions` | Faction JSON | 新建；社会发展由所选政体节点与后续科技决定 |
| PUT | `/api/factions/{id}` | Faction JSON | 更新；计算属性不落库，不会覆盖已有科技关联 |
| DELETE | `/api/factions/{id}` | — | 删除阵营并清理 `t_faction_tech` 关联 |
| PUT | `/api/factions/{id}/techs` | `{"techIds":[1,4,5]}` | 设置已研发科技（全量替换） |
| PUT | `/api/factions/{id}/values` | `{"optionIds":[1]}` | 按轴设置价值观选择（只替换提交涉及的轴；空数组清空全部） |
| GET | `/api/factions/{id}/cultures` | — | 查询文化占比、阵营态度与派生主流文化 ID |
| PUT | `/api/factions/{id}/cultures` | `FactionCultureUpdate` | 保存文化占比（合计 100%）与态度，并清理不再开放的价值观轴选择 |
| GET | `/api/factions/{id}/faiths` | — | 查询派系占比、阵营态度与派生主流派系 ID |
| PUT | `/api/factions/{id}/faiths` | `FactionFaithUpdate` | 保存派系占比（合计 100%）与态度（国教至多一个），提交体为 `{faiths:[{sectId,ratio,attitude,note}]}` |

## 业务规则

1. **基础校验**：名称不能为空。表中的五项理念字段为历史遗留，不再校验范围也不参与计算。
2. **研发校验**（`setTechs()`）：按拓扑序深度优先重放所选科技——
   - 科技必须存在；前置科技必须全部在本次选择集合中；成环直接拒绝。
   - 每一步结算前，用「政体贡献 + 先结算科技的产出」检查科技的选择下限（不设上限），不满足返回中文原因。
   - 全部通过后，清空旧关联并按拓扑序重新插入。
3. **价值观校验**（`setValues()`）：所选尺度必须存在且适用于该阵营（通用轴、主流 / 官方文化特有轴或主流 / 国教派系所属信仰的特有轴，两侧取并集），且必须落在主流 / 官方文化与主流 / 国教派系在该轴上允许的档位内（从各自所选档位到中立，多个来源取交集）；同一条轴不能提交两档。支持一次只提交一条轴的选择，仅替换该轴旧记录、其余轴保持不变，供前端点击档位即时保存使用；空列表表示清空全部。尺度本身的五项合计为 0 由价值观模块保证。
4. **删除清理**：删除阵营时先删 `t_faction_tech` 与 `t_faction_value` 记录；删政体节点时由政体模块清空本表的三个 `*_id` 引用（文本值保留以兼容旧数据）；删科技节点 / 价值观轴时由对应模块清空关联。
5. **事务**：新建 / 更新 / 删除 / 设置科技 / 设置价值观均标注 `@Transactional(rollbackFor = Exception.class)`。

## 维护提示

- 社会发展公式集中在 `Faction.getSocialDevelopment()` 与 `polityContribution()`；修改时前端 `FactionView.vue` 的 `polityContribution` computed 必须同步，否则展示与校验会不一致。
- 序列化依赖 `getSocialDevelopment()` 的 getter 推导，不要改成 `@JsonIgnore` 或改字段名。

## 阵营种族构成与种族权利

`FactionRaceController` 提供：

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/factions/{id}/races` | 读取主体/次要种族、占比、各种族权利、预设次要权利、全部可用权利及档位 |
| PUT | `/api/factions/{id}/races` | 保存主体种族（`mainRaceId`/`mainRatio`）与次要种族列表（`minorities`） |
| PUT | `/api/factions/{id}/race-rights` | 保存某种族的权利选择（`raceId`，`choices` 为 rightId→optionId），`raceId=0` 表示预设次要种族权利 |

数据模型：`t_faction_race`（阵营-种族，role=MAIN/MINORITY，ratio）、`t_faction_race_right`（faction_id + race_id + right_id → option_id）。

规则：主体+次要占比之和 ≤ 100，其余为「其他种族」；同一种族不可重复；权利选择须满足解锁链（从根权利出发，只有被已选档位解锁的权利才可配置），档位须归属对应权利。删除阵营时级联清理两张关联表。

## 阵营派系信仰构成

`GET/PUT /api/factions/{id}/faiths` 维护 `t_faction_faith`：一条记录对应一个**派系**（`sect_id`），`faith_id` 为其所属信仰；含 `ratio`（同一阵营合计 100）与 `attitude`（STATE 国教 / RECOGNIZED 认可 / TOLERATED 容忍 / OPPOSED 反对 / BANNED 清除），国教至多一个。主流派系由占比派生（单派系 > 50% 优先，否则同信仰派系合计 > 50% 取最高者），主流派系与国教派系所属信仰的信仰特有轴（`category=FAITH`）对该阵营开放，与文化侧取并集；尺度选择仍与文化侧取交集。变化后由 `FactionValueScopeService.pruneClosedAxes()` / `pruneInvalidValues()` 清理失效轴与越界选择。删除派系时自动解除所有阵营引用并重新校验。

## 阵营文化归属

`GET/PUT /api/factions/{id}/cultures` 管理阵营的文化归属。响应含 `mainCultureId`（派生主流文化 ID）与完整文化条目列表，每条含两个字段：

- **占比 ratio**：0~100 的整数，同一阵营所有文化的占比合计必须**恰好 100%**（空列表允许）；同一种文化不可重复。原 `scale` 规模字段已取消，不再由用户设置。
- **阵营态度 attitude**：`OFFICIAL` 官方文化 / `RECOGNIZED` 认可 / `TOLERATED` 容忍 / `OPPOSED` 反对；官方文化至多一个，可与主流文化相同或不同。
- **主流派生**：某文化与其所有亚文化（`t_culture.parent_id` 父链）的占比合计 > 50% 时，该文化为主流文化；若某个亚文化单独 > 50%，则以该亚文化为主流文化（而非其主文化）。没有任何一方超过半数（例如 50/50）时主流为空。派生结果写回 `t_culture_reference.reference_level` 作为缓存（`MAIN` / `PARTIAL`），历史查询兼容但不再代表用户输入。
- **价值观轴**：通用轴 + 派生主流文化特有轴 + 态度为「官方文化」的特有轴对该阵营开放；认可 / 容忍 / 反对仅作态度记录，不开放轴。
- 保存时会调用 `pruneInvalidCultureValues()`，删除因归属或态度变化而不再开放的轴上的旧选择，避免隐藏选择继续计入社会发展度。文化占比或父子层级变化时同样重算派生主流并清理失效选择。
- 文化页的 `PUT /api/cultures/{id}/references` 可维护占比与说明，重建引用行时会保留原有态度；保存后会校验受影响阵营的占比合计并重算派生主流。仍被阵营引用的文化禁止直接删除，需先在各阵营移除并重新分配占比。

## 阵营外交

`faction_diplomacy_migration.sql` 建立外交基础库与阵营外交关系表，幂等加列 `t_faction.diplomacy_stance_id`（历史阵营默认「和平共处」）。

### 数据模型

| 表 | 说明 |
|---|---|
| `t_diplomacy_stance` | 外交姿态：阵营全局配置，也是影响表分页维度；`factor` 为评价倍率（100 = ×1.0）。种子 8 项：和平共处 / 霸权主义 / 扩张主义 / 孤立主义 / 恃强凌弱 / 贸易至上 / 乐于合作 / 涤净宇内 |
| `t_diplomacy_attitude` | 外交态度：阵营对目标阵营的态度，影响表纵轴；`weight` 为影响倍率（可为负）。种子 6 项：稳固同盟 / 友好合作 / 漠不关心 / 谨慎提防 / 强权欺凌 / 公开敌对；可增删改 |
| `t_diplomacy_impact` | 固定外交影响（触发条件），影响表横轴，只读；种子 10 项：相同最高社会理念 / 相对最高社会理念优势 / 相同主流文化 / 相同官方文化 / 相同主流信仰 / 相同国教 / 对方国教被我方国教宣布为异端 / 我方信仰遭对方压制 / 对方社会发展度高于我方 / 对方社会发展度低于我方 |
| `t_diplomacy_matrix` | 姿态 × 态度 × 影响的评价增减值（-100~100），唯一键 `(stance_id, attitude_id, impact_id)`；默认值 = `ROUND(影响基础值 × 态度倍率 × 姿态倍率)`，单元格可单独覆盖 |
| `t_faction_diplomacy` | 单向关系（我方 → 对方）：`attitude_id` 本方态度、`evaluation` 本方评价、`note` 备注；唯一键 `(faction_id, target_faction_id)` |
| `t_diplomacy_action` | 外交互动库：宣称友谊 / 宣称宿敌 / 保障独立 / 派遣使者 / 外交羞辱 / 改善关系 / 损害关系 / 签订贸易协定 / 文化交流 / 宗教谴责共 10 项，`value` 为互动基础增减，按 `sort_order` 展示 |
| `t_diplomacy_action_matrix` | 姿态 × 态度 × 互动的评价增减值（-100~100），唯一键 `(stance_id, attitude_id, action_id)`；默认值 = `ROUND(互动基础值 × 态度倍率 × 姿态倍率)`，单元格可单独覆盖 |
| `t_faction_diplomacy_action` | 单向互动记录（我方 → 对方）：`action_id`、`value` 发起时互动表快照、`note` 备注；可撤销，删除外交关系或阵营时一并清理 |

建立关系时成对写入正反向两条记录；删除时成对清理。默认姿态「和平共处」与默认态度「漠不关心」禁止删除；新增姿态 / 态度会自动补齐影响表与互动表单元格，删除其他姿态 / 态度时会清理两张表中的对应单元格，并把引用该态度的关系置为未指定。互动仅对已建交阵营发起，不能对自己发起，且只影响我方评价，不写入对方记录。

### 评价规则

- 取我方 `diplomacy_stance_id` 对应姿态下的影响表，对我方态度行中已触发影响的列求和，再加上未撤销外交互动的增减快照，截断到 `-100~100`。
- 五级映射：≤-60 敌对 / -59~-20 恶劣 / -19~19 中立 / 20~59 良好 / ≥60 友善。
- 外交互动是主动行为：发起时按我方当前姿态与对该阵营的态度查询外交互动表，把取到的数值写成快照；未手调时默认按互动基础值 × 态度倍率 × 姿态倍率计算。后续修改互动表或姿态 / 态度倍率不会改写历史互动，撤销记录后评价自动回落。
- 触发条件按双方当前数据实时判定：五项有效理念（政体 + 科技 + 价值观）的最高项相同 / 相对优势；主流文化相同；官方文化有交集；主流派系所属信仰相同；国教派系相同；我方国教派系已把对方国教派系标记为异端（我方国教为正统或分歧 ≥ 50）；对方把我方信仰列为反对 / 清除；对方社会发展度（五项有效理念合计）高于或低于我方（两者互斥，默认 -8 / +8，单元格仍可由姿态与态度调整）。
- 评价在关系查询时实时重算并回显，未建立关系的阵营也返回预测评价；关系写入时同步回写 `evaluation` 字段。

### 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/diplomacy/bootstrap` | 一次性取得姿态 / 态度 / 固定影响 / 外交互动库 |
| GET / POST / PUT / DELETE | `/api/diplomacy/stances` | 外交姿态 CRUD；新增姿态自动生成整套默认影响表 |
| GET / POST / PUT / DELETE | `/api/diplomacy/attitudes` | 外交态度 CRUD；新增态度在所有姿态下补默认行 |
| GET | `/api/diplomacy/impacts` | 固定影响列表（只读） |
| GET | `/api/diplomacy/actions` | 外交互动库列表（只读，随 bootstrap 也可取得） |
| GET | `/api/diplomacy/matrix?stanceId=` | 某姿态影响表；未手调单元格返回默认计算值 |
| PUT | `/api/diplomacy/matrix/cell` | `{stanceId,attitudeId,impactId,value}`，单格覆盖（-100~100） |
| POST | `/api/diplomacy/matrix/{stanceId}/reset` | 恢复该姿态默认影响表 |
| GET | `/api/diplomacy/action-matrix?stanceId=` | 某姿态外交互动表；未手调单元格返回默认计算值 |
| PUT | `/api/diplomacy/action-matrix/cell` | `{stanceId,attitudeId,actionId,value}`，单格覆盖（-100~100） |
| POST | `/api/diplomacy/action-matrix/{stanceId}/reset` | 恢复该姿态默认互动表 |
| GET | `/api/factions/{id}/diplomacy/relations` | 与其余阵营的关系 + 预测评价 + 触发明细 |
| POST | `/api/factions/{id}/diplomacy/relations` | `{targetFactionId,attitudeId,note}`，建立双向关系 |
| PUT | `/api/factions/{id}/diplomacy/relations/{targetId}` | 更新本方态度与备注（不影响对方记录） |
| DELETE | `/api/factions/{id}/diplomacy/relations/{targetId}` | 删除双方关系及双方之间的互动记录 |
| POST | `/api/factions/{id}/diplomacy/relations/{targetId}/actions` | `{actionId,note}` 发起单向互动，返回最新关系列表与评价 |
| DELETE | `/api/factions/{id}/diplomacy/relations/{targetId}/actions/{recordId}` | 撤销本方发起的一条互动，返回最新关系列表与评价 |
| PUT | `/api/factions/{id}/diplomacy/stance` | `{stanceId}` 设置阵营外交姿态 |

删除阵营时由 `FactionServiceImpl.delete()` 清理该阵营参与的全部外交关系与互动记录。态度倍率变更不会覆盖已手调单元格，如需重算可在影响表页显式「恢复默认」。

## 阵营联盟

`alliance_migration.sql` 建立联盟、成员、目的库、团结度条目库、联盟原则库、理念选择、自定义团结度条目与联盟规则八张表；`alliance_purpose_cohesion_modifier_migration.sql` 增加目的对团结度条目的百分比修正表；`alliance_purpose_level_effect_migration.sql` 增加目的按等级产生的五项社会理念可编辑配置；`alliance_cohesion_rule_migration.sql` 给非自定义团结度条目增加基础值与特有计算规则；`alliance_value_consistency_migration.sql` 增加第七项「价值观一致性」并为已有联盟补齐中立价值观选择。按 code 幂等写入 5 项目的、7 项团结度条目与 6 项联盟原则。

- **目的**：军事同盟、商贸联合、神圣契约、研究合作、至高秩序等，可自定义新增。一个联盟可有多个目的；一个阵营不可加入两个含相同目的的联盟。目的现由「联盟目的库」管理，可新增、改名与排序；原「对应社会理念」字段已不再使用，历史列保留兼容但不再必填。代号规范为大写字母 / 数字 / 下划线且不超过 40 字符，修改代号会级联更新联盟与理念限制中的引用。被联盟采用的目的禁止删除；删除未被采用的目的时会同步移除理念限制中的该代号（限制清空后视为不限目的）。
- **团结度**：文化一致性 / 信仰一致性 / 种族一致性 / 理念相近度 / 外交互信 / 规模可控度 / 价值观一致性七项得分之和，再叠加自定义条目增减；单项与总分都只设下限 0、不设 100 上限，等级门槛仍为 40 / 60 / 75 / 90。七项非自定义条目各保存 `base_value`（≥0）与 `rule_config` 特有规则，可通过 `PUT /api/alliances/cohesion-items/{id}/rule` 编辑并立即重算全部联盟；前六项默认基础值为 30 / 30 / 30 / 35 / 30 / 50（由 `alliance_cohesion_base_halved_migration.sql` 幂等下调，自定义值不覆盖），价值观一致性默认基础值为 15：
  - 文化一致性：每多一种主流文化按配置减少基础值，亚文化按「减少值 × 亚文化比例」计入。
  - 信仰一致性：每多一个主流派系按配置减少，成员派系间每对「异端」关系额外减少。
  - 种族一致性：每多一个主体种族按配置减少，亚种按「减少值 × 亚种比例」计入。
  - 理念相近度：一对阵营最高社会理念相同则增加，最高理念不同（相对最高理念）则减少；无明确最高理念不参与。
  - 外交互信：按成员之间有向外交态度的影响值取平均，`-50~50`；未建立关系按「漠不关心」0 计。
  - 规模可控度：除首个成员外，每多一个成员按其当前时代增减对应基础值（`-50~50`，负数表示增加），时代为部落 / 城邦 / 帝国 / 工业 / 界域。时代口径与阵营页一致，由政体 + 科技 + 价值观 + 已入库的联盟加成推导；联盟加成只读取已存等级，不触发重算。
  - 价值观一致性：逐成员、逐价值观轴比较阵营所选尺度与联盟尺度的档位差（极端A / 一般A / 中立 / 一般B / 极端B 五档），偏离 1 / 2 / 3 / 4 档分别扣 0 / 0 / 1 / 2 分后全部累加；成员未选择该轴时不参与比较。
- **目的修正与衰减**：每个目的可对七项非自定义条目分别设置 `-50~50` 百分比。多目的联盟不再把各目的增长简单累加：每个条目只取联盟首个目的在该条目上的修正作为增长基准，正向修正按目的数量衰减（1 目的 ×100%、2 目的 ×90%、3 目的 ×80%、4 目的 ×70%、5 目的及以上 ×60%），再按「基础分 ×（1 + 有效百分比）」计算并截断到下限 0；后续目的只展示百分比，不抬高任何单项条目。负向修正不属于增长，保持原值。界面展示时进度条按 100 分封顶，分数仍按原值显示（例如 189 分显示为 189/100），不影响计算与等级判定。
- **等级**：团结度 `<40 / 40~59 / 60~74 / 75~89 / ≥90` 对应 1~5 级。联盟目的库为每项目的保存 1~5 级、五项社会理念数值；联盟按当前等级读取各项目的对应配置并逐目的累加到全体成员。旧规则「等级 × 2 对应理念」仅在迁移时作为内置五项的默认值，新增目的默认五级加成为全 0，之后均可在目的库自由编辑（单项 `-50~50`）。
- **原则槽位**：2 级起开放，每升 1 级增加 1 个，最多 4 个。联盟原则为全局库，每项有 5 级文字效果。
- **理念目的限制**：`t_alliance_ideology.purpose_codes` 保存该理念适用的联盟目的代号数组，空数组表示不限目的；只有联盟已采用的目的与限制有交集时才可设置该理念。六个种子理念分别限定为关税减免→商贸联合、学者居留→研究合作、神职优待→神圣契约、联合军演→军事同盟、资源共享→商贸/军事/研究、法制统一→至高秩序/商贸。修改联盟目的、设置理念、修改理念限制三处都会校验，避免已配置理念失效。
- **规则**：纯文字条目；自定义团结度条目增减范围 `-50~50`。
- **联盟价值观**：在联盟管理编辑页「联盟原则」下方，以卡牌展示通用价值观轴与已采用目的对应的 `ALLIANCE_PURPOSE` 特有轴，一条轴选一档并自动保存；新建联盟、修改联盟目的、补交缺失选择时都默认选中中立档。保存于 `t_alliance_value_selection`（唯一键 `(alliance_id, axis_id)`）。这些选择不再只用于展示：它们作为「价值观一致性」条目的基准参与团结度计算，但仍不影响等级门槛、原则槽位与五项社会理念加成。联盟修改目的时会清理不再适用的轴选择并补齐新轴中立；删除价值观轴或联盟时同步清理选择。**加入联盟的成员阵营**也会获得该联盟目的对应的 `ALLIANCE_PURPOSE` 轴，与通用 / 文化 / 信仰特有轴一起出现在阵营页；阵营价值观保存按同一套范围校验。阵营退出联盟、所属联盟取消目的或联盟解散时，后端会清理其在这类轴上已失效的选择并重算相关联盟。

团结度计算刻意不把联盟原则加成计入「理念相近度」，避免加成与团结度互相追逐；阵营基础理念仍由政体、科技与价值观贡献，联盟加成作为独立计算属性叠加到五项有效理念与社会发展度。阵营被删除时，其发起的联盟整体解散，其加入的其他联盟会移除成员并重算团结度。

`alliance_seed_migration.sql` 提供四组示例联盟：星界法典同盟（秩序 + 理性）、苍焰防御协定（军事）、焚林再造圣约（神圣）、森辉商贸联合（商贸 / 自然）。各阵营参与的目的互不重复，符合目的去重规则。

| 方法 | 接口 | 说明 |
| --- | --- | --- |
| GET | `/api/alliances/bootstrap` | 一次性取得目的、团结度条目、原则库与联盟列表 |
| GET / POST / PUT / DELETE | `/api/alliances` | 联盟 CRUD；创建时发起阵营自动成为成员 |
| POST / DELETE | `/api/alliances/{id}/members` | 加入 / 退出联盟；退出时校验发起阵营不可退出 |
| POST | `/api/alliances/recalculate` | 按最新阵营数据重算全部联盟团结度与等级 |
| GET / POST / PUT / DELETE | `/api/alliances/purposes[/{id}]` | 联盟目的库 CRUD；改代号级联更新引用，删目的前校验是否被联盟采用 |
| PUT | `/api/alliances/purposes/{id}/modifiers` | 全量保存某目的对七项非自定义团结度条目的百分比；保存后重算采用该目的的联盟 |
| PUT | `/api/alliances/purposes/{id}/level-effects` | 全量保存某目的 1~5 级的五项社会理念加成；联盟实际加成按当前等级读取 |
| GET / POST / PUT / DELETE | `/api/alliances/ideologies` | 联盟原则库 CRUD |
| POST | `/api/alliances/{id}/ideologies` | 整表保存联盟原则与等级，校验等级槽位 |
| GET | `/api/alliances/{id}/value-axes` | 联盟可选价值观轴（通用 + 已采用目的的特有轴，含五档尺度） |
| POST | `/api/alliances/{id}/values` | 整表保存联盟价值观，一条轴一档；校验轴适用性、尺度归属与单轴唯一性 |
| POST / PUT / DELETE | `/api/alliances/{id}/factors` | 自定义团结度条目 CRUD，变更后立即重算 |
| POST / PUT / DELETE | `/api/alliances/{id}/rules` | 联盟规则 CRUD |
