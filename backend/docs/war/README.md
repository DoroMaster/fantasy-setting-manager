# 战争与合约模块（后端）

涉及文件：`entity/War.java`、`WarParty.java`、`WarEvent.java`、`Treaty.java`、`TreatyParty.java`，`dto/WarRequest.java`、`TreatyRequest.java`、`WarTimeline.java`，`service/WarService.java`、`service/impl/WarServiceImpl.java`，`controller/WarController.java`；迁移脚本 `src/main/resources/db/war_treaty_migration.sql`。

## 数据模型

| 表 | 说明 |
|---|---|
| `t_war` | 战争主体：代号（唯一）/ 名称 / 背景 / 结果 / 影响 / 标识色 / 排序 / 启用 |
| `t_war_party` | 参战方：`party_type`(FACTION/ALLIANCE) + `party_id`，立场，加入/退出时间（关联历法） |
| `t_war_event` | 重大事件年表：类型（CAUSE/BATTLE/JOIN/EXIT/END/OTHER）/ 标题 / 内容 / 时间（关联历法）/ 关联阵营 `faction_id`（JOIN/EXIT） |
| `t_treaty` | 合约主体：代号（唯一）/ 名称 / 内容 / 标识色 / 签订与撕毁时间（关联历法） |
| `t_treaty_party` | 合约主体：`party_type` + `party_id` + 角色 |
| `t_alliance_member` | 增加 `join_calendar_id/year/month/day`：设定内加入时间 |

## 时间口径

所有时间点关联历法：`calendar_id` + `calendar_year/month/day`，查询时按该历法 `epoch_offset` 回填 `absolute_year = epoch_offset + calendar_year - 1`，用于时间轴排序。往前的时间（纪元前）按负数年份处理。前端 `utils/war.js` 与 `components/CalendarDateFields.vue` 使用同一口径。

## 战争与合约时间轴

`GET /api/war/timeline/global` 返回全部启用战争 / 合约 / 通用事件的全局时间轴（与主体视角共用构建逻辑）。

通用事件使用 `GET/POST /api/events` 与 `GET/PUT/DELETE /api/events/{id}`，参与者 `party_type` 支持 `FACTION` / `ALLIANCE` / `CHARACTER`，发生时间关联历法年月日。事件条目以 `type=EVENT` 并入同一时间轴；角色视角可用 `GET /api/war/timeline?partyType=CHARACTER&partyId=1`。

`GET /api/war/timeline?partyType=FACTION&partyId=1` 返回该主体的战争、合约与按绝对年份排序的条目：

- 直接参与：查 `t_war_party` / `t_treaty_party` 中该主体的记录。
- **联盟成员共享**：阵营额外合并其所属联盟参与的战争与合约，条目 `relation` 标注来源。
- 战争条目取每个事件的年份；合约条目取签订与撕毁年份。
- JOIN/EXIT 事件可关联阵营（`faction_id`，指向存在的阵营，否则 400）；查询回填 `factionName`，时间轴条目标题统一带出关联阵营名，其它类型忽略该字段。

## 约定

- 参战方 / 合约主体的类型、ID 必须指向存在的阵营或联盟，否则 400。
- 保存请求中 `parties` / `events` 为 `null` 表示不修改，空数组表示清空；局部更新不会抹掉未提交的子表数据。
- 战争与合约均为独立设定模块，不参与阵营社会发展计算；停用的不进时间轴。
- 删除阵营 / 联盟时清理其作为参与方的记录（可通过 `WarService.deleteByFaction/deleteByAlliance` 调用）。

## REST 接口

见根 README「REST 接口一览」的战争与合约部分。统一返回 `{ code, message, data }`。
