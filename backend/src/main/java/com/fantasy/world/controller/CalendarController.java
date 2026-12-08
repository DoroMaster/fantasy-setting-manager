package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.CalendarConversion;
import com.fantasy.world.entity.Calendar;
import com.fantasy.world.service.CalendarService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 历法模块 REST 接口
 */
@RestController
@RequestMapping("/api/calendars")
@RequiredArgsConstructor
public class CalendarController {

    private final CalendarService calendarService;

    /** 全部历法（管理页） */
    @GetMapping
    public Result<List<Calendar>> list() {
        return Result.ok(calendarService.list());
    }

    /** 给定绝对年份，换算为各历法年份（时间轴用） */
    @GetMapping("/convert")
    public Result<CalendarConversion> convert(@RequestParam Integer absoluteYear) {
        return Result.ok(calendarService.convert(absoluteYear));
    }

    /** 某历法年份换算为绝对年份 */
    @GetMapping("/absolute")
    public Result<Integer> absolute(@RequestParam Long calendarId, @RequestParam Integer year) {
        return Result.ok(calendarService.toAbsolute(calendarId, year));
    }

    @GetMapping("/{id}")
    public Result<Calendar> get(@PathVariable Long id) {
        return Result.ok(calendarService.get(id));
    }

    @PostMapping
    public Result<Calendar> create(@RequestBody Calendar calendar) {
        return Result.ok(calendarService.create(calendar));
    }

    @PutMapping("/{id}")
    public Result<Calendar> update(@PathVariable Long id, @RequestBody Calendar calendar) {
        return Result.ok(calendarService.update(id, calendar));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        calendarService.delete(id);
        return Result.ok();
    }
}
