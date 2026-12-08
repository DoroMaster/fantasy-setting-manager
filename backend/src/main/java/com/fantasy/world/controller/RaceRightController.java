package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.RaceRight;
import com.fantasy.world.entity.RaceRightOption;
import com.fantasy.world.service.RaceRightService;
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

/** 种族权利 REST 接口（政体编辑页使用） */
@RestController
@RequestMapping("/api/race/rights")
@RequiredArgsConstructor
public class RaceRightController {

    private final RaceRightService raceRightService;

    @GetMapping
    public Result<List<RaceRight>> list() {
        return Result.ok(raceRightService.listAll());
    }

    @GetMapping("/{id}")
    public Result<RaceRight> get(@PathVariable Long id) {
        return Result.ok(raceRightService.getById(id));
    }

    @PostMapping
    public Result<RaceRight> create(@RequestBody RaceRight right) {
        return Result.ok(raceRightService.create(right));
    }

    @PutMapping("/{id}")
    public Result<RaceRight> update(@PathVariable Long id, @RequestBody RaceRight right) {
        return Result.ok(raceRightService.update(id, right));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        raceRightService.delete(id);
        return Result.ok();
    }

    /** 新增档位 */
    @PostMapping("/{rightId}/options")
    public Result<RaceRightOption> createOption(@PathVariable Long rightId, @RequestBody RaceRightOption option) {
        return Result.ok(raceRightService.createOption(rightId, option));
    }

    /** 更新档位（含解锁目标） */
    @PutMapping("/{rightId}/options/{optionId}")
    public Result<RaceRightOption> updateOption(@PathVariable Long rightId, @PathVariable Long optionId,
                                                @RequestBody RaceRightOption option) {
        return Result.ok(raceRightService.updateOption(rightId, optionId, option));
    }

    @DeleteMapping("/{rightId}/options/{optionId}")
    public Result<Void> deleteOption(@PathVariable Long rightId, @PathVariable Long optionId) {
        raceRightService.deleteOption(rightId, optionId);
        return Result.ok();
    }
}
