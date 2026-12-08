package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.EquipmentType;
import com.fantasy.world.service.EquipmentTypeService;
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

@RestController
@RequestMapping("/api/equipment-types")
@RequiredArgsConstructor
public class EquipmentTypeController {

    private final EquipmentTypeService equipmentTypeService;

    @GetMapping
    public Result<List<EquipmentType>> list() {
        return Result.ok(equipmentTypeService.list());
    }

    @GetMapping("/tree")
    public Result<List<EquipmentType>> tree() {
        return Result.ok(equipmentTypeService.listTree());
    }

    @GetMapping("/{id}")
    public Result<EquipmentType> get(@PathVariable Long id) {
        return Result.ok(equipmentTypeService.get(id));
    }

    @PostMapping
    public Result<EquipmentType> create(@RequestBody EquipmentType node) {
        return Result.ok(equipmentTypeService.create(node));
    }

    @PutMapping("/{id}")
    public Result<EquipmentType> update(@PathVariable Long id, @RequestBody EquipmentType node) {
        return Result.ok(equipmentTypeService.update(id, node));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        equipmentTypeService.delete(id);
        return Result.ok();
    }
}
