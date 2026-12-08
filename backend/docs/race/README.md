# 种族模块（后端）

种族权利档位（`t_race_right_option`）可设**时代限制**、**所需科技**与**五项理念下限**，阵营保存权利选择时统一校验；详见 [时代体系](../era/README.md)。

## 数据模型

| 表 | 说明 |
|---|---|
| `t_race` | 种族：`id / name / description / parent_id / gender_limit / portrait_template_id`。`parent_id` 为空表示主种族，非空表示亚种。`gender_limit` 为性别限制，见下表。`portrait_template_id` 为可复用的角色形象模板 ID，亚种未绑定时继承主种族模板。 |

性别限制 `gender_limit` 合法值：`BOTH` 男女两性（默认） / `MALE_ONLY` 只有男性 / `FEMALE_ONLY` 只有女性 / `HERMAPHRODITE` 双性别 / `NONE` 无性别；历史数据与空值统一回退为 `BOTH`。
| `t_race_trait` | 种族特性：`id / name / type / description` + 五项理念增减 `destruction / fusion / order / reason / nature`（`order` 为保留字，SQL 中转义）。 |
| `t_race_trait_link` | 种族-特性多对多关联：`race_id / trait_id`，复合主键。 |
| `t_race_trait_exclusive` | 特性互斥关联：`trait_id / exclusive_trait_id`，双向存储两行。 |

特性类型 `type` 合法值：`ENVIRONMENT` 环境适应 / `TOLERANCE` 身体耐受 / `MOTION` 行动机能 / `COGNITION` 认知机能 / `PHYSIOLOGY` 生理异能 / `ARCANE` 魔力亲和。种族特性只描述生理事实；文化与社群意识形态已独立为文化模块，见 [文化模块](../culture/README.md)。

## 业务约束（RaceServiceImpl / RaceTraitServiceImpl）

1. **亚种保留特性**：创建或更新亚种（`parent_id != null`）时，其提交的特性列表中必须至少包含一项主种族已有特性，否则返回 400「亚种必须保留至少一个主种族的特性」。
2. **主种族关系无环**：沿 `parent_id` 向上追溯，若回到自身或出现重复节点则拒绝保存；不能将自身设为主种族。
3. **特性互斥**：同一种族不能同时拥有两项互斥特性；互斥关系在写入时双向落库（A↔B 写两行），更新任一方的互斥列表时先双向清除旧关系再重建，因此另一方查询时同步生效。
4. **删除保护**：
   - 删除主种族时若仍存在亚种，拒绝删除，需先调整亚种归属。
   - 删除特性时若它是某亚种「保留的最后一项主种族特性」，拒绝删除；否则级联清理互斥关系与所有种族的特性关联。
5. **理念取值**：特性五项理念增减每项必须在 `-10 ~ 10`，不要求五项合计为 0（区别于价值观尺度）。当前种族特性仅作设定管理，不参与阵营社会发展度计算。
6. **性别限制**：种族的 `gender_limit` 必须是上述五类之一，非法值返回 400；留空或历史空值自动回退 `BOTH`。
7. **形象模板**：`portrait_template_id` 为空表示未绑定，可留空；亚种未绑定时由 `/api/portrait/resolve` 自动继承主种族的模板。模板由角色形象模块维护，支持多个种族复用同一套。

## REST 接口

统一返回体 `{ code, message, data }`；业务校验失败返回 HTTP 400，`message` 为中文原因。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/race` | 全部种族，含 `traitIds` / `traits` / `parentName` |
| GET | `/api/race/{id}` | 种族详情 |
| POST | `/api/race` | 新建种族 |
| PUT | `/api/race/{id}` | 更新种族（含特性列表与亚种归属） |
| DELETE | `/api/race/{id}` | 删除种族 |
| GET | `/api/race/traits` | 全部特性，含 `exclusiveIds` |
| GET | `/api/race/traits/{id}` | 特性详情 |
| POST | `/api/race/traits` | 新建特性 |
| PUT | `/api/race/traits/{id}` | 更新特性（含互斥列表，双向重建） |
| DELETE | `/api/race/traits/{id}` | 删除特性（带亚种约束保护） |

请求体示例（种族）：

```json
{ "name": "高等精灵", "description": "精研魔法的精灵分支", "parentId": 2, "genderLimit": "BOTH", "traitIds": [1, 2, 8] }
```

请求体示例（特性）：

```json
{ "name": "法术亲和", "type": "MAGIC", "description": "与魔力共鸣",
  "destruction": 0, "fusion": 2, "order": 0, "reason": 2, "nature": 0, "exclusiveIds": [6] }
```

## 关键源码

- 实体：`entity/Race.java`、`entity/RaceTrait.java`
- Mapper：`mapper/RaceMapper.java`、`RaceTraitMapper.java`、`RaceTraitLinkMapper.java`、`RaceTraitExclusiveMapper.java`
- Service：`service/RaceService.java`、`RaceTraitService.java` 及 `service/impl/` 下实现
- Controller：`controller/RaceController.java`、`RaceTraitController.java`
- 迁移脚本：`src/main/resources/db/race_migration.sql`（幂等，含 5 个种族与 8 项特性种子数据）、`race_gender_migration.sql`（幂等加 `gender_limit` 列，默认 BOTH）、`portrait_migration.sql`（幂等加 `portrait_template_id` 列，并建立角色形象三表）

## 验收记录

接口层 8 项约束测试全部通过：互斥双向、亚种创建/更新保留约束、互斥种族拒绝、特性删除保护、理念越界拒绝、有亚种主种族删除拒绝。
