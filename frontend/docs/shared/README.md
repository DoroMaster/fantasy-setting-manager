# 前端共享层

跨模块复用的基础设施：应用入口与导航、请求封装、配色法典、全局样式。

## 应用入口与导航

### `src/main.js`
- 注册 Element Plus、全部 Element Plus 图标、Vue Flow 两套样式与全局 `styles/main.css`。
- 挂载 `App.vue`。新增全局 UI 库时在此注册。

### `src/App.vue`
- 顶部导航入口：`faction`（阵营管理）、`race`（种族）、`development`（社会发展，内含政体 / 科技树 / 价值观 / 文化 / 信仰 / 单位与装备 / 建筑七个标签）、`character`（角色）、`world`（地图，内含「世界地图」与「定居点地图」两个子模块）。
- 跨模块跳转统一使用 `navigate('development', { tab: 'unit', unitTab: 'drill', drillId })`：`tab` 选择社会发展标签，`unitTab` 选择单位与装备页内部的子标签。
- 用 `v-if / v-else-if / v-else` 切换视图（`world` 为兜底分支，渲染 `MapView.vue` 并按其 `activeSub` 切换子模块），状态 `current` 存在内存中（刷新回到阵营页）。
- 新增页面时需在此注册按钮与视图分支。

## API 层 `src/api/`

### `request.js`
- axios 实例：`baseURL = '/api'`，`timeout = 10000`。
- 响应拦截器解包后端统一返回体：`code === 200` 时直接返回 `data`；否则 `Promise.reject(Error(message))`。
- 网络异常同样转成中文 `Error`，页面直接 `catch` 后 `ElMessage.error(e.message)` 即可。

### 模块 API
| 文件 | 导出 |
|---|---|
| `faction.js` | `listFactions` / `getFaction` / `createFaction` / `updateFaction` / `deleteFaction` / `setFactionTechs` |
| `diplomacy.js` | 姿态 / 态度 / 固定影响 / 互动库基础库、影响表与互动表读取 / 单格保存 / 重置、阵营外交关系双向维护与姿态设置、外交互动发起与撤销 |
| `polity.js` | `POLITY_TYPES` 常量 + `listPolityNodes(type)` / `getPolityNode` / `createPolityNode` / `updatePolityNode` / `deletePolityNode` |
| `tech.js` | `listTechNodes` / `getTechNode` / `createTechNode` / `updateTechNode` / `deleteTechNode` |
| `value.js` | `listValueAxes` / `listAvailableValueAxes` / `getValueAxis` / `createValueAxis` / `updateValueAxis` / `deleteValueAxis` / `updateValueOption` / `setFactionValues` |
| `faith.js` | 信仰 CRUD、派系组织库 / 经典库 CRUD、派系组织 / 经典引用 / 价值观写入、阵营多信仰读写 |

新增后端接口时，优先在对应模块 API 文件里补函数，不要在组件里直接写 axios。

## 工具层 `src/utils/`

### `ideologies.js` — 配色法典（全系统唯一来源）
- `IDEOLOGY_MIN = -10` / `IDEOLOGY_MAX = 10`：政体理念取值区间。
- `IDEOLOGIES`：五项的 key / label / color / glow：
  - 毁灭 `#e5484d`、融合 `#000000`（银白光晕）、秩序 `#ffffff`（柔光）、理性 `#3b82f6`、自然 `#22c55e`。
- `dominantIdeology(node)`：取最大理念作为主导色；全为非正数时返回中性色「无正向主导」。
- `ideologyValueStyle(item, value)`：零值置灰、负值保留本色但降透明度、正值带光晕。

> 任何新功能需要理念颜色时都必须引用这些常量，禁止硬编码新色值。

### `techTree.js` — 科技计算
与后端研发校验同构的纯函数集合，详见 [科技树模块文档](../tech/README.md)。

### `values.js` — 价值观计算
五档尺度生成（对称规则）、合计为 0 校验、阵营价值观贡献统计；与后端 `ValueAxisServiceImpl` / `FactionServiceImpl` 规则一致，详见 [价值观模块文档](../value/README.md)。

### `autosave.js` — 统一创建与自动保存器
各编辑页共用的交互规范：**点击新建即落库拿到 ID，之后文本框失焦即保存、选择项选中即保存**。完整规则、默认值与各页接入对照见 [统一自动保存机制文档](../autosave/README.md)。

- `createAutoSaver(config)` 返回 `{ saving, status, commit, reset }`，负责串行提交、payload 去重、校验拦截、失败回滚与状态展示。
- `createAutoCreator(config)` 返回 `{ creating, create }`，负责新建实体立即创建并选中。
- `AUTOSAVE_STATUS_TEXT` 提供 `saving / saved / invalid / error` 的中文状态文案。

## 样式 `src/styles/main.css`

- 暗色奇幻主题：深色背景、金色强调（变量 `--gold`）、面板卡片与按钮样式。
- 分区：全局壳层 / 阵营页 / 政体 DAG / 科技 DAG / 弹窗 / 响应式。
- 理念相关：进度条五色渐变、理念卡片 `--accent` / `--glow` 变量、滑块条着色、节点边框与数值格。
- 阵营页社会发展为只读展示：`.ideology-readonly`、`.readonly-track`、`.readonly-base`、`.readonly-bonus` 等类。
- 修改全局颜色时优先改 CSS 变量；理念色由 `ideologies.js` 注入，不要在此硬编码。

## 借力约定

- 所有页面用 `<script setup>` 组合式 API；公共响应式计算抽成 `computed`，副作用放 `onMounted`。
- 组件命名：页面放 `views/`，可复用弹窗放 `components/`，PascalCase 文件名。
- 图谱相关功能统一使用 Vue Flow + dagre，保持交互手感一致。
