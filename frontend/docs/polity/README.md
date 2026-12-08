# 政体模块（前端）

对应文件：`src/views/PolityView.vue`（社会发展页的「政体」标签，支持 `embedded` 内嵌）、`src/views/SocialDevelopmentView.vue`（社会发展聚合页）、`src/components/PolityPickerDialog.vue`（阵营页用的选择弹窗）。顶部导航中的「社会发展 → 政体」。

政体节点可设时代、所需科技与五项理念下限；编辑页表单含这些字段，选择弹窗对不满足限制的节点半透明并提示原因。详见 [时代体系](../era/README.md)。

## 页面结构

- 顶部三个 Tab：组织形态 / 权力制度 / 议政制度，对应后端 `type` 常量。
- 左侧画布：Vue Flow 渲染当前类型的 DAG，dagre 自动布局（前置在上、后代在下），带箭头、背景网格与缩放控件。
- 右侧节点编辑器：点击节点或「新增节点」后展开。

## DAG 渲染

- 数据源：`listPolityNodes(type)`，返回的 `preIds` 是 JSON 字符串，由 `parsePreIds()` 解析为 ID 数组。
- 布局：`dagre` 按 `LR/TB` 方向计算层级坐标，再映射到 Vue Flow 的 nodes / edges。
- 节点卡片：名称、主导理念（数值最大者）与颜色、五项理念数值格（零值置灰、负值半透明本色）。主导色来自 `utils/ideologies.js` 的 `dominantIdeology()`，全为非正数时显示中性色「无正向主导」。若有训练操典 / 制造图纸把该节点设为解锁需求，卡片底部用 `components/UnlockRefs.vue` 反显「可解锁」清单（数据来自 `/api/unlock-references`）。

## 节点编辑器

可编辑字段：

| 字段 | 控件 | 说明 |
|---|---|---|
| 名称 | 文本框 | 必填 |
| 说明 | 多行文本 | 自由描述 |
| 社会理念值（5 项） | 滑块 + 数字框 | 范围 `-10 ~ 10`（`IDEOLOGY_MIN/MAX`），负数表示逆向倾向 |
| 前置节点 | 多选 | 同类型节点；通过 `wouldCreateCycle()` 过滤掉会成环的候选项 |

### 新建与自动保存
- 点击「新增节点」立即创建一条默认节点（当前类型、名称「未命名节点」、理念全 0、无前置）并拿到真实 ID，之后直接打开编辑台；详见 [统一自动保存机制](../autosave/README.md)。
- 名称与说明文本框**失焦即保存**；滑块、数字框与前置节点多选在变更确认后立即保存。
- 统一走 `utils/autosave.js`：串行提交、相同内容去重、校验失败拦截、后端失败回滚，并在编辑台标题旁显示保存状态。
- 名称为空或前置成环时拦截提交并提示，用户输入合法后再次触发即自动保存。

删除节点时：后端会摘除其他节点对该节点的引用，并清空阵营的 `*_id` 引用（文本保留），前端刷新图谱即可。

## 选择弹窗 PolityPickerDialog.vue

供阵营管理页调用，props：

- `open`（v-model）、`type`、`title`、`currentId`；事件 `selected(node)`。

行为：

- 只读 DAG：禁用拖拽与连线，仅用于浏览挑选。
- 打开时按 `currentId` 预选并高亮；单击节点高亮，双击直接确认，底部「确定」回传节点。
- 节点展示与编辑页一致（理念色、数值格、锁定态无关）。

## 依赖的 API

`src/api/polity.js`：`listPolityNodes(type)`、`getPolityNode(id)`、`createPolityNode(data)`、`updatePolityNode(id,data)`、`deletePolityNode(id)`。

## 维护提示

- 新增政体类型时需同步：`PolityType`（后端）、`POLITY_TYPES`（前端）、Tab 配置与数据库 `type` 字段注释。
- 修改理念取值区间需同步 `utils/ideologies.js` 与后端 `PolityNodeServiceImpl.checkRange()`。

## 种族权利标签页（第四标签）

`PolityView.vue` 的第四个标签「种族权利」（位于社会发展 → 政体内）渲染 `components/RaceRightsPanel.vue`，与前三条 DAG 路线相互独立：

- 进入该标签即加载权利列表（`onMounted` 调用 `loadRights()`），并默认选中第一项；每次切回标签都会重新挂载并拉取最新数据。
- 左侧为权利列表，标注「根权利 / 解锁项」；右侧编辑台管理权利的名称、代号、说明、排序、启用状态。
- 每项权利下可增删档位，档位含名称、代号、说明与「解锁的种族权利」多选（选中本档后，目标权利在阵营中才可选）。
- 沿用统一自动保存：文本失焦即存、选择/开关变更即存；档位新建后立即落库再编辑。
- 依赖 `src/api/raceRight.js`（`listRaceRights`、权利 CRUD、档位 CRUD）。
