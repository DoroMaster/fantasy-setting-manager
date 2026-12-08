# 统一自动保存机制

各编辑页（阵营管理 / 社会发展的政体、科技树与价值观标签 / 种族 / 文化 / 信仰 / 单位与装备 / 角色 / 世界地图）共用同一套交互规范。本文是这套机制的唯一说明入口；实现位于 `src/utils/autosave.js`。

## 一、交互规则

| 场景 | 触发时机 | 行为 |
|---|---|---|
| 新建实体 | 点击侧栏「新建 / 新增」按钮 | **立即调用后端创建接口**，写入一条带合法默认值的记录并拿到真实 ID；编辑器打开后与已有实体完全一致 |
| 文本框 / 文本域 | `@blur` | 失焦即提交 |
| 选择型控件（下拉、开关、滑块、数字框、DAG 节点、价值观档位、科技研发确认） | `@change` / `@click` 确认 | 选中即提交 |
| 校验不通过 | 任意触发 | 拦截提交，保留本地草稿并给出中文提示；改到合法后再次触发即保存 |
| 后端返回错误 | 提交失败 | 状态显示「上次保存失败」，调用 `restore(snapshot)` 回滚到本次触发前的状态 |
| 内容未变化 | 再次触发 | 通过 payload 去重直接跳过，不产生多余请求 |

保存状态显示在编辑区标题旁：`正在自动保存…` / `已自动保存` / `尚未满足保存条件` / `上次保存失败`。

> 关键变化：新建不再停留在本地草稿，也不再有「铸造阵营 / 创建节点 / 创建科技」这类独立的最终提交按钮。ID 在创建时就已经存在，因此创建流程与编辑流程使用同一套自动保存链路。

## 二、共享工具 `src/utils/autosave.js`

### `createAutoSaver(config)`

返回 `{ saving, status, commit, reset }`。配置说明：

| 字段 | 作用 |
|---|---|
| `label` | 错误提示中的名称，例如「阵营设定」 |
| `read()` | 每次提交时实时读取当前编辑对象，避免闭包拿到旧值 |
| `validate(value)` | 返回 `true` 才提交；返回字符串则提示并拦截 |
| `build(value)` | 可选，裁剪提交 payload（如去掉 `options` / 时间戳） |
| `save(payload)` | 实际 API 调用，返回 Promise |
| `onSaved(saved, payload)` | 可选，用服务端结果回填本地状态（计算字段、列表、快照） |
| `restore(snapshot)` | 可选，提交失败时回滚 |

提交队列是 Promise 串行链，同一时刻只有一个请求在飞；`lastPayload` 记录上次成功提交的 JSON，内容相同则跳过。

### `createAutoCreator(config)`

返回 `{ creating, create }`。用于「新建即落库」：

- `create()` 调用 `config.create()`（后端 POST 接口），成功后执行 `config.onCreated(created)` 刷新列表并选中新实体，再弹出统一成功提示。
- 失败时弹出统一中文错误提示，且不会打开空的编辑器。

### `AUTOSAVE_STATUS_TEXT`

`saving / saved / invalid / error` 四态对应的中文文案，供模板直接显示。

## 三、新建实体的默认值

默认值都满足后端现有校验，因此创建一定成功；创建后立刻可以改任何字段。

| 实体 | 创建接口 | 合法默认值 |
|---|---|---|
| 阵营 | `POST /api/factions` | 名称「未命名阵营」，其余为空，社会发展度由政体 + 科技 + 价值观计算为 0 |
| 政体节点 | `POST /api/polity/nodes` | 当前 Tab 的类型、名称「未命名节点」、五项理念 0、`preIds: []` |
| 科技节点 | `POST /api/tech/nodes` | 名称「未命名科技」、五项产出均为 0、无限制、无前置 |
| 价值观轴 | `POST /api/value/axes` | 名称「未命名价值观轴」、唯一代号 `NEW_AXIS_<时间戳>_<随机串>`、两端「左端 / 右端」、通用类别、五档零值尺度（合计为 0） |

删除策略：新建出来的实体也是正常记录，若不需要可在列表或编辑区直接删除，不会产生「未保存的幽灵对象」。

## 四、各页接入对照

