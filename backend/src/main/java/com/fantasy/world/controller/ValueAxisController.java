package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.entity.ValueOption;
import com.fantasy.world.service.ValueAxisService;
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
 * 价值观模块 REST 接口
 */
@RestController
@RequestMapping("/api/value/axes")
@RequiredArgsConstructor
public class ValueAxisController {

    private final ValueAxisService valueAxisService;

    /** 全部价值观轴（管理页） */
    @GetMapping
    public Result<List<ValueAxis>> list() {
        return Result.ok(valueAxisService.listAll());
    }

    /** 某阵营可选的价值观轴（通用 + 其主流文化与官方文化特有） */
    @GetMapping("/available")
    public Result<List<ValueAxis>> available(@RequestParam(required = false) Long factionId) {
        return Result.ok(valueAxisService.listForFaction(factionId));
    }

    /** 轴详情（含五个尺度） */
    @GetMapping("/{id}")
    public Result<ValueAxis> get(@PathVariable Long id) {
        return Result.ok(valueAxisService.getById(id));
    }

    /** 新建轴（可连同五个尺度一起提交；不提交则生成零值尺度） */
    @PostMapping
    public Result<ValueAxis> create(@RequestBody ValueAxis axis) {
        return Result.ok(valueAxisService.create(axis));
    }

    /** 更新轴基本信息 */
    @PutMapping("/{id}")
    public Result<ValueAxis> update(@PathVariable Long id, @RequestBody ValueAxis axis) {
        return Result.ok(valueAxisService.update(id, axis));
    }

    /** 删除轴 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        valueAxisService.delete(id);
        return Result.ok();
    }

    /** 更新某一档尺度的五项理念增减 */
    @PutMapping("/{axisId}/options/{optionId}")
    public Result<ValueOption> updateOption(@PathVariable Long axisId,
                                            @PathVariable Long optionId,
                                            @RequestBody ValueOption option) {
        return Result.ok(valueAxisService.updateOption(axisId, optionId, option));
    }
}
