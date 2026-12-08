# 信仰模块（后端）

参考 CK3 宗教系统，管理世界中的**信仰**与其下的**派系**：

- **信仰**：持有基础设定与全局经典引用；一个信仰可拥有多个派系。
- **派系**：从属于信仰，持有认可经典、派系组织（派系目标 / 组织方式 / 礼仪戒律 / 生活方式）、美德与罪恶、价值观选择；创建派系时可复制现有派系的派系组织、美德 / 罪恶与价值观。
- 派系创建时默认认可所属信仰的经典，此后独立维护；可从全局经典库任意增删，包括信仰未收录的著作，并支持一键重置为信仰当前清单。
- **派系关系**：任意两个派系之间维护一份无方向关系，含 0~100 的分歧度与外交态度（结盟 / 友好 / 容忍 / 冷漠 / 敌对 / 异端）。同信仰且分歧度 ≥ 50 时才可标为异端（正统派系可直接认定）；同信仰内一方独占的非本信仰经典（异典）会大幅拉高分歧度，首部即达异端门槛，派系组织选项差异另有少量分歧。
- **正统派系**：每个信仰至多一个，设置时自动清除同信仰其他派系的标记。正统派系发出的全部六种外交态度都会对该派系与同信仰其他派系的分歧度产生全局百分比修正：结盟 -40% / 友好 -30% / 容忍 -25% / 冷漠 0% / 敌对 +15% / 异端 +25%（双方叠加，截断到 ±50%）；普通派系之间的态度只作本地记录。
- 信仰经典来自全局经典库，一部经典可包含多个来自全局理念库的理念，同一理念可被多部经典引用。

## 数据表

迁移脚本：`db/faith_migration.sql` → `db/faith_advanced_migration.sql` → `db/faith_classic_library_migration.sql` → `db/faith_deity_removal_migration.sql` → `db/faith_ideal_library_migration.sql` → `db/faith_ideal_effect_migration.sql` → `db/faith_sect_migration.sql` → `db/faith_sect_classic_migration.sql` → `db/faith_organization_category_migration.sql` → `db/faith_doctrine_group_migration.sql` → `db/faith_sect_relation_migration.sql` → `db/faith_sect_external_classic_migration.sql` → `db/faith_sect_doctrine_divergence_migration.sql` → `db/faith_sect_seed_migration.sql` → `db/faith_sect_orthodoxy_migration.sql` → `db/faith_sect_trait_migration.sql`（均幂等，可重复执行；加列用 `INFORMATION_SCHEMA` 判定，种子按业务键去重）。派系迁移建 `t_faith_sect`，把派系组织 / 价值观 / 阵营引用从信仰迁到派系，并把旧分支信仰转成派系；信仰特有价值观轴仍归信仰，派系沿用。认可经典迁移建 `t_faith_sect_classic_link`，首次执行时按所属信仰的经典清单回填，重复执行不会覆盖派系独立编辑。分类迁移把历史八个子分类收敛为 GOAL / ORGANIZATION / RITUAL / LIFESTYLE 四类，并保留组内原有顺序。分组迁移新增 `t_faith_doctrine_group` 并给选项加 `group_id`，形成**大类 → 分组 → 选项**三级结构（如生活方式 → 婚姻制度 → 一夫一妻），历史选项按原子类归入默认分组。美德 / 罪恶迁移新建 `t_faith_sect_trait`，以角色特质为来源，按 `VIRTUE` / `VICE` 分类，唯一键 `sect_id + trait_id` 防止重复引用。