| 页面 | 自动保存器 | 触发点 | 提交接口 |
|---|---|---|---|
| `FactionView.vue` | `auto` | 名称、简介失焦；政体 DAG 节点双击确认 | `PUT /api/factions/{id}` |
| 同上 | `valueAuto` | 价值观轴卡片上任一档位点击 | `PUT /api/factions/{id}/values`（只替换该轴） |
| 同上 | `techAuto` | 科技树弹窗确认研发结果 | `PUT /api/factions/{id}/techs` |
| 同上 | `FactionCultureSection.sectionAuto` | 主流 / 官方 / 次要文化选择与清除 | `PUT /api/factions/{id}/cultures` |
| 同上 | `FactionRaceSection.sectionAuto` | 主体 / 次要种族与占比变更 | `PUT /api/factions/{id}/races` |
| `ValueView.vue` | `axisAuto` | 轴名称、代号、两端倾向、说明失焦；类别、所属文化、顺序、启用变更 | `PUT /api/value/axes/{id}` |
| 同上 | `optionAuto` | 五档尺度的名称 / 说明失焦，五项增减变更 | `PUT /api/value/axes/{id}/options/{optionId}` |
| `PolityView.vue` | `nodeAuto` | 名称、说明失焦；五项理念滑块 / 数字框、前置节点变更 | `PUT /api/polity/nodes/{id}` |
| `TechTreeView.vue` | `nodeAuto` | 名称、说明失焦；五项产出、上下限、前置节点变更 | `PUT /api/tech/nodes/{id}` |
| `WorldMapView.vue` | `worldCreator` | 新建世界立即落库拿真实 ID | `POST /api/world-map/worlds` |
| 同上 | `worldNameAuto` | 世界名称输入框失焦 / 回车后失焦 | `PUT /api/world-map/worlds/{id}`（只传 `name`） |
| 同上 | 批量提交器 | 笔刷绘制停止 250ms 后；地块详情地形/地貌/资源变更；备注失焦 | `PUT /api/world-map/worlds/{worldId}/tiles/batch`（≤300 格） |

新增字段时只需在模板补 `@blur="xxx.commit()"` 或 `@change="xxx.commit()"`，并按规则完善 `validate()`，不要另写一套保存按钮。

### 页面特有的校验拦截

- 科技节点：每项产出必须在 0~10 之间，否则不提交（保留草稿并提示该项）；合计不再校验。
- 价值观尺度：五项增减合计必须为 0，否则不提交。
- 政体节点：名称不能为空；理念值在 `-10 ~ 10`；前置节点不能成环。
- 阵营：名称不能为空；政体 / 科技选择由后端按 DAG 与理念限制再次校验。
- 世界地图名称：不能为空且不超过 80 字符，非法时还原为服务端当前名称；删除世界需二次确认并先提交地块缓冲。

## 五、后端配套约定

- 创建接口必须返回含 `id` 的完整实体（含计算字段），前端才能立即进入自动保存模式。
- `PUT /api/factions/{id}/values` 为**按轴 upsert**：提交一条轴只替换该轴，其他轴保持原样；传空数组清空全部。这是「点击档位即保存」能够成立的前提。
- 各 PUT 接口返回施工后的最新实体，前端用 `onSaved` 回填，保证展示值与数据库一致。
- 校验失败由全局异常处理器转成 `code != 200`，请求层抛错后自动保存器负责回滚与提示。

## 六、接入示例

```js
const auto = createAutoSaver({
  label: '阵营设定',
  read: () => form.value,
  validate: (value) => (value.name || '').trim() ? true : '阵营名称不能为空',
  save: (payload) => updateFaction(payload.id, payload),
  onSaved: (saved) => { form.value = { ...saved } },
  restore: (snapshot) => { form.value = { ...snapshot } }
})

const creator = createAutoCreator({
  label: '阵营',
  create: () => createFaction({ name: '未命名阵营' }),
  onCreated: async (created) => {
    await loadFactions()
    selectFaction(created)
  }
})
```

模板对应写法：

```html
<el-button :loading="creator.creating" @click="creator.create()">新建</el-button>
<el-input v-model="form.name" @blur="auto.commit()" />
<el-select v-model="form.someChoice" @change="auto.commit()" />
```

## 七、相关文档

- [前端共享层](../shared/README.md)
- [阵营管理页](../faction/README.md)
- [社会发展 → 政体](../polity/README.md)
- [科技树编辑页](../tech/README.md)
- [价值观编辑页](../value/README.md)
