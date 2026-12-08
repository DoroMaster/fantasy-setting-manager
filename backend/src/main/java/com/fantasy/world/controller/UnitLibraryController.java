package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.UnlockReference;
import com.fantasy.world.entity.Blueprint;
import com.fantasy.world.entity.Drill;
import com.fantasy.world.entity.Unit;
import com.fantasy.world.service.UnitLibraryService;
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

/** 单位全局库 REST 接口：训练操典与制造图纸 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UnitLibraryController {

    private final UnitLibraryService unitLibraryService;

    // ==================== 训练操典 ====================
    @GetMapping("/drills")
    public Result<List<Drill>> listDrills() {
        return Result.ok(unitLibraryService.listDrills());
    }

    @GetMapping("/drills/{id}")
    public Result<Drill> getDrill(@PathVariable Long id) {
        return Result.ok(unitLibraryService.getDrill(id));
    }

    @PostMapping("/drills")
    public Result<Drill> createDrill(@RequestBody Drill drill) {
        return Result.ok(unitLibraryService.createDrill(drill));
    }

    @PutMapping("/drills/{id}")
    public Result<Drill> updateDrill(@PathVariable Long id, @RequestBody Drill drill) {
        return Result.ok(unitLibraryService.updateDrill(id, drill));
    }

    @DeleteMapping("/drills/{id}")
    public Result<Void> deleteDrill(@PathVariable Long id) {
        unitLibraryService.deleteDrill(id);
        return Result.ok();
    }

    // ==================== 制造图纸 ====================
    @GetMapping("/blueprints")
    public Result<List<Blueprint>> listBlueprints(@RequestParam(required = false) String type) {
        return Result.ok(unitLibraryService.listBlueprints(type));
    }

    @GetMapping("/blueprints/{id}")
    public Result<Blueprint> getBlueprint(@PathVariable Long id) {
        return Result.ok(unitLibraryService.getBlueprint(id));
    }

    @PostMapping("/blueprints")
    public Result<Blueprint> createBlueprint(@RequestBody Blueprint blueprint) {
        return Result.ok(unitLibraryService.createBlueprint(blueprint));
    }

    @PutMapping("/blueprints/{id}")
    public Result<Blueprint> updateBlueprint(@PathVariable Long id, @RequestBody Blueprint blueprint) {
        return Result.ok(unitLibraryService.updateBlueprint(id, blueprint));
    }

    @DeleteMapping("/blueprints/{id}")
    public Result<Void> deleteBlueprint(@PathVariable Long id) {
        unitLibraryService.deleteBlueprint(id);
        return Result.ok();
    }

    // ==================== 单位列表 ====================
    @GetMapping("/units")
    public Result<List<Unit>> listUnits() {
        return Result.ok(unitLibraryService.listUnits());
    }

    @GetMapping("/units/{id}")
    public Result<Unit> getUnit(@PathVariable Long id) {
        return Result.ok(unitLibraryService.getUnit(id));
    }

    @PostMapping("/units")
    public Result<Unit> createUnit(@RequestBody Unit unit) {
        return Result.ok(unitLibraryService.createUnit(unit));
    }

    @PutMapping("/units/{id}")
    public Result<Unit> updateUnit(@PathVariable Long id, @RequestBody Unit unit) {
        return Result.ok(unitLibraryService.updateUnit(id, unit));
    }

    @DeleteMapping("/units/{id}")
    public Result<Void> deleteUnit(@PathVariable Long id) {
        unitLibraryService.deleteUnit(id);
        return Result.ok();
    }

    // ==================== 解锁需求反查 ====================
    @GetMapping("/unlock-references")
    public Result<List<UnlockReference>> listUnlockReferences() {
        return Result.ok(unitLibraryService.listUnlockReferences());
    }
}