| 表 | 说明 |
|---|---|
| `t_faith` | 信仰主表：`code / name / faith_type / description / origin / region / symbol`（`parent_id` 为历史分支字段，已不再使用） |
| `t_faith_sect` | 派系表：`faith_id / code / name / description / origin / region / symbol / sort_order` |
| `t_faith_classic` | 全局经典库：`title / category / author / era / language / summary / excerpt / sort_order`，类别含经文 / 注疏 / 史传 / 仪轨 / 戒律 / 其他；同一著作只存一条 |
| `t_faith_classic_link` | 信仰-经典引用：`faith_id / classic_id / sort_order`（`faith_id + classic_id` 唯一） |
| `t_faith_sect_classic_link` | 派系认可经典引用：`sect_id / classic_id / sort_order`（`sect_id + classic_id` 唯一，与信仰经典互不影响） |
| `t_faith_ideal` | 全局理念库：`code / category / name / description / effects / destruction / fusion / order / reason / nature / sort_order`，五项各在 -5~5 且合计为 0 |
| `t_faith_classic_ideal` | 经典-理念多对多关联：`classic_id / ideal_id / sort_order` |
| `t_faith_doctrine_group` | 派系组织分组：`code / category / name / description / sort_order`；位于大类与选项之间，可独立增删改（如 `MARRIAGE_RULES` 婚姻制度） |
| `t_faith_doctrine` | 全局派系组织**选项**库：`code / group_id / category / name / description / effects / sort_order`；`category` 随所属分组派生，仅允许 `GOAL` 派系目标 / `ORGANIZATION` 组织方式 / `RITUAL` 礼仪戒律 / `LIFESTYLE` 生活方式（表名沿用历史命名） |
| `t_faith_doctrine_link` | 派系与派系组织的多选关联（复合主键 `sect_id + doctrine_id`，`faith_id` 为兼容字段） |
| `t_faith_value` | 派系价值观选择：`sect_id / axis_id / option_id`（复合主键，`faith_id` 为兼容字段） |
| `t_faction_faith` | 阵营派系构成：`faction_id / faith_id / sect_id / ratio / attitude / reference_level / note` |
| `t_faith_sect_trait` | 派系美德 / 罪恶：`sect_id / trait_id / trait_kind / sort_order`，`trait_id` 引用 `t_character_trait`，`trait_kind` 取 `VIRTUE` / `VICE`（`sect_id + trait_id` 唯一） |
| `t_faith_sect_relation` | 派系关系：`sect_a_id / sect_b_id`（无方向，a < b，联合唯一）、`divergence`（含正统修正）与 `divergence_base / orthodox_modifier`、`divergence_faith / divergence_classic / divergence_external / divergence_doctrine / divergence_value` 五项拆分、`attitude / note` |

种子：3 个示例信仰，每个信仰 4 个派系（1 个默认 + 3 个差异化示例）、28 条派系组织、2 条信仰特有价值观轴（`FAITH_ORTHODOXY`、`FAITH_ZEAL`）；理念库初始 50 条理念与 46 条经典-理念关联。示例派系由 `faith_sect_seed_migration.sql` 按信仰与业务 code 幂等写入，各自拥有不同的认可经典、派系组织与价值观组合（如星辰秘仪的星算师团 / 夜巡秘会 / 星辉守誓者）。神祇谱系功能已移除。

## 业务规则

