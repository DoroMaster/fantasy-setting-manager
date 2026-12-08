# 单位与装备模块（前端）

对应文件：社会发展页的「单位与装备」标签 `src/views/UnitView.vue`（支持 `embedded` 内嵌），装备类型子模块 `src/views/EquipmentTypeView.vue`，单位标签子模块 `src/views/UnitTagView.vue`，单位技能子模块 `src/views/UnitSkillView.vue`，装备强化子模块 `src/views/EquipmentEnhancementView.vue`，解锁节点图谱弹窗 `src/components/UnlockNodePickerDialog.vue`，单位标签字段/弹窗 `src/components/UnitTagField.vue`，单位技能字段/弹窗 `src/components/UnitSkillField.vue`，装备强化字段/弹窗 `src/components/EquipmentEnhancementField.vue`，节点反显组件 `src/components/UnlockRefs.vue`，阵营标签子组件 `src/components/FactionUnitSection.vue`、`FactionEquipmentSection.vue`，API `src/api/unit.js` / `unitTag.js` / `unitSkill.js` / `equipmentEnhancement.js` / `equipmentType.js`，工具 `src/utils/units.js`。

## 页面布局

页面不再显示独立的「单位与装备」顶部品牌栏，标题与说明由社会发展聚合页统一展示。「单位与装备」标签页用页内 Tab 分七块，前三块为左侧列表 + 右侧编辑台，第四至第七块分别是装备类型两级树、单位标签库、单位技能库与装备强化库：

- **训练操典**：左侧操典列表（搜索、新建、删除），右侧编辑基础框架（操典名称 / 时代 / 单位标签 / 说明）、**固有技能**、**可用装备**、**解锁需求（单节点）**，改动自动保存。「固有技能」为派生单位固定拥有的技能，通过 `UnitSkillField.vue` 的卡片模式从全局技能库选择，历史自由文本技能按名称自动匹配库内技能。「可配置装备类型」从装备类型树的 TYPE 节点多选（武器 / 护甲 / 道具 / 能源核心），位于「可用装备」区块；选定后该区块下方自动生成对应的「使用武器类别 / 使用护甲类别 / 使用道具类别……」多选，选项取该类型下的装备类别，历史自由文本作为旧值保留可替换。
- **制造图纸**：左侧图纸列表（搜索、类型过滤：装备图纸 / 单位图纸），右侧编辑产出信息、单位框架（单位图纸）、**固有技能**、**可用装备**、消耗资源清单与**解锁需求（单节点）**。装备图纸的「产出装备类别」从装备类型树第二级「装备类别」选择（历史值保留为旧值组）；单位图纸不再展示/编辑「产出单位类别」「能源类型」「主要材料」（后端字段保留兼容历史数据）。单位图纸的「固有技能」与训练操典一致，独立分组并以卡片方式从全局技能库选择，由该图纸制造的该类单位固定拥有；「可配置装备类型」也独立为「可用装备」分组，与操典同款并按所选类型动态显示「使用X类别」多选；派生 / 制造预览会展示这些类别。资源下拉来自世界地图资源目录，允许自定义 code。
- **解锁需求**：点击字段打开与阵营政体选择同款的可视化弹窗，顶部切换「科技 / 组织形态 / 权力制度 / 议政制度 / 文化」五类节点（科技标签卡在画布左侧竖排展示，文化以可搜索的主/亚文化列表展示），画布单击选中、双击确认，底部可清空限制；留空表示无限制。科技需研发，政体节点需阵营采用，文化需阵营引用且态度为官方或认可。社会发展页的科技树 / 政体标签与阵营管理页的科技树节点卡片均通过 `UnlockRefs.vue` 反显可解锁的操典、图纸与装备强化。
- **单位列表**：统一单位视图，条目 = **所有阵营单位库中的单位** + **未被任何阵营导入的独立单位**（`t_unit` 模板），两者以列表项上的「阵营 / 独立」标记区分；已被导入的模板不再重复显示。左侧支持按归属（全部 / 阵营 / 独立）和类型过滤、搜索名称/阵营/说明，条目显示阵营名、单位类型、位阶色标（核心 / 精英 / 冠军 / 传奇 / 神话）、来源操典/图纸与继承标签，搜索也支持按位阶名称过滤；独立单位编辑台在基础信息中可选择位阶。选中阵营单位时右侧直接复用 `FactionUnitSection.vue` 的聚焦编辑台（隐藏其内部单位列表，内容以现有阵营单位库为准，保存走阵营单位接口）；选中独立单位时仍编辑全局单位模板的基础信息、加入需求（时代 / 所需科技 / 所需种族）、**固有技能**与**特有能力**；仅制造单位额外显示单位框架（型号 / 能源 / 材料），操典单位与原生单位不显示也不保存框架字段，保存走全局单位接口。「新建独立单位」只创建不归属阵营的模板，阵营单位仍由阵营页的操典派生 / 图纸制造 / 原生录入 / 从单位库加入产生。固有技能与特有能力均使用与训练操典相同的卡片选择器从全局技能库选择；编辑台采用固定宽度字段标签，括号说明统一改为小字提示，避免长文案挤动控件；操典/制造单位的来源标签由操典/图纸自动继承，改来源标签后此处同步刷新。
- **装备类型**：内嵌 `EquipmentTypeView.vue`（`embedded` 模式隐藏独立标题栏），两级树形全局库：装备类型 → 装备类别，左侧树可展开/折叠与搜索，右侧编辑节点名称、层级、所属类型、排序与说明；详见 [装备类型前端文档](equipment-type/README.md)。
- **单位标签**：内嵌 `UnitTagView.vue`，管理可复用的单位标签（名称 / 色值 / 排序 / 说明）。训练操典、`type=UNIT` 的单位图纸、全局单位模板均通过 `UnitTagField.vue` 弹窗多选标签（色点 + 名称 + 说明，支持搜索）；单位编辑弹窗会把操典 / 图纸来源标签显示为「来源继承」的只读项，不参与自有标签勾选；修改操典/图纸标签会同步刷新关联单位的标签；详见 [单位标签前端文档](unit-tag/README.md)。
- **技能**：内嵌 `UnitSkillView.vue`，管理可复用的单位技能（名称 / 稳定代码 / 色值 / 排序 / 说明），样式与单位标签一致。训练操典的「固有技能」、`type=UNIT` 单位图纸的「固有技能」、全局单位模板与阵营单位库的「固有技能」及「特有能力」均通过 `UnitSkillField.vue` 卡片选择器从技能库多选；删除技能会同步清理各处引用，改名会同步刷新关联记录的历史名称列。
- **装备强化**：内嵌 `EquipmentEnhancementView.vue`，管理可复用的装备强化（名称 / 稳定代码 / 主要或次要类型 / 色值 / 排序 / 适用装备类别 / 科技或文化解锁需求 / 说明）。适用类别从装备类型树第二级「装备类别」多选，解锁弹窗通过 `allowedTypes` 限制为「科技 / 文化」两类；科技树 / 政体 / 阵营科技树的 `UnlockRefs.vue` 也会反显可解锁的强化。删除强化会清理阵营装备上的引用。

