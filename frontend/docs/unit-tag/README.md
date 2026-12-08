# 单位标签模块（前端）

对应文件：`src/views/UnitTagView.vue`（以 `embedded` 模式内嵌于 `UnitView.vue` 的「单位标签」子标签），API `src/api/unitTag.js`。顶部主导航只有「单位与装备」，标签库不再单独占一个导航入口。

## 页面布局

左侧标签列表 + 右侧编辑台：

- **左侧列表**：色点 + 标签名，支持按名称或说明搜索、新建、删除；列表项紧凑排布，一屏可显示更多标签。
- **右侧编辑台**：编辑名称、稳定代码、色值（取色器）、展示顺序与说明；文本失焦、选择变更后由 `createAutoSaver` 自动保存。
- **删除**：弹窗确认后由后端清理操典 / 图纸 / 全局单位 / 阵营单位上的所有引用。

## 在单位体系中的使用

所有多选入口统一为 `UnitTagField.vue` 弹窗：左侧色点 + 名称 + 说明、支持搜索，右侧显示本次选择与来源继承标签；来源标签标为「来源继承」，不可勾选、不参与提交。字段本身把来源标签以带色点的虚线胶囊（附「继承」标记）直接展示出来，列表项则显示继承标签名称。

- **训练操典**：基础框架区新增「单位标签」多选，保存为 `tag_ids`；由该操典派生的单位固定继承这些标签。
- **单位制造图纸**：仅 `type=UNIT` 的图纸在「单位框架」区显示标签多选；由该图纸制造的单位固定继承这些标签。
- **单位列表（全局模板）**：基础信息区新增标签多选，导入阵营单位库时标签随之带入；操典/制造单位另显示后端回填的 `inheritedTagIds`（只读）。操典或图纸标签保存后自动刷新此处单位列表。
- **阵营单位库**（`FactionUnitSection.vue`）：编辑区直接显示带色值的只读继承标签胶囊（后端回填的 `inheritedTagIds`），下方为自有标签多选。来源标签变化时由后端同步改写关联单位标签，重新加载即可看到最新结果。

## 依赖的 API

见 `src/api/unitTag.js`：`listUnitTags()`、`getUnitTag(id)`、`createUnitTag(data)`、`updateUnitTag(id, data)`、`deleteUnitTag(id)`。请求封装统一解包 `Result<T>`。

## 状态要点

`UnitView.vue` 的 `unitTags` / `unitTagCount` 在页面加载时通过 `listUnitTags()` 填充，供三个表单与标签栏计数共用；`FactionUnitSection.vue` 独立加载标签列表并计算 `inheritedTagNames` 用于只读展示。`tagList` 是表单视图态，`build()` 中序列化为 `tagIds` 提交；`UnitTagField` 会从自有标签中剔除 `inheritedIds`，避免与只读继承项重复。
