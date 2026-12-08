package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.UnitTag;
import com.fantasy.world.service.UnitTagService;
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
@RequestMapping("/api/unit-tags")
@RequiredArgsConstructor
public class UnitTagController {

    private final UnitTagService unitTagService;

    @GetMapping
    public Result<List<UnitTag>> list() {
        return Result.ok(unitTagService.list());
    }

    @GetMapping("/{id}")
    public Result<UnitTag> get(@PathVariable Long id) {
        return Result.ok(unitTagService.get(id));
    }

    @PostMapping
    public Result<UnitTag> create(@RequestBody UnitTag tag) {
        return Result.ok(unitTagService.create(tag));
    }

    @PutMapping("/{id}")
    public Result<UnitTag> update(@PathVariable Long id, @RequestBody UnitTag tag) {
        return Result.ok(unitTagService.update(id, tag));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        unitTagService.delete(id);
        return Result.ok();
    }
}
