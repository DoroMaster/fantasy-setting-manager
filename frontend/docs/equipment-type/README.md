# 装备类型模块（前端）

对应文件：`src/views/EquipmentTypeView.vue`（以 `embedded` 模式内嵌于 `UnitView.vue` 的「装备类型」子标签），API `src/api/equipmentType.js`。顶层导航统一为「社会发展 → 单位与装备」，装备类型不再单独占一个导航入口；内嵌时组件隐藏自己的标题栏，仅保留左侧树 + 右侧编辑台。

## 页面布局

左侧为装备类型树，右侧为节点编辑台：

- **左侧树**：按「装备类型 → 装备类别」两级展开/折叠，节点显示层级标签、说明与子类别数；支持按名称或说明搜索（自动保留命中节点的祖先路径）；类型节点提供「+ 类别」快捷新建。
- **右侧编辑台**：编辑节点名称、层级、所属装备类型（仅类别）、同级排序与说明；文本失焦、选择或数字变更后自动保存，状态沿用了 `createAutoSaver` 的五态提示。
- **删除**：类别直接删除；删除类型时弹窗明确提示将一并删除其下类别，确认后由后端在同一事务内清理。

## 依赖的 API

见 `src/api/equipmentType.js`：`listEquipmentTypes()`、`listEquipmentTypeTree()`、`getEquipmentType(id)` 与 CRUD 五件套。请求封装统一解包 `Result<T>`，校验失败直接展示后端中文原因。

## 状态要点

- `flatNodes`：平铺列表，供编辑台回填 `parentName` / `childCount` 与所属类型下拉。
- `treeData`：后端下发的树形结构；`treeRows` 负责搜索过滤与展开状态，输出 `{ node, depth, hasChildren }` 供列表渲染。
- `collapsedIds`：折叠节点集合；搜索时忽略折叠状态以展示完整匹配路径。
- `form`：编辑表单视图态，直接映射后端字段；保存时剔除 `parentName` / `childCount` / 时间字段。

后端说明见 [../../../backend/docs/equipment-type/README.md](../../../backend/docs/equipment-type/README.md)。
