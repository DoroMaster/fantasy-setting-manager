package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.dto.CalendarConversion;
import com.fantasy.world.entity.Calendar;
import com.fantasy.world.mapper.CalendarMapper;
import com.fantasy.world.service.CalendarService;
import com.fantasy.world.util.CalendarAliases;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CalendarServiceImpl implements CalendarService {

    /** 允许的历法类型 */
    private static final Set<String> VALID_TYPES = Set.of(
            "SOLAR", "LUNAR", "LUNISOLAR", "STELLAR", "STELLUNAR");

    private final CalendarMapper mapper;

    @Override
    public List<Calendar> list() {
        List<Calendar> rows = sorted();
        for (Calendar row : rows) fillDaysPerYear(row);
        return rows;
    }

    @Override
    public List<Calendar> listEnabled() {
        List<Calendar> rows = mapper.selectList(Wrappers.lambdaQuery(Calendar.class)
                .eq(Calendar::getEnabled, true)
                .orderByAsc(Calendar::getSortOrder)
                .orderByAsc(Calendar::getId));
        for (Calendar row : rows) fillDaysPerYear(row);
        return rows;
    }

    @Override
    public Calendar get(Long id) {
        Calendar row = require(id);
        fillDaysPerYear(row);
        return row;
    }

    @Override
    public Calendar create(Calendar calendar) {
        calendar.setId(null);
        validate(calendar, null);
        normalize(calendar);
        mapper.insert(calendar);
        return get(calendar.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Calendar update(Long id, Calendar calendar) {
        Calendar existing = require(id);
        calendar.setId(id);
        // updateById 会跳过 null；先把未提交的字段补回原值，避免被默认值覆盖
        if (calendar.getName() == null) calendar.setName(existing.getName());
        if (calendar.getCode() == null) calendar.setCode(existing.getCode());
        if (calendar.getDescription() == null) calendar.setDescription(existing.getDescription());
        if (calendar.getCalendarType() == null) calendar.setCalendarType(existing.getCalendarType());
        if (calendar.getEpochName() == null) calendar.setEpochName(existing.getEpochName());
        if (calendar.getEpochOffset() == null) calendar.setEpochOffset(existing.getEpochOffset());
        if (calendar.getMonthsPerYear() == null) calendar.setMonthsPerYear(existing.getMonthsPerYear());
        if (calendar.getDaysPerMonth() == null) calendar.setDaysPerMonth(existing.getDaysPerMonth());
        if (calendar.getMonthAliases() == null) calendar.setMonthAliases(existing.getMonthAliases());
        if (calendar.getYearAliasMode() == null) calendar.setYearAliasMode(existing.getYearAliasMode());
        if (calendar.getYearAliases() == null) calendar.setYearAliases(existing.getYearAliases());
        if (calendar.getColor() == null) calendar.setColor(existing.getColor());
        if (calendar.getSortOrder() == null) calendar.setSortOrder(existing.getSortOrder());
        if (calendar.getEnabled() == null) calendar.setEnabled(existing.getEnabled());
        validate(calendar, id);
        normalize(calendar);
        mapper.updateById(calendar);
        return get(id);
    }

    @Override
    public void delete(Long id) {
        require(id);
        mapper.deleteById(id);
    }

    @Override
    public CalendarConversion convert(Integer absoluteYear) {
        if (absoluteYear == null) {
            throw new IllegalArgumentException("缺少绝对年份");
        }
        CalendarConversion result = new CalendarConversion();
        result.setAbsoluteYear(absoluteYear);
        for (Calendar calendar : listEnabled()) {
            int offset = calendar.getEpochOffset() == null ? 0 : calendar.getEpochOffset();
            int year = absoluteYear - offset + 1;
            CalendarConversion.Entry entry = new CalendarConversion.Entry();
            entry.setCalendarId(calendar.getId());
            entry.setName(calendar.getName());
            entry.setCode(calendar.getCode());
            entry.setColor(calendar.getColor());
            entry.setEpochName(calendar.getEpochName());
            entry.setEpochOffset(offset);
            entry.setYear(year);
            String epoch = StringUtils.hasText(calendar.getEpochName()) ? calendar.getEpochName() : "元年";
            String era = year <= 0 ? "前" + (1 - year) : String.valueOf(year);
            entry.setLabel(epoch + " " + era + " 年");
            entry.setYearAlias(CalendarAliases.yearAlias(calendar, year));
            result.getEntries().add(entry);
        }
        return result;
    }

    @Override
    public Integer toAbsolute(Long calendarId, Integer year) {
        if (year == null) throw new IllegalArgumentException("缺少历法年份");
        Calendar calendar = require(calendarId);
        int offset = calendar.getEpochOffset() == null ? 0 : calendar.getEpochOffset();
        return offset + year - 1;
    }

    private List<Calendar> sorted() {
        return mapper.selectList(Wrappers.lambdaQuery(Calendar.class)
                .orderByAsc(Calendar::getSortOrder)
                .orderByAsc(Calendar::getId));
    }

    private Calendar require(Long id) {
        if (id == null) throw new IllegalArgumentException("缺少历法ID");
        Calendar calendar = mapper.selectById(id);
        if (calendar == null) throw new IllegalArgumentException("历法不存在");
        return calendar;
    }

    private void validate(Calendar calendar, Long excludeId) {
        if (!StringUtils.hasText(calendar.getName())) throw new IllegalArgumentException("历法名称不能为空");
        calendar.setName(calendar.getName().trim());
        if (!StringUtils.hasText(calendar.getCode())) throw new IllegalArgumentException("历法代号不能为空");
        calendar.setCode(calendar.getCode().trim());
        LambdaQueryWrapper<Calendar> query = Wrappers.lambdaQuery(Calendar.class)
                .eq(Calendar::getCode, calendar.getCode());
        if (excludeId != null) query.ne(Calendar::getId, excludeId);
        if (mapper.selectCount(query) > 0) {
            throw new IllegalArgumentException("历法代号已存在：" + calendar.getCode());
        }
        if (calendar.getMonthsPerYear() != null && calendar.getMonthsPerYear() < 1) {
            throw new IllegalArgumentException("每年月数至少为 1");
        }
        if (calendar.getDaysPerMonth() != null && calendar.getDaysPerMonth() < 1) {
            throw new IllegalArgumentException("每月天数至少为 1");
        }
        if (calendar.getCalendarType() != null && !VALID_TYPES.contains(calendar.getCalendarType())) {
            throw new IllegalArgumentException("历法类型不合法：" + calendar.getCalendarType());
        }
        if (calendar.getYearAliasMode() != null && !CalendarAliases.VALID_MODES.contains(calendar.getYearAliasMode())) {
            throw new IllegalArgumentException("年份别称模式不合法：" + calendar.getYearAliasMode());
        }
    }

    private void normalize(Calendar calendar) {
        if (!StringUtils.hasText(calendar.getCalendarType())) calendar.setCalendarType("SOLAR");
        if (calendar.getEpochOffset() == null) calendar.setEpochOffset(0);
        if (calendar.getMonthsPerYear() == null) calendar.setMonthsPerYear(12);
        if (calendar.getDaysPerMonth() == null) calendar.setDaysPerMonth(30);
        if (!StringUtils.hasText(calendar.getMonthAliases())) calendar.setMonthAliases("[]");
        if (!StringUtils.hasText(calendar.getYearAliasMode())) calendar.setYearAliasMode("NONE");
        if (!StringUtils.hasText(calendar.getYearAliases())) calendar.setYearAliases("[]");
        if (!StringUtils.hasText(calendar.getEpochName())) calendar.setEpochName("元年");
        if (!StringUtils.hasText(calendar.getColor())) calendar.setColor("#d8b45a");
        if (calendar.getSortOrder() == null) calendar.setSortOrder(nextSortOrder());
        if (calendar.getEnabled() == null) calendar.setEnabled(true);
    }

    private void fillDaysPerYear(Calendar calendar) {
        int months = calendar.getMonthsPerYear() == null ? 12 : calendar.getMonthsPerYear();
        int days = calendar.getDaysPerMonth() == null ? 30 : calendar.getDaysPerMonth();
        calendar.setDaysPerYear(months * days);
    }

    private int nextSortOrder() {
        Calendar last = mapper.selectList(Wrappers.lambdaQuery(Calendar.class)
                .orderByDesc(Calendar::getSortOrder)
                .last("LIMIT 1"))
                .stream().findFirst().orElse(null);
        return last == null || last.getSortOrder() == null ? 10 : last.getSortOrder() + 10;
    }
}
