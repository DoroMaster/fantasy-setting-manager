# 装备类型模块（后端）

装备类型采用两级树形全局库：父节点为装备类型（武器 / 护甲 / 道具 / 能源核心），子节点为装备类别（单手剑 / 长矛 / 饰品等）。与单位、图纸等全局库相互独立，供后续装备配置引用。

## 数据表与迁移

- `db/equipment_type_migration.sql`（幂等）：建 `t_equipment_type`，写入 4 个装备类型与 13 个装备类别。根节点按名称判重，子节点按「父节点 + 名称」判重，复跑不覆盖人工编辑。
- 字段：`parent_id` 为空表示装备类型，非空表示装备类别；`node_type` 取 `TYPE` / `CATEGORY`；`name` 为节点名，`description` 解释名称含义与内容，`sort_order` 控制同级排序；`parent_name` / `child_count` / `children` 为查询回填字段，不落库。

## 规则

- 类别必须选择所属装备类型，类型不能带 `parent_id`；同级名称唯一。
- 新建时未指定排序号则取同级最大值 + 10。
- 更新类别时禁止把父节点设为自身后代；类型不可直接改成有子节点的类别。
- 删除类别直接删除；删除类型时在同一事务中先删除其全部子类别，再删除类型本身。

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/equipment-types` | 平铺列表（回填父名称与子节点数） |
| GET | `/api/equipment-types/tree` | 树形列表：装备类型 → 装备类别 |
| GET | `/api/equipment-types/{id}` | 节点详情 |
| POST | `/api/equipment-types` | 新建（body `{ parentId, nodeType, name, description, sortOrder }`） |
| PUT | `/api/equipment-types/{id}` | 更新节点 |
| DELETE | `/api/equipment-types/{id}` | 删除节点（装备类型级联删除子类别） |

错误均通过统一异常处理返回 400 + 中文原因，例如「节点名称不能为空」「同级下已存在同名节点」「上级节点必须是装备类型」。

## 代码结构

- 实体 `entity/EquipmentType.java`；Mapper `mapper/EquipmentTypeMapper.java`（含 `countChildren()`）。
- 服务 `service/EquipmentTypeService.java` / `service/impl/EquipmentTypeServiceImpl.java`：树构建、校验、排序号生成与级联删除。
- 控制器 `controller/EquipmentTypeController.java`：REST 接口，统一返回 `Result<T>`。
