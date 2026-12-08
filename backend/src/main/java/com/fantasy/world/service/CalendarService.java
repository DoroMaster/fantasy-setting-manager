package com.fantasy.world.service;

import com.fantasy.world.dto.CalendarConversion;
import com.fantasy.world.entity.Calendar;

import java.util.List;

public interface CalendarService {

    /** 全部历法（含一年天数回填），按排序号与 ID 升序 */
    List<Calendar> list();

    /** 时间轴使用的启用历法 */
    List<Calendar> listEnabled();

    Calendar get(Long id);

    Calendar create(Calendar calendar);

    Calendar update(Long id, Calendar calendar);

    void delete(Long id);

    /**
     * 给定绝对年份，换算为各启用历法下的年份。
     * year = absoluteYear - epochOffset + 1
     */
    CalendarConversion convert(Integer absoluteYear);

    /**
     * 给定某历法及其年份，换算为绝对年份。
     * absolute = epochOffset + (year - 1)
     */
    Integer toAbsolute(Long calendarId, Integer year);
}