- 信仰类型限 `MONOTHEISM / POLYTHEISM / PANTHEISM / ATHEISM / AGNOSTICISM / OTHER`。
- 信仰详情回填经典 ID 与完整经典；派系详情回填认可经典 ID / 完整经典（含理念与叠加影响）、派系组织选项 ID / 完整选项（含 `groupId / groupName`）、axisId→optionId 选择及**含五档尺度**的可用轴。
- 派系创建 `POST /faith-sects/faiths/{faithId}?sourceSectId=...`：不传来源时复制该信仰的第一个派系，传 ID 时复制指定派系的派系组织与价值观；基础信息复制后独立编辑。认可经典始终以**所属信仰当前清单**初始化，不从来源派系复制。
- 派系组织为三级结构：大类（四类）→ 分组（可增删改，如婚姻制度）→ 选项（可增删改，如一夫一妻）。分组与选项代号各自唯一；新建选项必须指定分组，分类由分组派生（未传分组时兼容旧接口，落入该大类第一个分组）。删除分组会级联删除其全部选项与派系引用，删除选项只清理该选项引用；上下移分别在同一大类的分组间、同一分组的选项间交换相邻位置。
- 经典库 / 理念库可独立 CRUD；经典与派系组织、经典与理念均整体重写（提交 ID 须存在、去重）。每条理念五项增减各在 -5~5 且合计为 0；经典列表、信仰详情与派系详情均回填 `idealEffects`（所含理念逐项累加）。
- 派系认可经典走 `PUT /faith-sects/{id}/classics`（整体重写，可含信仰未收录的经典）；`POST /faith-sects/{id}/classics/reset` 重置为信仰当前经典。信仰修改经典不联动派系，删除全局经典会同时清理信仰与派系引用。
- 派系保存组织选择走 `PUT /faith-sects/{id}/doctrines`（整体重写）；价值观走 `PUT /faith-sects/{id}/values`，轴须为启用的 `COMMON` 或 `FAITH` 且 `faith_id` 等于该派系所属信仰，尺度须属于该轴，`optionId=null` 表示清除。修改后调用 `FactionValueScopeService.pruneForSect()` 清理引用该派系的阵营越界选择。
- 派系美德 / 罪恶走 `PUT /faith-sects/{id}/traits`，提交 `{"virtueTraitIds":[...],"viceTraitIds":[...]}` 整体重写。特质来自角色特质全局库，两类各最多 7 项，同一特质不能同时作为美德与罪恶，提交 ID 须存在；派系详情回填 `virtueTraitIds` / `viceTraitIds` 与完整特质 `virtues` / `vices`。复制派系时一并复制两类特质；删除派系或角色特质时清理引用。
- 派系关系走 `PUT /faith-sects/{id}/relations`，提交 `{"targetSectId":2,"attitude":"HOSTILE","note":"..."}`，不存在则新建，已存在则更新；`sect_a_id < sect_b_id`，双方共用一条记录。不能与自己建立关系，重复目标按同一条记录处理。
- **分歧度算法**：从属信仰不同计 40；认可经典按集合 Jaccard 距离（交集 / 并集）最高 30，双方都未认可经典时为 0；**异典分歧**仅在同信仰时生效，统计「一方持有、对方不持有、且所属信仰经典清单未收录」的经典，首部 50 分、之后每部 +10、最高 70（双方都持有或正典清单内的经典不计）；派系组织选项按双方选项集合的 Jaccard 距离最高 10；价值观仅在双方都选过档的共同轴上比较：先把档位序号距离按选项数归一化，再**取平方**后求平均，最高 30；五档下相邻档仅约 2 分、相隔两档约 8 分、极端对立满分 30，贴近时分歧很小、两极对立才大量分歧。五项相加截断到 0~100 得到 `divergence_base`，并把五项拆分落库供界面展示。若双方同信仰，再按正统派系对双方分别作出的外交态度累加百分比修正（结盟 −40、友好 −30、容忍 −25、冷漠 0、敌对 +15、异端 +25，合计截断到 −50~+50），最终分歧 `divergence = round(divergence_base × (100 + orthodox_modifier) / 100)`，截断到 0~100；跨信仰不叠加该修正。派系认可经典 / 组织 / 价值观变更后立即重算涉及该派系的全部关系；正统标记或相关外交态度变动后重算该信仰内全部关系；信仰正典清单、全局组织选项或分组变化也会触发全量重算，也可手动调用 `POST /faith-sects/relations/recalculate`。
- **异端规则**：`attitude=HERETICAL` 要求双方同属一个信仰且基础分歧度 ≥ 50，否则返回 400；正统派系可越过分歧门槛直接认定。普通关系在分歧度下降到 50 以下时自动降级为 `INDIFFERENT`，正统派系的认定不自动降级。界面中不满足条件的派系不可选「异端」。删除派系会清理其全部关系。
- **正统规则**：`PUT /faith-sects/{id}/orthodox` 提交 `{"orthodox":true/false}`；设为正统时自动清除同信仰其他派系的 `is_orthodox`。正统标记变化、正统派系外交关系增删改均即时重算同信仰分歧度；删除正统派系后修正自动撤销。
- 删除信仰会先检查角色引用：若仍被角色选为信仰（角色 `faith_id`）则拒绝删除并提示先在角色页改选或清空；无引用时才级联删除其所有派系，清理阵营引用、派系组织 / 经典 / 价值观关联；删除派系只清理自身引用。

## 阵营联动

- `t_faction_faith` 的一条记录对应一个**派系**，`faith_id` 为其所属信仰；通过 `GET/PUT /api/factions/{id}/faiths` 维护。占比合计必须为 100，国教（STATE）至多一个。
- 主流派系按占比派生：单个派系 > 50% 直接为主流；同一信仰下的派系合计 > 50% 时，取其中占比最高者为主流。
- 阵营可用轴 = 通用轴 + 主流 / 官方文化特有轴 + **主流 / 国教派系所属信仰的特有轴**（两侧取并集）；被清除（BANNED）的派系不参与。
- 阵营可选档位 = 主流 / 官方文化与主流 / 国教派系在每条轴上选择的「该档位 → 中立」范围的**交集**；越界选择由 `setValues()` 拒绝（400）并在归属 / 尺度变化时自动清理。

