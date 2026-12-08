# 前端模块（Vue 3）

奇幻设定管理器的界面层：暗色奇幻主题、八个顶层导航页面（阵营管理 / 种族 / 社会发展 / 阵营联盟 / 历法 / 事件 / 角色 / 地图），其中「社会发展」以标签页整合政体、科技树、价值观、文化、信仰、单位与装备；政体 / 科技 / 角色技能 DAG 图谱与政体/科技选择弹窗；装备类型树、单位标签与单位技能作为「单位与装备」页的子标签，角色六类全局库作为「角色」页的子标签，价值观、单位库与装备库内嵌在阵营主页面，世界地图用 Canvas 六边形网格呈现；种族页可维护可复用的角色形象模板（PNG 头部/身体服饰贴片），角色页「角色形象」页签按种族模板选部件并 Canvas 实时预览。

## 技术栈

| 依赖 | 版本 | 用途 |
|---|---|---|
| Vue | ^3.4 | 组合式 API（`<script setup>`） |
| Vite | ^5.2 | 开发服务器与构建 |
| Element Plus | ^2.7 | 表单、弹窗、按钮等 UI（暗色主题） |
| Vue Flow | ^1.48 | DAG 图渲染与交互 |
| @vue-flow/background / controls | ^1.3 / ^1.1 | 背景网格与缩放控件 |
| @dagrejs/dagre | ^3.1 | DAG 自动布局 |
| axios | ^1.6 | HTTP 请求 |

## 启动

```bash
npm install
npm run dev      # http://localhost:5173
npm run build    # 产物在 dist/
```

`vite.config.js` 将 `/api` 代理到 `http://localhost:8080`，因此前端代码里只写相对路径 `/api/...`。

## 目录结构

```
frontend/
├── index.html
├── vite.config.js
├── docs/                       # 按业务模块拆分的 README
│   ├── faction/                # 阵营管理页
│   ├── polity/                 # 社会发展 → 政体标签与选择弹窗
│   ├── tech/                   # 科技树编辑页与选择弹窗
│   ├── value/                  # 价值观编辑页与选择弹窗
│   ├── world-map/              # 世界地图编辑页、交互预览原型
│   ├── autosave/               # 统一创建与自动保存机制
│   └── shared/                 # API 层、工具、样式、导航
└── src/
    ├── main.js                 # 入口：Element Plus、图标、Vue Flow 样式
    ├── App.vue                 # 顶部导航（五个顶层模块切换）
    ├── api/
    │   ├── request.js          # axios 实例 + Result<T> 解包
    │   ├── faction.js / diplomacy.js / alliance.js / polity.js / tech.js / value.js / worldMap.js
    ├── components/
    │   ├── PolityPickerDialog.vue    # 政体 DAG 选择弹窗
    │   ├── TechTreePickerDialog.vue  # 科技 DAG 选择弹窗
    │   ├── FactionDiplomacySection.vue # 阵营外交：关系表 + 互动弹窗 + 三张视图入口
    │   ├── DiplomacyActionMatrixDialog.vue # 外交互动表：姿态 × 态度 × 互动
    │   └── DiplomacyStarMapDialog.vue # 外交星图：全阵营双向评价网络
    ├── utils/
    │   ├── ideologies.js       # 配色法典、取值区间、主导理念
    │   ├── techTree.js         # 科技加成/限制的前端同构计算
    │   ├── values.js           # 五档生成、合计校验、价值观贡献统计
    │   ├── autosave.js         # 统一创建器 + 自动保存器
    │   └── worldMapGeometry.js # 六边形地块几何计算、笔刷与兼容过滤
    ├── styles/main.css         # 全局暗色主题与所有页面样式
    └── views/
        ├── FactionView.vue     # 阵营管理
        ├── SocialDevelopmentView.vue # 社会发展（政体 / 科技树 / 价值观 / 文化 / 信仰 / 单位与装备 / 建筑七个标签页）
        ├── AllianceView.vue    # 阵营联盟（联盟管理 / 联盟目的库 / 团结度管理 / 联盟原则库 / 条目说明五个子页）
        ├── PolityView.vue      # 政体标签（embedded 内嵌）
        ├── TechTreeView.vue    # 科技树标签（embedded 内嵌）
        ├── ValueView.vue       # 价值观标签（embedded 内嵌）
        ├── CultureView.vue     # 文化标签（embedded 内嵌）
        ├── FaithView.vue       # 信仰标签（embedded 内嵌）
        ├── UnitView.vue        # 单位与装备标签（embedded 内嵌）
        ├── UnitView.vue        # 单位与装备（含 EquipmentTypeView / UnitTagView / UnitSkillView 子标签）
        └── WorldMapView.vue    # 世界地图编辑
```

