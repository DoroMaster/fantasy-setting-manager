package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.Race;
import com.fantasy.world.service.RaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 种族 REST 接口 */
@RestController
@RequestMapping("/api/race")
@RequiredArgsConstructor
public class RaceController {

    private final RaceService raceService;

    /** 全部种族（含特性详情与主种族名称） */
    @GetMapping
    public Result<List<Race>> list() {
        return Result.ok(raceService.listAll());
    }

    /** 种族详情 */
    @GetMapping("/{id}")
    public Result<Race> get(@PathVariable Long id) {
        return Result.ok(raceService.getById(id));
    }

    /** 新建种族 */
    @PostMapping
    public Result<Race> create(@RequestBody Race race) {
        return Result.ok(raceService.create(race));
    }

    /** 更新种族 */
    @PutMapping("/{id}")
    public Result<Race> update(@PathVariable Long id, @RequestBody Race race) {
        return Result.ok(raceService.update(id, race));
    }

    /** 删除种族 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        raceService.delete(id);
        return Result.ok();
    }
}
