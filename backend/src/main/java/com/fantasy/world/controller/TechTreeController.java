package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.TechTree;
import com.fantasy.world.service.TechTreeService;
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
 * 科技树标签卡 REST 接口
 */
@RestController
@RequestMapping("/api/tech/trees")
@RequiredArgsConstructor
public class TechTreeController {

    private final TechTreeService techTreeService;

    /** 全部标签卡 */
    @GetMapping
    public Result<List<TechTree>> list() {
        return Result.ok(techTreeService.listAll());
    }

    /** 标签卡详情 */
    @GetMapping("/{id}")
    public Result<TechTree> get(@PathVariable Long id) {
        return Result.ok(techTreeService.getById(id));
    }

    /** 新增标签卡 */
    @PostMapping
    public Result<TechTree> create(@RequestBody TechTree tree) {
        return Result.ok(techTreeService.create(tree));
    }

    /** 更新标签卡 */
    @PutMapping("/{id}")
    public Result<TechTree> update(@PathVariable Long id, @RequestBody TechTree tree) {
        return Result.ok(techTreeService.update(id, tree));
    }

    /** 删除标签卡；卡下节点迁移到 targetTreeId */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, @RequestParam(required = false) Long targetTreeId) {
        techTreeService.delete(id, targetTreeId);
        return Result.ok();
    }
}
