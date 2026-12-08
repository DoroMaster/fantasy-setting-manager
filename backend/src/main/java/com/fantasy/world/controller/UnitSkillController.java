package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.UnitSkill;
import com.fantasy.world.service.UnitSkillService;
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
@RequestMapping("/api/unit-skills")
@RequiredArgsConstructor
public class UnitSkillController {

    private final UnitSkillService unitSkillService;

    @GetMapping
    public Result<List<UnitSkill>> list() {
        return Result.ok(unitSkillService.list());
    }

    @GetMapping("/{id}")
    public Result<UnitSkill> get(@PathVariable Long id) {
        return Result.ok(unitSkillService.get(id));
    }

    @PostMapping
    public Result<UnitSkill> create(@RequestBody UnitSkill skill) {
        return Result.ok(unitSkillService.create(skill));
    }

    @PutMapping("/{id}")
    public Result<UnitSkill> update(@PathVariable Long id, @RequestBody UnitSkill skill) {
        return Result.ok(unitSkillService.update(id, skill));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        unitSkillService.delete(id);
        return Result.ok();
    }
}
