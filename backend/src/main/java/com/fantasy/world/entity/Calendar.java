package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 历法。
 *
 * <p>所有历法共用一条「绝对年份」时间轴：正整数为公元后，负数为公元前。
 * epoch_offset 表示某历法第 1 年落在绝对轴上的位置，因此：</p>
 * <ul>
 *   <li>历法年份 -> 绝对年份：absolute = epoch_offset + (year - 1)</li>
 *   <li>绝对年份 -> 历法年份：year = absolute - epoch_offset + 1</li>
 * </ul>
 * <p>epoch_offset 越小，历法元年越早。统一时间轴据此画出各历法的先后关系。</p>
 */
@Data
@TableName("t_calendar")
public class Calendar {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 历法代号，全局唯一 */
    private String code;

    /** 历法名称，如「公历」 */
    private String name;

    /** 说明（解释名称本身的含义与内容） */
    private String description;

    /** 历法类型：SOLAR 太阳历 / LUNAR 月亮历 / LUNISOLAR 日月合历 / STELLAR 星历 / STELLUNAR 星月合历 */
    private String calendarType;

    /** 纪元名称，如「公元」「精灵纪元」 */
    private String epochName;

    /** 历法第 1 年对应的绝对年份；越小代表元年越早 */
    private Integer epochOffset;

    /** 每年月数 */
    private Integer monthsPerYear;

    /** 每月天数（简化模型） */
    private Integer daysPerMonth;

    /** 月份别称 JSON 数组，第 1 项对应第 1 月，如 ["霜月","雾月",...] */
    private String monthAliases;

    /** 年份别称模式：NONE / SEXAGENARY 六十甲子 / EARTHLY_BRANCH 十二地支 / CUSTOM 自定义 */
    private String yearAliasMode;

    /** 自定义年份别称循环 JSON 数组，CUSTOM 模式按 (year-1) mod 长度取样 */
    private String yearAliases;

    /** 时间轴上的标识色 */
    private String color;

    /** 展示顺序 */
    private Integer sortOrder;

    /** 是否启用（停用的历法不进入时间轴） */
    private Boolean enabled;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** 该历法一年的天数（查询时回填 = 每年月数 × 每月天数） */
    @TableField(exist = false)
    private Integer daysPerYear;
}
