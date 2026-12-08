package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 某绝对年份在各历法下的对应年份，用于统一时间轴展示历法之间的关系。
 */
@Data
public class CalendarConversion {

    /** 观测的绝对年份 */
    private Integer absoluteYear;

    /** 各启用历法在该绝对年份下的年份 */
    private List<Entry> entries = new ArrayList<>();

    @Data
    public static class Entry {
        private Long calendarId;
        private String name;
        private String code;
        private String color;
        private String epochName;

        /** 该历法第 1 年对应的绝对年份 */
        private Integer epochOffset;

        /** 观测绝对年份在该历法下的年份（可能为负，表示纪元前） */
        private Integer year;

        /** 带纪元名称的可读文本，如「精灵纪元 1201 年」 */
        private String label;

        /** 该历法年份对应的别称，如「甲子」「龙腾」；未设置别称时为空 */
        private String yearAlias;
    }
}