## 页面与模块文档

| 页面 | 主要内容 | 文档 |
|---|---|---|
| 阵营管理 | 左侧列表 + 右侧编辑；政体图谱弹窗选择、社会发展只读展示（含联盟加成）、科技研发、外交（姿态、双向关系、影响表、互动表、外交星图与可撤销互动）、联盟（已加入联盟详情） | [docs/faction](docs/faction/README.md) |
| 社会发展 | 七个标签页：**政体**、**科技树**、**价值观**、**文化**、**信仰**、**单位与装备**、**建筑**（多条件「且」解锁） | [docs/polity](docs/polity/README.md) · [docs/tech](docs/tech/README.md) · [docs/value](docs/value/README.md) · [docs/culture](docs/culture/README.md) · [docs/faith](docs/faith/README.md) · [docs/unit](docs/unit/README.md) |
| 阵营联盟 | 联盟管理（目的 / 成员 / 团结度计算过程 / 原则槽位 / 联盟价值观（默认中立，一条轴一档，作为价值观一致性条目的基准参与团结度计算） / 规则）+ 联盟目的库（含七项团结度条目百分比修正与 1~5 级五项理念加成编辑）+ 团结度管理（七项基础值与特有规则，含价值观偏离档位扣分）+ 联盟原则库（含适用目的限制）+ 条目说明五个子页；同一阵营不可加入重复目的联盟，原则仅对采用对应目的的联盟开放 | [docs/faction](docs/faction/README.md) |
| 社会发展 → 文化 | 社群意识形态：基础设定、价值尺度、精神特质、习俗、引用阵营，以及以该文化解锁的操典与图纸（亚文化可从主文化复制） | [docs/culture](docs/culture/README.md) · [预览](docs/culture/culture-module-preview.html) |
| 社会发展 → 信仰 | CK3 风格宗教设定：信仰 / 派系树、全局经典库多选、派系认可经典（默认继承信仰经典，可独立增删）、派系组织三级结构（大类 / 分组 / 选项，如生活方式 → 婚姻制度 → 一夫一妻）、派系价值观、派系关系（分歧度与外交态度）与阵营多派系 | [docs/faith](docs/faith/README.md) |
| 社会发展 → 单位与装备 | 单位列表 / 训练操典 / 制造图纸 / 装备类型 / 单位标签 / 技能 / 装备强化七个子标签；操典与图纸带单节点解锁需求（科技 / 政体 / 文化节点反显），装备类型为两级树形全局库，单位标签支持操典 / 图纸 / 单位多选与派生继承，单位技能为全局库并供操典可用技能 / 图纸固有技能 / 阵营单位技能多选引用；阵营单位库（操典派生 / 图纸制造 / 原生录入）与装备库（资源库存 + 装备制造），制造弹窗仅列出当前阵营已解锁图纸 | [docs/unit](docs/unit/README.md) · [docs/equipment-type](docs/equipment-type/README.md) · [docs/unit-tag](docs/unit-tag/README.md) |
| 角色 | 角色列表 / 传奇类型 / 职业 / 理念特技 / 身份 / 特质 / 野心七个子标签；角色拥有唯一所属文化、可多阵营归属、多选身份与特质、单项职业 / 传奇 / 野心，并按位阶开放理念特技槽位；职业与传奇技能树可加点，价值观通过弹窗按通用 / 文化特色 / 信仰特色三组选择，特质 / 特技 / 技能 / 价值观 / 野心共同汇总五项社会理念 | [docs/character](docs/character/README.md) |
| 地图 → 世界地图 | 六边形地块笔刷绘制：地形/地貌/资源、Canvas 渲染与批量保存，定居点列表可一键跳转到定居点地图 | [docs/world-map](docs/world-map/README.md) · [预览原型](docs/world-map/world-map-preview.html) |
| 地图 → 定居点地图 | 每定居点一张独立六边形地图：在世界地图地形基础上，每个世界格展开为六环同心六边形（半径 6，127 格，保向映射、相邻关系与世界地图一致不镜像）并继承地形/地貌（图标铺满对应子格）/河流线，可一键同步（精确子格占格保留）；可直接笔刷编辑地形/地貌（按目录兼容矩阵校验），从建筑库布置建筑或创建本图自定义建筑（一格一建筑，占用格再次放置会提示替换），放置/擦除/选择/地形/地貌/区划模式 + 阵营解锁提示；区划参照世界地图行省，可建/改/删并用笔刷划入或移出格子，画布叠加着色与边界；建筑名称集中在画布「已用建筑」图例，不在地图符号旁重复显示 | |
| 共享层 | 请求封装、配色法典、科技计算、主题样式、导航 | [docs/shared](docs/shared/README.md) |
| 统一交互 | 新建即落库拿 ID、失焦/选中即保存、校验拦截与失败回滚 | [docs/autosave](docs/autosave/README.md) |

