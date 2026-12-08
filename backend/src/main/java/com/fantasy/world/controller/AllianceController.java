package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.AllianceCohesionRuleRequest;
import com.fantasy.world.dto.AllianceMemberRequest;
import com.fantasy.world.dto.AlliancePurposeLevelEffect;
import com.fantasy.world.dto.AllianceRequest;
import com.fantasy.world.entity.Alliance;
import com.fantasy.world.entity.AllianceCohesionFactor;
import com.fantasy.world.entity.AllianceCohesionItem;
import com.fantasy.world.entity.AllianceIdeology;
import com.fantasy.world.entity.AllianceIdeologySelection;
import com.fantasy.world.entity.AlliancePurpose;
import com.fantasy.world.entity.AlliancePurposeCohesionModifier;
import com.fantasy.world.entity.AllianceRule;
import com.fantasy.world.entity.AllianceValueSelection;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.service.AllianceService;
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

/** 阵营联盟 REST 接口 */
@RestController
@RequestMapping("/api/alliances")
@RequiredArgsConstructor
public class AllianceController {

    private final AllianceService allianceService;

    /** 一次性取得目的库、团结度条目库、理念库与联盟列表 */
    @GetMapping("/bootstrap")
    public Result<Map<String, Object>> bootstrap() {
        return Result.ok(allianceService.bootstrap());
    }

    @GetMapping
    public Result<List<Alliance>> listAll() {
        return Result.ok(allianceService.listAll());
    }

    @GetMapping("/{id}")
    public Result<Alliance> getById(@PathVariable Long id) {
        return Result.ok(allianceService.getById(id));
    }

    @PostMapping
    public Result<Alliance> create(@RequestBody AllianceRequest request) {
        return Result.ok(allianceService.create(request));
    }

