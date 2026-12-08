# 科技树模块（后端）

管理多张 DAG 科技树标签卡及其节点设计、阵营研发校验。每张标签卡是一张独立画布（如「基础科技」「战争」「探索」），节点只属于一张卡且前置必须在同卡内；每个节点的五项理念产出各为 0~10 点、合计不限（种子节点仍按合计 2 配置），并可设置阵营理念的选择限制（如「毁灭 ≥ 10」）。

节点另带**时代字段**：所属时代为部落 / 城邦 / 帝国 / 工业 / 界域之一，对应发展度区间 0~20 / 21~40 / 41~60 / 61~80 / 81 以上；研发时阵营当前时代（由社会发展度推导）须不低于节点时代。存量 200 个节点按 DAG 层级对应五个时代（第 1~5 层依次为部落 / 城邦 / 帝国 / 工业 / 界域），界域节点前置指向本树工业节点。选择限制按五项理念各自独立设置（0~200，留空不限），合计不限。详见 [时代体系](../era/README.md)。

## 相关文件

| 文件 | 职责 |
|---|---|
| `controller/TechNodeController.java` | `/api/tech/nodes` 路由（支持 `treeId` 过滤） |
| `controller/TechTreeController.java` | `/api/tech/trees` 标签卡路由 |
| `service/TechTreeService.java` / `impl/TechTreeServiceImpl.java` | 标签卡 CRUD、名称唯一、删除时迁移节点 |
| `service/TechNodeService.java` / `impl/TechNodeServiceImpl.java` | 节点校验、同卡前置、无环检查、删除清理（含操典 / 图纸的科技解锁需求）、跨卡迁移 |
| `entity/TechTree.java` | 标签卡实体（名称 / 说明 / 主题色 / 展示顺序） |
| `entity/TechNode.java` | 节点实体，`treeId` 归属标签卡，`treeName` 仅展示；含 `effect(i)` / `minLimit(i)` / `maxLimit(i)` |
| `entity/FactionTech.java` | 阵营-科技关联实体（复合主键） |
| `mapper/TechNodeMapper.java` / `mapper/FactionTechMapper.java` / `mapper/TechTreeMapper.java` | 数据访问 |

## 数据表

`tech_tree_migration.sql` 建 `t_tech_node` 与 `t_faction_tech`，预置 16 个示例科技（含分叉、汇聚与上下限限制）；`tech_tree_branch_migration.sql` 建 `t_tech_tree` 标签卡表、给节点加 `tree_id`，历史节点归入默认「基础科技」，并预置「战争」「探索」两张空卡；`ideology_tech_tree_migration.sql` 删除「基础科技」下原有 16 个旧节点及其阵营研发引用，并按社会理念新建 20 张标签卡（5 个单一理念各 2 组、10 种两两组合各 1 组），每组一张深度为 4 的 DAG（10 节点，产出合计 2 点）；标签卡与节点均用短名（如「征伐」「共生」，节点如「石刃打磨」），不带社会理念 / 科技组前缀。`tech_tree_ideology_branch_migration.sql` 在这 20 张卡内原地升级种子节点结构：保留节点 ID（阵营研发引用不受影响），把 10 个通用节点改成具体科技名，形成「纯理念主干 + 异理念分支」的 DAG；该脚本同样幂等，只按每卡前 10 个种子节点定位，用户新增的节点不受影响。三个旧脚本均幂等，且只按历史名称 / 标签卡名判重，不覆盖用户后续编辑。`tech_node_description_migration.sql` 把 200 个种子节点的说明与 20 张标签卡的说明统一改为解释各自名称本身含义的内容（按标签卡名 + 节点名定位，幂等覆盖）。

### `t_tech_tree`（标签卡）

| 字段 | 说明 |
|---|---|
| `id` / `name` | 主键、名称（全局唯一） |
| `description` / `color` / `sort_order` | 说明、主题色、展示顺序 |

### `t_tech_node`

| 字段组 | 字段 | 说明 |
|---|---|---|
| 基础 | `id` / `tree_id` / `name` / `description` / `pre_ids` | 主键、所属标签卡 ID、名称、说明、前置科技 ID 的 JSON 数组（DAG 边，仅同卡节点） |
| 产出 | `destruction` / `fusion` / `order` / `reason` / `nature` | 五项产出，各 **0~10**，合计不限 |
| 限制 | `min_*`（5 项） | 选择该科技时阵营有效理念必须达到的下限，`NULL` 表示不限。范围 0~200；不设上限 |

### `t_faction_tech`

