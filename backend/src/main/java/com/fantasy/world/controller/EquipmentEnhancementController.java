package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.EquipmentEnhancement;
import com.fantasy.world.service.EquipmentEnhancementService;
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

/** 装备强化全局库 REST 接口 */
@RestController
@RequestMapping("/api/equipment-enhancements")
@RequiredArgsConstructor
public class EquipmentEnhancementController {

    private final EquipmentEnhancementService equipmentEnhancementService;

    @GetMapping
    public Result<List<EquipmentEnhancement>> list() {
        return Result.ok(equipmentEnhancementService.list());
    }

    @GetMapping("/{id}")
    public Result<EquipmentEnhancement> get(@PathVariable Long id) {
        return Result.ok(equipmentEnhancementService.get(id));
    }

    @PostMapping
    public Result<EquipmentEnhancement> create(@RequestBody EquipmentEnhancement enhancement) {
        return Result.ok(equipmentEnhancementService.create(enhancement));
    }

    @PutMapping("/{id}")
    public Result<EquipmentEnhancement> update(@PathVariable Long id,
                                               @RequestBody EquipmentEnhancement enhancement) {
        return Result.ok(equipmentEnhancementService.update(id, enhancement));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        equipmentEnhancementService.delete(id);
        return Result.ok();
    }
}