## 全局约定

- **配色法典**：唯一来源 `src/utils/ideologies.js`——毁灭 `#e5484d`、融合 `#000000`、秩序 `#ffffff`、理性 `#3b82f6`、自然 `#22c55e`。黑白两色带光晕以适配暗色主题，任何新功能都应引用该文件，不要硬编码色值。
- **理念区间**：政体节点为 `-10 ~ 10`（`IDEOLOGY_MIN/MAX`）；科技产出每项 `0 ~ 10`、合计不限；价值观每档增减在 `-10 ~ 10` 且五项合计为 0。五项有效理念 = 政体贡献 + 科技产出 + 价值观增减，社会发展度按这五项求和；阵营页用五维图展示有效理念分布。
- **角色理念**：角色五项社会理念由职业技能加点、传奇技能加点、价值观选择、特质、理念特技与野心等级共同构成，前端 `src/utils/characters.js` 与后端 `IdeologyValues` / `CharacterServiceImpl` 同构计算；位阶提供 0/1/2/3/4 个理念特技槽位，野心等级由小目标完成次数或终极目标派生，详见 [角色模块](docs/character/README.md)。
- **统一返回体**：`request.js` 拦截器自动解包 `{code:200,message,data}`，业务失败直接 `Promise.reject(Error(message))`，页面用 `try/catch` + `ElMessage.error` 呈现。
- **统一创建与自动保存**：各编辑页共用 `src/utils/autosave.js`——点击「新建」立即创建实体并拿到真实 ID；随后文本框失焦即保存，选择型控件（下拉、开关、滑块、数字框、DAG 节点、价值观档位）选中后即保存。校验不通过则保留草稿并提示，后端失败则回滚；保存状态在编辑区标题旁显示。详见 [统一自动保存机制](docs/autosave/README.md)。

## 当前行为提示

阵营管理页的「社会发展」区块为**只读**：用五维图展示五项有效理念，并逐项列出「政体 + 价值观 + 科技 = 有效值」的来源明细，顶部显示社会发展度。理念不再支持手动滑块/数字输入——调整入口是上方的政体字段（选择图谱节点）、同页的「科技树」区块（研发科技）与价值观卡片（选档）。政体节点列表在页面加载时一并获取，因此选择政体后社会发展度立即联动；自动保存后以后端计算结果为准。