    @PutMapping("/{id}")
    public Result<Alliance> update(@PathVariable Long id, @RequestBody AllianceRequest request) {
        return Result.ok(allianceService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        allianceService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/members")
    public Result<Alliance> addMember(@PathVariable Long id,
                                      @RequestBody AllianceMemberRequest request) {
        return Result.ok(allianceService.addMember(id, request == null ? null : request.getFactionId()));
    }

    @DeleteMapping("/{id}/members/{factionId}")
    public Result<Alliance> removeMember(@PathVariable Long id, @PathVariable Long factionId) {
        return Result.ok(allianceService.removeMember(id, factionId));
    }

    /** 按最新阵营数据重算全部联盟团结度与等级 */
    @PostMapping("/recalculate")
    public Result<List<Alliance>> recalculate() {
        return Result.ok(allianceService.recalculateAll());
    }

    // ---------------- 联盟目的库子模块 ----------------

    @GetMapping("/purposes")
    public Result<List<AlliancePurpose>> listPurposes() {
        return Result.ok(allianceService.listPurposes());
    }

    @PostMapping("/purposes")
    public Result<AlliancePurpose> createPurpose(@RequestBody AlliancePurpose input) {
        return Result.ok(allianceService.createPurpose(input));
    }

    @PutMapping("/purposes/{id}")
    public Result<AlliancePurpose> updatePurpose(@PathVariable Long id,
                                                 @RequestBody AlliancePurpose input) {
        return Result.ok(allianceService.updatePurpose(id, input));
    }

    @DeleteMapping("/purposes/{id}")
    public Result<Void> deletePurpose(@PathVariable Long id) {
        allianceService.deletePurpose(id);
        return Result.ok();
    }

    @PutMapping("/purposes/{id}/modifiers")
    public Result<List<AlliancePurposeCohesionModifier>> savePurposeModifiers(
            @PathVariable Long id, @RequestBody Map<String, Integer> modifiers) {
        return Result.ok(allianceService.savePurposeModifiers(id, modifiers));
    }

    @PutMapping("/purposes/{id}/level-effects")
    public Result<List<AlliancePurposeLevelEffect>> savePurposeLevelEffects(
            @PathVariable Long id, @RequestBody List<AlliancePurposeLevelEffect> effects) {
        return Result.ok(allianceService.savePurposeLevelEffects(id, effects));
    }

    // ---------------- 团结度管理子模块 ----------------

    @PutMapping("/cohesion-items/{id}/rule")
    public Result<AllianceCohesionItem> saveCohesionItemRule(
            @PathVariable Long id, @RequestBody AllianceCohesionRuleRequest request) {
        return Result.ok(allianceService.saveCohesionItemRule(id, request));
    }

    // ---------------- 联盟原则库子模块 ----------------

    @GetMapping("/ideologies")
    public Result<List<AllianceIdeology>> listIdeologies() {
        return Result.ok(allianceService.listIdeologies());
    }

    @PostMapping("/ideologies")
    public Result<AllianceIdeology> createIdeology(@RequestBody AllianceIdeology input) {
        return Result.ok(allianceService.createIdeology(input));
    }

    @PutMapping("/ideologies/{id}")
    public Result<AllianceIdeology> updateIdeology(@PathVariable Long id,
                                                   @RequestBody AllianceIdeology input) {
        return Result.ok(allianceService.updateIdeology(id, input));
    }

    @DeleteMapping("/ideologies/{id}")
    public Result<Void> deleteIdeology(@PathVariable Long id) {
        allianceService.deleteIdeology(id);
        return Result.ok();
    }

    /** 整表设置联盟原则与等级；联盟等级决定可设置数量上限 */
    @PostMapping("/{id}/ideologies")
    public Result<Alliance> setIdeologySelections(@PathVariable Long id,
                                                  @RequestBody List<AllianceIdeologySelection> selections) {
        return Result.ok(allianceService.setIdeologySelections(id, selections));
    }

    // ---------------- 联盟价值观 ----------------

    /** 联盟可选价值观轴：通用 + 已采用目的的联盟目的特有轴 */
    @GetMapping("/{id}/value-axes")
    public Result<List<ValueAxis>> listValueAxes(@PathVariable Long id) {
        return Result.ok(allianceService.listValueAxes(id));
    }

    /** 整表设置联盟价值观：一条轴选一档 */
    @PostMapping("/{id}/values")
    public Result<Alliance> saveValueSelections(@PathVariable Long id,
                                               @RequestBody List<AllianceValueSelection> selections) {
        return Result.ok(allianceService.saveValueSelections(id, selections));
    }

    // ---------------- 自定义团结度条目 ----------------

    @PostMapping("/{id}/factors")
    public Result<AllianceCohesionFactor> createFactor(@PathVariable Long id,
                                                       @RequestBody AllianceCohesionFactor input) {
        return Result.ok(allianceService.createFactor(id, input));
    }

    @PutMapping("/{id}/factors/{factorId}")
    public Result<AllianceCohesionFactor> updateFactor(@PathVariable Long id,
                                                       @PathVariable Long factorId,
                                                       @RequestBody AllianceCohesionFactor input) {
        return Result.ok(allianceService.updateFactor(id, factorId, input));
    }

    @DeleteMapping("/{id}/factors/{factorId}")
    public Result<Void> deleteFactor(@PathVariable Long id, @PathVariable Long factorId) {
        allianceService.deleteFactor(id, factorId);
        return Result.ok();
    }

    // ---------------- 联盟规则 ----------------

    @PostMapping("/{id}/rules")
    public Result<AllianceRule> createRule(@PathVariable Long id, @RequestBody AllianceRule input) {
        return Result.ok(allianceService.createRule(id, input));
    }

    @PutMapping("/{id}/rules/{ruleId}")
    public Result<AllianceRule> updateRule(@PathVariable Long id, @PathVariable Long ruleId,
                                           @RequestBody AllianceRule input) {
        return Result.ok(allianceService.updateRule(id, ruleId, input));
    }

    @DeleteMapping("/{id}/rules/{ruleId}")
    public Result<Void> deleteRule(@PathVariable Long id, @PathVariable Long ruleId) {
        allianceService.deleteRule(id, ruleId);
        return Result.ok();
    }
}
