package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.TechNode;
import com.fantasy.world.service.TechNodeService;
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
 * 科技树节点 REST 接口
 */
@RestController
@RequestMapping("/api/tech/nodes")
@RequiredArgsConstructor
public class TechNodeController {

    private final TechNodeService techNodeService;

    /** 全部节点，可按 treeId 过滤到某张标签卡 */
    @GetMapping
    public Result<List<TechNode>> list(@RequestParam(required = false) Long treeId) {
        return Result.ok(treeId == null ? techNodeService.listAll() : techNodeService.listByTree(treeId));
    }

    /** 节点详情 */
    @GetMapping("/{id}")
    public Result<TechNode> get(@PathVariable Long id) {
        return Result.ok(techNodeService.getById(id));
    }

    /** 新增节点 */
    @PostMapping
    public Result<TechNode> create(@RequestBody TechNode node) {
        return Result.ok(techNodeService.create(node));
    }

    /** 更新节点 */
    @PutMapping("/{id}")
    public Result<TechNode> update(@PathVariable Long id, @RequestBody TechNode node) {
        return Result.ok(techNodeService.update(id, node));
    }

    /** 删除节点 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        techNodeService.delete(id);
        return Result.ok();
    }
}
