# 单位标签模块（后端）

单位标签是全局可复用分类标记：训练操典、单位制造图纸与单位列表各自可多选标签；阵营单位中的操典单位固定继承操典标签，制造单位固定继承图纸标签。

## 数据表

- `db/unit_tag_migration.sql`（幂等）：建 `t_unit_tag`，写入 12 个通用标签（步兵 / 骑兵 / 远程 / 法术 / 轻甲 / 重甲 / 工程 / 水战 / 精锐 / 民兵 / 机械 / 界域）；给 `t_drill` / `t_blueprint` / `t_unit` / `t_faction_unit` 加 `tag_ids` JSON 数组列。
- `t_unit_tag` 字段：`code` 唯一、`name` 唯一、`description` 解释名称含义与内容、`color` 标签色值、`sort_order` 展示顺序；新建时省略 code / color 会自动生成或取默认色。

## 业务约束

- 标签名称非空且全局唯一；代码缺省时自动生成 `UT` + 随机短码。
- 操典 / 图纸 / 全局单位 / 阵营单位保存时，`tag_ids` 须为 JSON 数组且每个 ID 都对应真实标签。
- 查询时由 `UnitLibraryServiceImpl` / `FactionUnitServiceImpl` 按 `drill_id` / `blueprint_id` 动态回填 `inherited_tag_ids`（全局单位与阵营单位均返回），前端据此把来源标签标为只读继承项且不可手动移除；编辑单位不会改变继承来源。
- **来源标签联动**：修改操典/图纸的单位标签时，同步替换所有关联单位的标签——带该来源的全局单位、直接派生/制造的阵营单位，以及由这些全局单位导入的阵营单位；替换只移除旧来源标签、补入新来源标签，单位自有标签保留。全局单位切换来源时也执行同样的替换。
- 从全局单位库导入时，单位模板的标签一并带入；模板若关联了操典（`drill_id`）或单位图纸（`blueprint_id`），该来源也随导入带入阵营单位，来源标签自动继承。
- 删除标签时，Service 遍历四张表从 `tag_ids` 中摘除该 ID，保留其它标签；删除操典 / 图纸 / 单位模板时沿用原有引用清理逻辑。

## REST 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/unit-tags` | 标签列表（按 sort_order / id 排序） |
| GET | `/api/unit-tags/{id}` | 单个标签 |
| POST | `/api/unit-tags` | 新建标签 |
| PUT | `/api/unit-tags/{id}` | 更新标签 |
| DELETE | `/api/unit-tags/{id}` | 删除标签并清理所有引用 |

错误通过统一异常处理返回 400 + 中文原因，例如「单位标签名称已存在」「单位标签ID存在无效项」。

## 关键源码

- `entity/UnitTag.java`、`mapper/UnitTagMapper.java`
- `service/UnitTagService.java` / `service/impl/UnitTagServiceImpl.java`（含 `validateTagIds()` 复用校验与删除清理）
- `controller/UnitTagController.java`
- `entity/Drill.java`、`Blueprint.java`、`Unit.java`、`FactionUnit.java` 的 `tagIds` 字段；`FactionUnit.inheritedTagIds` 为 `@TableField(exist = false)` 回填字段。
- `service/impl/UnitLibraryServiceImpl.java` 与 `FactionUnitServiceImpl.java` 的标签校验 / 继承回填。
