package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.PolityNode;
import com.fantasy.world.service.PolityNodeService;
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
 * 政体节点 REST 接口（DAG 发展路线）
 */
@RestController
@RequestMapping("/api/polity/nodes")
@RequiredArgsConstructor
public class PolityNodeController {

    private final PolityNodeService polityNodeService;

    /** 按类型查询节点列表 */
    @GetMapping
    public Result<List<PolityNode>> list(@RequestParam String type) {
        return Result.ok(polityNodeService.listByType(type));
    }

    /** 节点详情 */
    @GetMapping("/{id}")
    public Result<PolityNode> get(@PathVariable Long id) {
        return Result.ok(polityNodeService.getById(id));
    }

    /** 新增节点 */
    @PostMapping
    public Result<PolityNode> create(@RequestBody PolityNode node) {
        return Result.ok(polityNodeService.create(node));
    }

    /** 更新节点 */
    @PutMapping("/{id}")
    public Result<PolityNode> update(@PathVariable Long id, @RequestBody PolityNode node) {
        return Result.ok(polityNodeService.update(id, node));
    }

    /** 删除节点 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        polityNodeService.delete(id);
        return Result.ok();
    }
}
