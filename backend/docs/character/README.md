# 角色模块（后端）

角色模块把「人物」从阵营与单位体系中独立出来：角色可属于多个阵营或完全独立，拥有五档位阶、职业 / 传奇类型 / 理念特技三段技能构成，并通过特质、野心与技能加点汇总五项社会理念。

迁移脚本：`src/main/resources/db/character_module_migration.sql`（幂等，可重复执行）；角色所属文化脚本：`src/main/resources/db/character_culture_migration.sql`（幂等，须在角色模块迁移之后执行）；角色信仰脚本：`src/main/resources/db/character_faith_migration.sql`（幂等，须在角色文化迁移之后执行）；特质扩充脚本：`src/main/resources/db/character_trait_seed_migration.sql`（幂等，须在角色模块迁移之后执行，按稳定 code 补入 29 个特质与双向互斥）；形象脚本顺序：`portrait_migration.sql` → `portrait_part_stretch_migration.sql` → `portrait_universal_zindex_migration.sql` → `portrait_accessory_offset_migration.sql`（均幂等）。

## 数据模型

| 表 | 说明 |
|---|---|
| `t_character` | 角色主表：姓名、称号、位阶、性别、种族、所属文化（唯一）、信仰（至多一个，可空）、外貌、价值观选择与个人信条、阵营 / 身份 / 特质 / 特技引用、职业 / 传奇 / 野心引用、技能加点与野心进度 |
| `t_character_identity` | 全局身份库（贵族 / 平民 / 学者等，可多选，含五项理念影响） |
| `t_character_trait` | 全局特质库：倾向（GOOD / BAD / NEUTRAL）、互斥特质、五项理念影响 |
| `t_character_career` | 全局职业库：每个角色必选一个职业，每个职业持有独立技能树 |
| `t_character_legend` | 全局传奇类型库：仅传奇及以上可选，可限制种族、职业与五项理念下限 |
| `t_character_perk` | 全局理念特技库：来源限制、理念下限与五项理念影响；按位阶开放槽位 |
| `t_character_ambition` | 全局野心库：多个小目标、一个终极目标、五级理念影响 |
| `t_character_skill_node` | 职业 / 传奇共用的技能树节点表，用 `owner_type=CAREER/LEGEND` 区分 |
| `t_portrait_template` / `t_portrait_part` / `t_character_portrait` | 角色形象：可复用模板（画布尺寸与统一锚点）、PNG 贴片部件（HEAD/BODY、性别、锚点/偏移/缩放/横纵拉伸/Z 层）、角色组合（只存部件 ID，不存合成图）。`portrait_migration.sql` 同时把角色性别归一为 `MALE/FEMALE/UNDEFINED` 枚举，非法值返回 400 |
| `t_portrait_universal_part` | 通用部件库（跨模板共享）：`library` = BACKGROUND（背景，铺满画布）/ ACCESSORY（通用配件，锚点叠加），含锚点/偏移/缩放/横纵拉伸/Z 层/性别；`portrait_universal_zindex_migration.sql` 同时给所有部件加 `z_index`，并给角色组合加 `background_part_id` / `accessory_part_ids`。合成按 Z 层升序（背景 0 / 身体 10 / 配件 15~25 / 头部 30） |
| `t_character_portrait.accessory_offsets` | `portrait_accessory_offset_migration.sql` 增加的角色级配件位置覆盖 JSON：`配件ID -> {offsetX, offsetY}`，数值是相对通用配件库默认偏移的额外偏移。保存时仅允许调整当前已选配件、范围 -4096~4096，零偏移不落库；删除通用配件时同步清理引用与位置覆盖 |

角色位阶复用 `UnitRank`：核心 / 精英 / 冠军 / 传奇 / 神话。数据库列名为 `unit_rank`，Java 属性为 `unitRank`，通过 `@JsonProperty("rank")` 保持接口字段为 `rank`，规避 MySQL 8 的 `RANK` 保留字问题。

`faction_ids`、`identity_ids`、`trait_ids`、`perk_ids`、`career_skills`、`legend_skills` 均以 JSON 字符串落库；`ideology` 为查询时回填的 `@TableField(exist = false)` 计算字段，不写库。

## REST 接口

