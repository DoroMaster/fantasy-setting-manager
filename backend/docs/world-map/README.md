# 世界地图设计器（后端）

世界地图以六边形网格实现；对外 REST 路径统一为 `/api/world-map`，内部实体与表名保留 `Hex*` / `t_hex_*` 作为实现细节。

## 数据模型

| 表 | 说明 |
|---|---|
| `t_hex_world` | 世界元数据：`id, name, col_count, row_count, seed, description, sort_order` |
| `t_hex_tile` | 地块：`id, world_id, col_no, row_no, terrain, landform, resources, note`，唯一键 `(world_id, col_no, row_no)` |

`resources` 以 JSON 数组字符串存储，例如 `["IRON_ORE","GOLD"]`。`col_no/row_no` 避开 MySQL 的 `row` 关键字；对外 JSON 仍使用 `col` / `row` 字段名。

## 目录与兼容矩阵

运行时唯一数据源是 `t_hex_catalog`（迁移脚本 `db/hex_catalog_migration.sql` 与 `db/hex_catalog_display_migration.sql`），`src/main/resources/hex-catalog.json` 只在表为空时作为初始种子，包含：

- `terrains`：地形代码、名称、颜色；
- `landforms`：地貌代码、名称、`allowedTerrains`；
- `resources`：资源代码、名称、颜色、`allowedTerrains`。

服务启动时从表中加载并构建索引。`GET /api/world-map/catalog` 返回当前目录（含 `slot` / `symbol` / `showOnMap`）；前端据此做笔刷预过滤，后端在每次写入时强制校验。`POST /catalog/{kind}` 与 `PUT /catalog/{kind}/{code}` 分别新增 / 编辑条目（`kind=terrain|landform|resource`）；编辑后同步刷新校验缓存，并在兼容地形收窄时清理历史地块上的失效标记。`DELETE /catalog/{kind}/{code}` 删除条目：地貌 / 资源清理地块标记，地形被使用时需用 `?replacement=CODE` 指定替换地形并同步修正兼容列表。`code` 与 `slot` 创建后不可修改且槽位不复用；资源上限 31 种。

## REST 接口

