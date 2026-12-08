package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.FactionCultureConfig;
import com.fantasy.world.dto.FactionCultureUpdate;
import com.fantasy.world.dto.FactionFaithConfig;
import com.fantasy.world.dto.FactionFaithUpdate;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.service.FactionService;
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
import java.util.Map;

/**
 * 阵营 REST 接口
 */
@RestController
@RequestMapping("/api/factions")
@RequiredArgsConstructor
public class FactionController {

    private final FactionService factionService;

    /** 阵营列表 */
    @GetMapping
    public Result<List<Faction>> list() {
        return Result.ok(factionService.listAll());
    }

    /** 阵营详情 */
    @GetMapping("/{id}")
    public Result<Faction> get(@PathVariable Long id) {
        return Result.ok(factionService.getById(id));
    }

    /** 新增阵营 */
    @PostMapping
    public Result<Faction> create(@RequestBody Faction faction) {
        return Result.ok(factionService.create(faction));
    }

    /** 更新阵营 */
    @PutMapping("/{id}")
    public Result<Faction> update(@PathVariable Long id, @RequestBody Faction faction) {
        return Result.ok(factionService.update(id, faction));
    }

    /** 删除阵营 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        factionService.delete(id);
        return Result.ok();
    }

    /** 设置阵营已研发科技 */
    @PutMapping("/{id}/techs")
    public Result<Faction> setTechs(@PathVariable Long id, @RequestBody Map<String, List<Long>> body) {
        return Result.ok(factionService.setTechs(id, body.get("techIds")));
    }

    /** 设置阵营价值观选择（每条轴一项尺度） */
    @PutMapping("/{id}/values")
    public Result<Faction> setValues(@PathVariable Long id, @RequestBody Map<String, List<Long>> body) {
        return Result.ok(factionService.setValues(id, body.get("optionIds")));
    }

    /** 查询阵营文化配置：主流 / 次要 / 官方文化 */
    @GetMapping("/{id}/cultures")
    public Result<FactionCultureConfig> getCultures(@PathVariable Long id) {
        return Result.ok(factionService.getCultures(id));
    }

    /** 保存阵营文化配置 */
    @PutMapping("/{id}/cultures")
    public Result<FactionCultureConfig> saveCultures(@PathVariable Long id,
                                                     @RequestBody FactionCultureUpdate input) {
        return Result.ok(factionService.saveCultures(id, input));
    }

    /** 查询阵营信仰配置（多项信仰 + 占比 + 态度） */
    @GetMapping("/{id}/faiths")
    public Result<FactionFaithConfig> getFaithConfig(@PathVariable Long id) {
        return Result.ok(factionService.getFaithConfig(id));
    }

    /** 保存阵营信仰配置（占比合计必须为 100%，国教至多一个） */
    @PutMapping("/{id}/faiths")
    public Result<FactionFaithConfig> saveFaithConfig(@PathVariable Long id,
                                                     @RequestBody FactionFaithUpdate input) {
        return Result.ok(factionService.saveFaithConfig(id, input));
    }
}
