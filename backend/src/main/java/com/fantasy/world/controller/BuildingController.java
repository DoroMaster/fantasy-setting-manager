package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.BuildingRequest;
import com.fantasy.world.dto.BuildingUnlockStatus;
import com.fantasy.world.entity.Building;
import com.fantasy.world.service.BuildingService;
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

/** 建筑全局库 REST 接口 */
@RestController
@RequestMapping("/api/buildings")
@RequiredArgsConstructor
public class BuildingController {

    private final BuildingService buildingService;

    /** 建筑列表（含解锁条件） */
    @GetMapping
    public Result<List<Building>> list() {
        return Result.ok(buildingService.listAll());
    }

    /** 建筑详情 */
    @GetMapping("/{id}")
    public Result<Building> get(@PathVariable Long id) {
        return Result.ok(buildingService.getById(id));
    }

    /** 按阵营查看全部建筑的解锁结果 */
    @GetMapping("/unlocked")
    public Result<List<BuildingUnlockStatus>> unlocked(@RequestParam Long factionId) {
        return Result.ok(buildingService.unlockStatus(factionId));
    }

    /** 新建建筑 */
    @PostMapping
    public Result<Building> create(@RequestBody BuildingRequest request) {
        return Result.ok(buildingService.create(request));
    }

    /** 更新建筑；conditions 为 null 不修改，空数组清空 */
    @PutMapping("/{id}")
    public Result<Building> update(@PathVariable Long id, @RequestBody BuildingRequest request) {
        return Result.ok(buildingService.update(id, request));
    }

    /** 删除建筑 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        buildingService.delete(id);
        return Result.ok();
    }
}