## REST 接口

基地址 `/api/faiths`（信仰 / 派系组织库 / 经典库 / 理念库）与 `/api/faith-sects`（派系）。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/faiths` | 信仰列表（含经典计数与派系列表，供树状展示） |
| GET | `/faiths/{id}` | 信仰详情（含经典与派系列表） |
| POST | `/faiths` | 新建信仰，同时创建默认派系 |
| PUT / DELETE | `/faiths/{id}` | 更新 / 删除信仰（有角色引用时拒绝，否则级联派系） |
| GET | `/faith-sects` | 全部派系（含所属信仰名称、派系组织与认可经典数量） |
| GET | `/faith-sects/by-faith/{faithId}` | 某信仰下的派系 |
| GET | `/faith-sects/{id}` | 派系详情（认可经典、派系组织、美德与罪恶、价值观、可用轴） |
| POST | `/faith-sects/faiths/{faithId}?sourceSectId=` | 创建派系（可复制来源） |
| PUT / DELETE | `/faith-sects/{id}` | 更新 / 删除派系 |
| PUT | `/faith-sects/{id}/classics` | 重写派系认可经典（`[1,2,3]`） |
| POST | `/faith-sects/{id}/classics/reset` | 重置为所属信仰当前经典清单 |
| PUT | `/faith-sects/{id}/doctrines` | 重写派系组织（`[1,2,3]`） |
| PUT | `/faith-sects/{id}/traits` | 重写派系美德 / 罪恶：`{"virtueTraitIds":[1,2],"viceTraitIds":[3]}` |
| GET | `/faith-sects/{id}/axes` | 派系可用轴（通用 + 所属信仰特有，含五档尺度） |
| PUT | `/faith-sects/{id}/values` | 设置派系在一条轴上的选择 |
| PUT | `/faith-sects/{id}/orthodox` | 设置 / 取消正统派系：`{"orthodox":true}`（单信仰唯一） |
| GET | `/faith-sects/{id}/relations` | 派系关系列表（按当前派系视角回填对方信仰/派系、分歧度拆分、异端标记） |
| PUT | `/faith-sects/{id}/relations` | 新建 / 更新关系：`{"targetSectId":2,"attitude":"HOSTILE","note":"..."}` |
| DELETE | `/faith-sects/{id}/relations/{targetSectId}` | 删除与目标派系的关系 |
| POST | `/faith-sects/relations/recalculate` | 全量重算分歧度 |
| GET / POST / PUT / DELETE | `/faiths/doctrine-groups[/{id}]` | 派系组织分组 CRUD（大类 → 分组） |
| PUT | `/faiths/doctrine-groups/{id}/move?direction=up\|down` | 同大类内上移 / 下移分组 |
| GET / POST / PUT / DELETE | `/faiths/doctrines[/{id}]` | 派系组织选项 CRUD（提交 `groupId`） |
| PUT | `/faiths/doctrines/{id}/move?direction=up\|down` | 同分组内上移 / 下移选项 |
| GET / POST / PUT / DELETE | `/faiths/classics[/{id}]` | 全局经典库 CRUD |
| GET / PUT | `/faiths/{id}/classics` | 信仰经典引用 |
| GET / POST / PUT / DELETE | `/faiths/ideals[/{id}]` | 全局理念库 CRUD |
| GET / PUT | `/faiths/classics/{id}/ideals` | 经典所含理念 |

旧的分支信仰接口 `POST /api/faiths/{id}/branch`、信仰派系组织 / 价值观接口 `PUT /api/faiths/{id}/doctrines`、`GET /api/faiths/{id}/axes`、`PUT /api/faiths/{id}/values` 已下线（返回 404）；神祇谱系接口同样已下线。

阵营侧：`GET/PUT /api/factions/{id}/faiths`，提交体为 `{"faiths":[{"sectId":1,"ratio":100,"attitude":"STATE"}]}`。

统一返回体 `Result`（code=200 成功），参数错误抛 `IllegalArgumentException` → 400。前端页面见 [前端信仰模块文档](../../../frontend/docs/faith/README.md)。
