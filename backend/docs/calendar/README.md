# 历法模块（后端）

涉及文件：`entity/Calendar.java`、`mapper/CalendarMapper.java`、`service/CalendarService.java`、`service/impl/CalendarServiceImpl.java`、`controller/CalendarController.java`、`dto/CalendarConversion.java`、`util/CalendarAliases.java`；建表脚本 `src/main/resources/db/calendar_migration.sql`；增量迁移 `calendar_type_migration.sql`、`calendar_alias_migration.sql`。

## 数据模型

`t_calendar` 一行一套历法：

| 字段 | 含义 |
|---|---|
| `code` / `name` / `description` | 代号（全局唯一）/ 名称 / 说明（解释名称本身的含义与内容） |
| `calendar_type` | 历法类型：`SOLAR` 太阳历 / `LUNAR` 月亮历 / `LUNISOLAR` 日月合历 / `STELLAR` 星历 / `STELLUNAR` 星月合历，默认 `SOLAR` |
| `epoch_name` | 纪元名称，如「公元」「精灵纪元」 |
| `epoch_offset` | 历法第 1 年对应的绝对年份；越小代表元年越早，可为负 |
| `months_per_year` / `days_per_month` | 每年月数 / 每月天数（历法构造设定） |
| `month_aliases` | 月份别称 JSON 数组，第 1 项对应第 1 月；超出长度的月份回退「第 N 月」 |
| `year_alias_mode` | 年份别称模式：`NONE` / `SEXAGENARY` 六十甲子 / `EARTHLY_BRANCH` 十二地支 / `CUSTOM` 自定义，默认 `NONE` |
| `year_aliases` | `CUSTOM` 模式的年份别称循环 JSON 数组，按 `(year-1) mod 长度` 取样 |
| `color` | 时间轴上的标识色 |
| `sort_order` / `enabled` | 展示顺序 / 是否启用（停用的不进时间轴） |

一年的天数 `daysPerYear = months_per_year × days_per_month` 为查询时回填的非库字段。

## 换算口径

所有历法共用「绝对年份」时间轴（正整数为公元后，负数为公元前）：

- 历法年份 → 绝对年份：`absolute = epoch_offset + (year - 1)`（`toAbsolute()`）
- 绝对年份 → 历法年份：`year = absolute - epoch_offset + 1`（`convert()`）

`convert(absoluteYear)` 遍历所有启用历法，返回每套历法的 `{ year, label, yearAlias }`，其中 `label` 为带纪元名称的可读文本（`year <= 0` 时写为「前 N 年」），`yearAlias` 为年份别称。前端 `utils/calendars.js` 与此处同构。

## 别称口径

别称只影响展示，不改变年份与绝对年份的换算。计算集中在 `util/CalendarAliases.java`（与前端 `utils/calendars.js` 同构）：

- **月份别称**：按第 N 月取 `month_aliases[N-1]`；未设置或越界时显示「第 N 月」。
- **年份别称**：
  - `SEXAGENARY` = 六十甲子（天干 10 × 地支 12，60 年一轮）；
  - `EARTHLY_BRANCH` = 十二地支（12 年一轮）；
  - `CUSTOM` = 读取 `year_aliases` 数组循环；
  - `NONE` = 无别称。
  - 取样下标 `((year - 1) % 长度 + 长度) % 长度`，负数年份（纪元前）同样循环。
- 预设循环由 `CalendarAliases.preset()` 生成，JSON 解析失败时回退空数组，不会导致接口报错。

## 校验与约束

- 名称、代号非空且代号全局唯一（更新时排除自身）。
- 历法类型须为上述五种之一（提交非法值返回 400）；留空时新建默认 `SOLAR`，更新时保留原值。
- 年份别称模式须为 `NONE` / `SEXAGENARY` / `EARTHLY_BRANCH` / `CUSTOM` 之一（非法值 400）；留空默认 `NONE`，更新时保留原值。
- 每年月数、每月天数至少为 1；未提交的字段在更新时先补回原值再校验，避免 `updateById` 跳过 null 或被默认值覆盖造成漂移。
- 删除历法不级联其他模块（历法当前为独立设定模块）。

## REST 接口

见根 README「REST 接口一览」的历法部分，统一返回 `{ code, message, data }`，校验失败返回 HTTP 400 并给出中文原因。