## 阵营页标签

在阵营编辑页的 `el-tabs` 末尾新增两个标签，计数由子组件 `count-change` 回传：

| 标签 | 组件 | 功能 |
|---|---|---|
| 单位库 | `FactionUnitSection.vue` | 左右结构：左侧为单位列表（按位阶由低到高排序：核心 → 精英 → 冠军 → 传奇 → 神话，同位阶保持原顺序；按类型过滤，紧凑条目带位阶色标，操典单位显示关联操典）与新建/派生/制造/加入操作，右侧为单位编辑区；两栏各自独立滚动，单位库标签页本身不再出现整页滚动（窄屏回退为整页滚动）；导入条目带「单位库导入」来源标记；单位库不展示/编辑阵营单位自身的时代（全局单位列表的加入需求时代仍保留）；单位编辑（名称/位阶/种族（制造单位无此项）/型号/配置装备/固有技能与特有能力（均从全局技能库卡片选择）/说明）自动保存；单位库不展示/编辑阵营单位的能源与主要材料（全局单位模板的框架字段仍保留）；操典单位显示「关联操典」、制造单位显示「关联图纸」只读字段，配置装备按来源「可配置装备类型」分组展示（每组标注对应的「使用X类别」），每组仅列出该类型可用类别内的阵营装备，卡片样式与装备库一致，卡片上的来源 / 已配置 / 类别等标签统一为与单位列表类型 / 位阶标签相同的描边胶囊（已选但类别不符的历史装备单独成组标红，点击可移除）；编辑区显示具体来源（全局单位 / 操典 / 图纸名称）与来自来源的只读继承标签 |
| 装备库 | `FactionEquipmentSection.vue` | 左栏资源库存（保存按钮整体提交），右栏装备卡片网格；装备仅可通过图纸制造（选择装备图纸并消耗阵营资源），不提供手动新建；历史登记装备仍可编辑/删除，来源显示为「历史登记」；装备编辑自动保存；「装备类别」按装备类型分组，从装备类型树的第二级「装备类别」节点选择（历史类别保留为旧值选项）；编辑区通过 `EquipmentEnhancementField.vue` 选择「主要强化」（单选，最多 1 项）与「次要强化」（多选），只列出适用于当前装备类别且阵营已解锁的强化，卡片上汇总显示已选强化 |