| 资源 | 方法与路径 | 说明 |
|---|---|---|
| 角色 | `GET/POST /api/characters` | 列表 / 新建 |
| 角色 | `GET/PUT/DELETE /api/characters/{id}` | 详情 / 更新 / 删除 |
| 身份 | `GET/POST /api/character-identities` | 列表 / 新建 |
| 身份 | `GET/PUT/DELETE /api/character-identities/{id}` | 详情 / 更新 / 删除 |
| 特质 | `GET/POST /api/character-traits` | 列表 / 新建 |
| 特质 | `GET/PUT/DELETE /api/character-traits/{id}` | 详情 / 更新 / 删除 |
| 职业 | `GET/POST /api/character-careers` | 列表 / 新建 |
| 职业 | `GET/PUT/DELETE /api/character-careers/{id}` | 详情 / 更新 / 删除 |
| 传奇类型 | `GET/POST /api/character-legends` | 列表 / 新建 |
| 传奇类型 | `GET/PUT/DELETE /api/character-legends/{id}` | 详情 / 更新 / 删除 |
| 理念特技 | `GET/POST /api/character-perks` | 列表 / 新建 |
| 理念特技 | `GET/PUT/DELETE /api/character-perks/{id}` | 详情 / 更新 / 删除 |
| 野心 | `GET/POST /api/character-ambitions` | 列表 / 新建 |
| 野心 | `GET/PUT/DELETE /api/character-ambitions/{id}` | 详情 / 更新 / 删除 |
| 技能节点 | `GET /api/character-skill-nodes?ownerType=&ownerId=` | 按职业 / 传奇类型查询技能树 |
| 技能节点 | `GET/POST /api/character-skill-nodes` | 详情 / 新建 |
| 技能节点 | `PUT/DELETE /api/character-skill-nodes/{id}` | 更新 / 删除 |
| 价值观 | `GET /api/characters/{id}/value-axes` | 角色可用价值观轴（含受约束轴的可选档位） |
| 价值观 | `PUT /api/characters/{id}/values` | 保存价值观选择（个人信条走角色主编辑页） |

统一返回体为 `{ code, message, data }`；业务校验失败由 `GlobalExceptionHandler` 转为 HTTP 400 + 中文说明。

## 核心规则

### 角色保存校验（`CharacterServiceImpl`）

- 姓名必填，代码唯一；位阶必须属于五档枚举。
- 所属文化必选且唯一：`culture_id` 不能为空，且必须指向存在的文化；文化删除时若仍被角色引用会被阻止。
- 信仰至多一个且可空：`faith_id` 取自 `t_faith`（与阵营官方信仰同一口径），非空时须指向存在的信仰；清空时通过显式 `set(null)` 写回，因 MyBatis-Plus 的 `updateById` 会跳过 null；信仰删除时若仍被角色选用会被阻止。
- 价值观为「一条轴选一档」，落库为 `value_selections`（JSON 对象「轴ID -> 档位ID」）；原 `value_notes` 自由文本迁移为 `value_beliefs`（个人信条）。
- 角色可用价值观轴 = 通用轴 + 所属文化的文化特有轴 + 所属信仰的信仰特有轴；档位取「文化所选档位 ±2」与「信仰所选档位 ±2」两个范围的交集（截断到五档边界），例如文化选「穷兵黩武」+ 信仰选「固若金汤」时角色只能选「按兵不动」；来源选中立档时 ±2 覆盖五档，等价于不约束。
- 保存价值观时：轴不存在或档位不属于该轴会报错；轴因文化 / 信仰变更而关闭、或档位超出尺度限制时自动剔除。
- 价值观所选档位的五项理念增减计入角色社会理念汇总（与阵营口径一致，每档五项合计为 0）。
- 更新角色时若未提交 `code` / `valueSelections` / `valueBeliefs` / `goalProgress`，保留数据库原值，避免局部更新造成代码漂移或覆盖弹窗内的选择。
- 阵营可多选或留空；身份与特质可多选，特质互斥双方不能同时出现在同一角色上。
- 每个身份可配置五项理念影响（`-10 ~ 10`，空值归一为 0），角色所选身份的影响计入社会理念汇总。
- 角色所属种族的全部特性都会把五项理念影响计入社会理念汇总；亚种沿用自身特性列表，不额外回溯主种族特性。
- 职业必选一个；未选传奇类型时禁止写入传奇技能加点。
- 只有传奇及以上位阶可选择传奇类型；传奇类型可限制种族、职业与五项理念下限。
- 理念特技槽位按位阶开放：核心 0 / 精英 1 / 冠军 2 / 传奇 3 / 神话 4；特技可限制种族、职业、传奇类型与理念下限。
- 技能加点须属于当前职业 / 传奇类型，等级在 `1~maxLevel`，并满足同树前置节点达到设定等级（缺省 Lv1）。
- 目标进度落库为 `goal_progress`（JSON 对象「`ambitionId` + `small`（索引 -> 进度）+ `final`（进度）」），每项进度包含 `completed` / `count` / `note`；次数限定 `0 ~ 20`，勾选后至少 1 次，未勾选时次数与说明清空。
- 野心全局库的每个小目标与终极目标均配置 `experience`（声望经验，`0 ~ 10000`）；角色累计声望 = 各已完成目标的 `count × experience` 之和。
- 切换野心时旧进度作废；进度按当前野心的小目标数量截断，避免库里增删目标后错位。
- 野心等级由 `CharacterAmbitionLevel.levelOf(renown)` 计算：达到 100 / 250 / 450 / 700 / 1000 声望分别获得 1 / 2 / 3 / 4 / 5 级，不足 100 为 0 级「尚无声望」；0 级不产生野心理念影响。旧字段 `small_goal_completions` / `final_goal_completed` 在保存时同步回写兼容汇总。
- 业务错误统一抛出 `IllegalArgumentException`。