统一返回 `{ code, message, data }`，校验失败返回 HTTP 400。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/world-map/catalog` | 目录与兼容矩阵 |
| POST | `/api/world-map/catalog/{kind}` | 新增目录项；`kind=terrain|landform|resource` |
| PUT | `/api/world-map/catalog/{kind}/{code}` | 编辑目录项内容，`code` 不可变；收窄兼容地形时清理历史地块 |
| DELETE | `/api/world-map/catalog/{kind}/{code}` | 删除目录项；地形被使用时需 `?replacement=CODE` |
| GET/POST | `/api/world-map/worlds` | 世界列表 / 新建（立即生成网格） |
| GET/PUT/DELETE | `/api/world-map/worlds/{id}` | 世界详情 / 更新 / 删除（事务清理地块）；PUT 支持只传 `{ "name": "新名称" }` 改名，DELETE 级联删除全部地块 |
| GET | `/api/world-map/worlds/{worldId}/tiles?rowFrom=&rowTo=` | 地块列表，可按行分块 |
| PUT | `/api/world-map/worlds/{worldId}/tiles/batch` | 批量更新，单次 ≤300 格 |
| POST | `/api/world-map/worlds/{worldId}/generate` | 按种子重新生成整张世界；可选 `autoProvinces` / `autoSettlements` 自动重建编组 |
| GET | `/api/world-map/worlds/{worldId}/stats` | 地形/地貌/资源统计 |

旧的 `/api/maps` 与 `/api/hex` 路径已移除，不再提供兼容路由。

## 行省与定居点归属

`t_hex_tile` 的 `province_id` / `settlement_id` 只是逻辑编组，不校验地形：陆地与四类海洋地形（海岸 / 深海 / 海沟 / 洋中脊）都可以划入行省，同一行省可同时包含陆地与海洋。行省统计除 `terrain` 外额外返回 `oceanTerrain`、`landTiles`、`oceanTiles`，供前端展示陆海构成。成员更新走专用批量 UPDATE，不会覆盖地形 / 地貌 / 资源。

## 自动编组

`POST /worlds/{worldId}/generate` 请求体可带两个可选项，默认均为 `false`：

```json
{ "cols": 180, "rows": 94, "seed": "gaia-2026", "autoProvinces": true, "autoSettlements": true }
```

- `autoProvinces=true`：先删除该世界全部行省定义，再按新地形确定性划分。陆地按地形显著性 + 最远点采样选种子、多源 Dijkstra 划省；孤立陆块回填最近陆省；近岸归陆省形成陆海混合，远洋归海省，零碎海域兜底补齐。
- `autoSettlements=true`：先删除该世界全部定居点定义，再按适宜度（地形、地貌、临水、资源）选中心，按城市群 → 城市 → 乡镇 → 村庄分配名额并向邻格扩张，成员互不重叠。
- 两者都在生成接口同一事务内执行，只写归属列与编组表，不改动地块地形/地貌/资源；同名冲突由唯一名称生成器规避。数量随世界面积自适应：行省约 `陆地/180` 与 `海洋/450`，定居点约 `陆地/70`，并设上下限。
- 不勾选时保持旧行为：地块重建后原行省/定居点定义保留，但成员归属清空。

世界改名为局部更新：只提交 `name` 时，行列、种子、简介与排序保持原值；空白名称、不存在的世界 ID 均返回 400。删除操作在同一事务内先清空 `t_hex_tile` 再删除 `t_hex_world`，不会留下孤立地块。

批量更新请求体：

```json
{
  "tiles": [
    { "col": 12, "row": 30, "terrain": "HILL", "landform": "STONE_FOREST", "resources": ["IRON_ORE"], "note": "" }
  ]
}
```

写入使用 `INSERT ... ON DUPLICATE KEY UPDATE` 批量 upsert；服务端会：

1. 校验坐标在世界范围内；
2. 规范化地形/地貌/资源代码为大写；
3. 校验地貌的 `allowedTerrains` 包含当前地形；
4. 校验每个资源的 `allowedTerrains` 包含当前地形，并去重；
5. 任一不合法即整批失败并返回 400，指出具体冲突项。

## 程序化生成

`POST /generate` 接收 `cols/rows/seed`，用确定性噪声生成高度场与湿度场，再：

- 按高度分位切出海陆，低洼处成湖，高纬度与高山转冰原；
- 5 个火山热点簇；
- 山地沿最低邻格追踪约 30 条大河入海；
- 按兼容矩阵随机分配 0/1 地貌与 0～3 种资源。

同一 `seed` 对后端生成结果可复现。内置盖亚世界的种子数据由 `tools/generate_hex_seed.py` 从预览数据导入，与静态预览图一致。

## 初始化脚本

依次执行（均可重复运行）：

1. `db/hex_world_migration.sql`：建表并插入「盖亚世界」元数据；
2. `db/hex_world_seed.sql`：导入 180×94 = 16,920 个地块。

生成脚本：

- `tools/generate_hex_world_preview.py`：生成预览图、交互原型数据与模板注入；
- `tools/generate_hex_seed.py`：从预览数据生成 `hex-catalog.json`（首次启动种子）与种子 SQL；运行期目录以 `t_hex_catalog` 为准。

迁移前建议先 `mysqldump` 备份数据库。原三图层地图的 `t_map*` 表与脚本已删除。

### 地标与地下世界

新增迁移 `db/world_landmark_underground_migration.sql`（幂等）：目录表增加 `layer` / `portal`，地块表增加 `landmark`，世界表增加 `layer` / `surface_world_id` 及唯一索引 `uk_hex_world_surface`；同时灌入 6 种地标、9 种地下地形、7 种地下地貌与 3 种地下资源。`HexUnderworldInitializer` 在启动时为历史地表世界补齐对应地下世界。

接口：

- `POST /api/world-map/worlds/{id}/underworld`：创建或获取地表世界对应的地下世界，行列数与地表一致，种子为 `地表种子::underworld`；
- 目录 CRUD 的 `{kind}` 支持 `landmark`，请求体可带 `layer`、`portal`；删除时同步清理地块地标及相关兼容配置；
- `PUT /worlds/{id}/tiles/batch` 每格接受 `landmark` 字段（至多一个），后端校验层级与适用地形；`GET /worlds/{id}/stats` 返回 `landmark` 分布。

生成逻辑：`HexWorldServiceImpl.generate()` 地表重建时同步重建所有关联地下世界；地下世界单独重建时走 `generateUndergroundTiles()`，仅从 `UNDERGROUND` 地形目录取值并按兼容矩阵分配地貌与资源。

### 河流边

迁移 `db/world_river_migration.sql` 为 `t_hex_tile` 添加 `river_edges INT NOT NULL DEFAULT 0`。`HexTileUpdate.riverEdges` 接受 0..63 的 6 位掩码，空值按 0 处理，越界返回 HTTP 400；批量 upsert 会覆盖该列。生成器新建地块时写入 0。相邻地块共享同一条边时，前端在同一次批量请求里把对侧地块的反向边 `(k + 3) % 6` 一并提交，后端无需额外端点即可保持一致。