复合主键 `(faction_id, tech_id)`，附带 `created_at`。记录每个阵营已研发的科技。

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/tech/trees` | 全部标签卡（按展示顺序） |
| GET | `/api/tech/trees/{id}` | 标签卡详情 |
| POST | `/api/tech/trees` | 新增标签卡 |
| PUT | `/api/tech/trees/{id}` | 更新标签卡 |
| DELETE | `/api/tech/trees/{id}?targetTreeId=` | 删除标签卡；`targetTreeId` 为卡下节点的迁移目标，不可为自身 |
| GET | `/api/tech/nodes?treeId=` | 全部节点，或按标签卡过滤 |
| GET | `/api/tech/nodes/{id}` | 节点详情 |
| POST | `/api/tech/nodes` | 新增节点（未给 `treeId` 时归入首张卡） |
| PUT | `/api/tech/nodes/{id}` | 更新节点（可改 `treeId` 迁移到其他卡） |
| DELETE | `/api/tech/nodes/{id}` | 删除节点 |

阵营研发入口在阵营模块：`PUT /api/factions/{id}/techs`。

## 业务规则

### 社会理念种子科技组

- 标签卡名称使用短名：单一理念各 2 组为征伐 / 熔铸、融汇 / 同化、律令 / 营造、研析 / 机巧、农事 / 医术；两两组合各 1 组为狂热、礼法、清明、和谐、野性、铁律、会通、循常、锐断、共生。
- 每卡 10 个节点改为具体科技名（无科技组前缀，如「石刃打磨」「菌根共生」），不再是「启蒙 / 研习 / 专精 / 精通」通用占位名。
- **说明文案约定**：`description` 解释科技名称所指的具体内容（如「石刃打磨」说明石片如何被加工成刃），不写「主干 / 分支」结构位置、理念产出数值等元信息。此约定适用于所有模块后续生成的说明字段。
- **主干**节点（序号 1 / 2 / 4 / 7）产出与本卡社会理念完全一致：单一理念卡为主理念 +2，组合卡为两理念各 +1；**分支**节点产出其他理念组合（如「征伐」卡可出现毁灭 +1 自然 +1 的「诱敌纵深」，「共生」卡可出现自然 +2 的「蜂媒授粉」、融合 +2 的「共生契约」）。种子节点五项产出合计均为 2，但规则已放开合计限制，可自由分配单项 0~10 点。
- DAG 仍为 4 层、10 节点，但四种拓扑轮换（分叉 / 汇聚 / 跨层依赖位置不同）；前置只指向序号更小的同卡节点，无环，递归校验每卡最大深度均为 4。升级脚本原地更新节点，保留 ID 与阵营研发引用。

### 节点设计校验（TechNodeServiceImpl）

1. 名称必填；节点必须归属存在的标签卡；`preIds` 必须是 JSON 数组，前置节点必须存在且与本节点同卡。
2. 五项产出各必须在 0~10 之间，否则拒绝保存（错误示例：`毁灭产出必须在 0 到 10 之间`）；合计不再校验。
3. 选择下限：每项 0~200，留空表示不限；不设上限（实体已移除 maxXxx 字段，研发时只判断下限）。
4. DAG 无环：沿前置链向上追溯，成环拒绝。
5. 标签卡删除：至少保留一张卡；删除时先把卡下节点的 `tree_id` 改成目标卡，再摘除所有跨卡前置边，保证每张卡内 DAG 自洽。

### 研发校验（FactionServiceImpl.setTechs）

1. 选中的科技必须存在；所有前置科技都必须包含在本次选择集合中。
2. 按拓扑序（DFS，前置先结算）重放：每一步结算前用当前「有效理念」检查选择下限；有效理念 = 阵营三个政体节点的理念贡献 + 已结算科技的产出。不设上限。
3. 全部通过后，先删除旧的 `t_faction_tech` 记录，再按拓扑序插入新记录。
4. 校验失败整体回滚，返回 HTTP 400 与中文原因（如 `「战吼军礼」毁灭至少需要 6 点（当前 2）`）。

### 删除清理

删除科技节点时：从其他节点的 `pre_ids` 中摘除该 ID，并删除 `t_faction_tech` 中对应的所有记录。

## 前后端同构

前端 `frontend/src/utils/techTree.js` 的 `simulateTechs()` / `techAvailability()` / `descendantsOf()` 与本模块逻辑保持一致：弹窗内实时判断哪些节点锁定、显示锁定原因、取消已研发节点时级联移除后代。修改校验规则时必须同步两处。
