package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.RaceTrait;
import com.fantasy.world.service.RaceTraitService;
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

/** 种族特性 REST 接口 */
@RestController
@RequestMapping("/api/race/traits")
@RequiredArgsConstructor
public class RaceTraitController {

    private final RaceTraitService raceTraitService;

    /** 全部特性（含互斥关系） */
    @GetMapping
    public Result<List<RaceTrait>> list() {
        return Result.ok(raceTraitService.listAll());
    }

    /** 特性详情 */
    @GetMapping("/{id}")
    public Result<RaceTrait> get(@PathVariable Long id) {
        return Result.ok(raceTraitService.getById(id));
    }

    /** 新建特性 */
    @PostMapping
    public Result<RaceTrait> create(@RequestBody RaceTrait trait) {
        return Result.ok(raceTraitService.create(trait));
    }

    /** 更新特性 */
    @PutMapping("/{id}")
    public Result<RaceTrait> update(@PathVariable Long id, @RequestBody RaceTrait trait) {
        return Result.ok(raceTraitService.update(id, trait));
    }

    /** 删除特性 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        raceTraitService.delete(id);
        return Result.ok();
    }
}