制造弹窗的图纸下拉只列出当前阵营已满足时代与单节点解锁需求的图纸（打开时刷新）；派生 / 制造弹窗会显示操典或图纸的框架信息与资源消耗，并可选择新单位位阶（默认核心，创建后也可在编辑台调整）；弹窗内的配置装备同样按操典 / 图纸的「可配置装备类型」分组、卡片样式与装备库一致，派生弹窗按操典可用类别展示且必须选择派生种族，制造弹窗按图纸可用类别展示且不提供种族选择（图纸产出单位无所属种族），切换操典或图纸都会清空已选装备。提交后由后端校验时代、单节点解锁需求、种族、装备类别与资源归属，失败提示中文原因。

「从单位库加入」弹窗列出全部全局单位，用 `unitAvailability()` 按当前阵营的时代、科技与种族标记可用状态与不满足原因，已导入的单位显示「已导入」并禁用按钮；导入后由后端再次校验，防止绕过前端限制。

## 依赖的 API

见 `src/api/unit.js`：操典 / 图纸 / 单位列表各五件套，`listAvailableBlueprintIds()` 查询阵营可用图纸，`listAvailableEnhancementIds()` 查询阵营可用装备强化，`listUnlockReferences()` 解锁反查，阵营资源库存 GET/PUT，装备与单位 CRUD、craft / derive / import 动作；`src/api/unitTag.js` 提供单位标签五件套，`src/api/unitSkill.js` 提供单位技能五件套，`src/api/equipmentEnhancement.js` 提供装备强化五件套。

## 状态要点

- UnitView：`activeTab`、`drillForm` / `blueprintForm` / `unitForm`（操典/图纸含 `skillList` / `slotList` / `categoryMap` / `tagList` / `unlockKey`，单位列表含 `rank` / `skillList` / `tagList` / `techList` / `raceList` / `drillId` / `blueprintId` 视图态），JSON 字段在 `build()` 中序列化提交；`categoryMap` 提交为 `equipCategoryMap`（类型名 → 类别数组），操典同时同步 `weaponType` / `armorType` 历史列；`syncEquipTypes()` 在所选装备类型变化时增删映射项；`unlockKey` 提交时拆为 `unlockType` + `unlockNodeId`，`tagList` 提交为 `tagIds`；`onUnitTypeChange()` 切换单位类型时清理另一种来源。加载时一并填充 `unitTags` / `unitTagCount` 与装备类型树 `equipmentTypeTree`，`unitSourceName()` 从已加载的操典/图纸名称映射反查来源。
- FactionUnitSection：`units`、`equipments`、`raceOptions`、`drills`、`unitBlueprints`、`availableUnitBlueprintIds` / `craftableUnitBlueprints`（仅已解锁图纸）、`unitTags`、`globalUnits`、`factionEra`、`factionTechIds`、`editForm`（含 `rank` / `tagList` / `inheritedTagIds`）、`deriveForm` / `craftForm`（含 `rank`）、`typeFilter`、`importRows`、`inheritedTagNames`、`sourceLabel`（显示具体来源名称）、`drillCategoryText` / `blueprintCategoryText`（派生/制造预览按类型展示使用类别）。
- FactionEquipmentSection：`equipments`、`resourceRows`、`resourceOptions`、`equipmentBlueprints`、`availableEquipmentBlueprintIds` / `craftableEquipmentBlueprints`（仅已解锁图纸）、`enhancements` / `availableEnhancementIds`（全局强化库与阵营已解锁 ID）、`editForm`（含 `primaryEnhancementList` / `secondaryEnhancementList` 视图态，提交时序列化为 `primaryEnhancementId` / `secondaryEnhancementIds`）。
- 三个主编辑区均用 `createAutoSaver`：文本 `@blur`、选择 `@change` 保存，解锁弹窗确认或清空后立即提交，新建 / 派生 / 制造 / 导入类动作显式按钮触发；装备类型子模块自带同一套自动保存器。

后端说明见 [../../backend/docs/unit/README.md](../../backend/docs/unit/README.md)。