### 技能树校验（`CharacterLibraryServiceImpl`）

- 节点须属于 `CAREER` 或 `LEGEND`，并绑定对应职业 / 传奇类型。
- 前置节点必须在同一棵树中，保存时递归检查无环。
- 每个前置节点可设置 `1 ~ 前置节点 maxLevel` 的等级需求，保存在 `pre_level_requirements`（JSON 对象「前置节点ID -> 所需等级」），未配置按 Lv1 处理。
- 降低某节点最大等级时，若后续节点要求该节点达到更高等级，则拒绝保存；删除节点会同步清理其他节点中的对应等级需求。
- 每项理念影响限定 `-10 ~ 10`，空值归一为 0；最大等级限定 `1 ~ 5`。
- 删除节点会清理其他节点的前置引用，以及所有角色在该树上的加点记录。
- 删除职业 / 传奇类型会清理角色引用、相关限制引用与整棵技能树。

### 社会理念汇总（`IdeologyValues`）

角色模块的传奇类型与理念特技下限中，`NULL` 或 `0` 均表示不限制该理念；负数与正数一样作为真实下限参与校验。五项理念来源包括：

1. 职业技能树加点：节点每级影响 × 加点等级。
2. 传奇技能树加点：同上。
3. 价值观所选档位的五项理念增减。
4. 角色所属种族的全部种族特性五项理念影响。
5. 身份的五项理念影响。
6. 特质的五项理念影响。
7. 理念特技的五项理念影响。
8. 当前野心等级对应的五级影响。

服务端在 `list()` 与 `get()` 时回填 `ideology`；角色保存时先用汇总结果校验传奇与特技下限，再落库。

## 关键类

| 类 | 职责 |
|---|---|
| `common/IdeologyValues.java` | 五项理念累加、按等级倍数累加、下限校验 |
| `common/CharacterAmbitionLevel.java` | 声望经验阈值（100/250/450/700/1000）、野心等级计算与 0~5 级名称 |
| `common/UnitRank.java` | 五档位阶校验、名称、色值、槽位序号 |
| `entity/Character*.java` | 角色主表与六类全局库 / 技能树实体 |
| `service/CharacterService.java` | 角色 CRUD 与完整规则校验 |
| `service/CharacterLibraryService.java` | 六类全局库与技能树节点 CRUD、引用清理 |
| `controller/Character*.java` | REST 路由 |
| `common/CharacterGender.java`、`common/PortraitGender.java`、`common/PortraitPartType.java` | 角色性别 / 部件性别 / 部件类型枚举与映射 |
| `service/PortraitService.java`、`controller/PortraitController.java` | 形象模板与部件 CRUD、通用部件库 CRUD（`/api/portrait/universal`）、PNG 上传、按种族性别限制解析（含通用部件）、角色组合保存（背景单选 + 配件多选，均校验库归属与性别） |

## 种子数据

迁移脚本按稳定 `code` 幂等写入：身份 12、特质 12、职业 6、传奇类型 5、理念特技 8、野心 6、技能节点 33，以及 1 位示例角色「阿尔文」；`character_trait_seed_migration.sql` 再补入 29 个特质，最终特质库共 41 个（正面 16 / 中性 7 / 负面 18）。技能节点第二 / 第三层通过 `sort_order` 相邻关系设置了前置依赖。`character_culture_migration.sql` 另按稳定 `code` 补入 6 位角色（莉薇娅 / 布罗姆 / 杜林 / 塞菈 / 梅拉 / 凯尔），分别绑定城邦契约、荒野逐风、地底矿脉、星辰秘仪、沧澜远洋与焰峰炉火文化；历史角色统一回填到城邦契约文化。
