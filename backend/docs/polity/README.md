# 政体模块（后端）

管理组织形态 / 权力制度 / 议政制度三条 DAG 演化路线。三类节点共用一张表，用 `type` 区分，前端页面为「社会发展 → 政体」标签。

每个节点可设**时代限制**、**所需科技**（JSON 数组）与**五项理念下限**；阵营选择该节点时统一校验（时代由社会发展度推导、科技须已研发、有效理念须达下限）。详见 [时代体系](../era/README.md)。

## 相关文件

| 文件 | 职责 |
|---|---|
| `controller/PolityNodeController.java` | `/api/polity/nodes` 路由 |
| `service/PolityNodeService.java` / `impl/PolityNodeServiceImpl.java` | 节点校验、无环检查、删除清理（含阵营引用与操典 / 图纸的政体解锁需求） |
| `entity/PolityNode.java` | 节点实体 |
| `mapper/PolityNodeMapper.java` | 数据访问 |
| `common/PolityType.java` | 三种类型常量及合法性判断 |

## 数据模型

表 `t_polity_node`（由 `polity_migration.sql` 创建），20 个示例节点。

| 字段 | 说明 |
|---|---|
| `id` | 主键，自增 |
| `type` | `ORGANIZATION_FORM` / `POWER_SYSTEM` / `COUNCIL_SYSTEM` |
| `name` / `description` | 节点名称与说明 |
| `pre_ids` | 前置节点 ID 的 JSON 数组字符串（如 `"[1,4]"`），构成 DAG 边 |
| `destruction` / `fusion` / `order` / `reason` / `nature` | 五项理念值，范围 **-10 ~ 10**；负数表示逆向倾向 |
| `created_at` / `updated_at` | 时间戳 |

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/polity/nodes?type=ORGANIZATION_FORM` | 按类型查询（type 必填，非法值返回 400） |
| GET | `/api/polity/nodes/{id}` | 节点详情 |
| POST | `/api/polity/nodes` | 新增节点 |
| PUT | `/api/polity/nodes/{id}` | 更新节点 |
| DELETE | `/api/polity/nodes/{id}` | 删除节点 |

## 业务规则

1. **类型与名称**：`type` 必须是 `PolityType` 中的三种之一；名称不能为空。
2. **理念值**：五项均在 `-10 ~ 10`，越界抛 `IllegalArgumentException` → HTTP 400。
3. **前置节点**：`preIds` 必须是 JSON 数组；每个前置必须存在、与当前节点**同类型**、且不能是自身。
4. **DAG 无环**：沿前置链向上追溯，若回到自身则拒绝保存（前端也会过滤会成环的选项，但后端是最终防线）。
5. **删除重接**：删除节点时——
   - 从其他同类型节点的 `preIds` 中摘除该 ID，避免出现断线边；
   - 清空 `t_faction` 中三个 `*_id` 引用列（文本名称保留，兼容旧数据）。

## 与阵营社会发展的关系

阵营引用的三个节点（各类型一个）的五项理念值会累加成「政体贡献」，再叠加科技产出得到有效理念；社会发展度即五项有效理念之和。节点理念值改变后，所有引用它的阵营在下次查询时自动重算（无需同步冗余数据）。

## 维护提示

- 前端的取值区间常量在 `frontend/src/utils/ideologies.js`（`IDEOLOGY_MIN/MAX`），与本模块的 `checkRange()` 保持一致；修改范围时需同步两处。
- 政体节点被删除时，阵营的引用 ID 会被清空，其社会发展贡献随之归零（见本页「删除重接」规则）。
- 节点的「主导理念」由前端 `dominantIdeology()` 计算，全为非正数时显示「无正向主导」，后端不存储该派生值。

## 种族权利模块（第四标签的数据来源）

社会发展页「政体」标签的第四个子标签「种族权利」由 `RaceRightController` / `RaceRightService` 提供：

- 表：`t_race_right`（权利）+ `t_race_right_option`（档位，字段 `unlock_right_ids` 为解锁目标的 JSON 数组）。
- 接口：`/api/race/rights`（CRUD）、`/api/race/rights/{rightId}/options`（档位 CRUD）。
- 业务规则：档位名称/代号必填、代号按权利唯一；解锁目标必须存在且不能是自身所属权利；沿解锁链 DFS 检查不得成环；删除权利时级联清理阵营选择并从其他档位的解锁列表中摘除该 ID。
- 初始种子：公民权（完整公民权 / 居留权 / 奴隶→解锁奴役类型 / 不可接触者→解锁净化方式）、奴役类型、净化方式。
