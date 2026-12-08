package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.CharacterAmbition;
import com.fantasy.world.entity.CharacterCareer;
import com.fantasy.world.entity.CharacterIdentity;
import com.fantasy.world.entity.CharacterLegend;
import com.fantasy.world.entity.CharacterPerk;
import com.fantasy.world.entity.CharacterSkillNode;
import com.fantasy.world.entity.CharacterTrait;
import com.fantasy.world.service.CharacterLibraryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 角色模块全局库与技能树 REST 接口。 */
@RestController
@RequiredArgsConstructor
public class CharacterLibraryController {

    private final CharacterLibraryService service;

    // 身份
    @GetMapping("/api/character-identities")
    public Result<List<CharacterIdentity>> listIdentities() { return Result.ok(service.listIdentities()); }
    @GetMapping("/api/character-identities/{id}")
    public Result<CharacterIdentity> getIdentity(@PathVariable Long id) { return Result.ok(service.getIdentity(id)); }
    @PostMapping("/api/character-identities")
    public Result<CharacterIdentity> createIdentity(@RequestBody CharacterIdentity row) { return Result.ok(service.createIdentity(row)); }
    @PutMapping("/api/character-identities/{id}")
    public Result<CharacterIdentity> updateIdentity(@PathVariable Long id, @RequestBody CharacterIdentity row) { return Result.ok(service.updateIdentity(id, row)); }
    @DeleteMapping("/api/character-identities/{id}")
    public Result<Void> deleteIdentity(@PathVariable Long id) { service.deleteIdentity(id); return Result.ok(); }

    // 特质
    @GetMapping("/api/character-traits")
    public Result<List<CharacterTrait>> listTraits() { return Result.ok(service.listTraits()); }
    @GetMapping("/api/character-traits/{id}")
    public Result<CharacterTrait> getTrait(@PathVariable Long id) { return Result.ok(service.getTrait(id)); }
    @PostMapping("/api/character-traits")
    public Result<CharacterTrait> createTrait(@RequestBody CharacterTrait row) { return Result.ok(service.createTrait(row)); }
    @PutMapping("/api/character-traits/{id}")
    public Result<CharacterTrait> updateTrait(@PathVariable Long id, @RequestBody CharacterTrait row) { return Result.ok(service.updateTrait(id, row)); }
    @DeleteMapping("/api/character-traits/{id}")
    public Result<Void> deleteTrait(@PathVariable Long id) { service.deleteTrait(id); return Result.ok(); }

    // 职业
    @GetMapping("/api/character-careers")
    public Result<List<CharacterCareer>> listCareers() { return Result.ok(service.listCareers()); }
    @GetMapping("/api/character-careers/{id}")
    public Result<CharacterCareer> getCareer(@PathVariable Long id) { return Result.ok(service.getCareer(id)); }
    @PostMapping("/api/character-careers")
    public Result<CharacterCareer> createCareer(@RequestBody CharacterCareer row) { return Result.ok(service.createCareer(row)); }
    @PutMapping("/api/character-careers/{id}")
    public Result<CharacterCareer> updateCareer(@PathVariable Long id, @RequestBody CharacterCareer row) { return Result.ok(service.updateCareer(id, row)); }
    @DeleteMapping("/api/character-careers/{id}")
    public Result<Void> deleteCareer(@PathVariable Long id) { service.deleteCareer(id); return Result.ok(); }

    // 传奇类型
    @GetMapping("/api/character-legends")
    public Result<List<CharacterLegend>> listLegends() { return Result.ok(service.listLegends()); }
    @GetMapping("/api/character-legends/{id}")
    public Result<CharacterLegend> getLegend(@PathVariable Long id) { return Result.ok(service.getLegend(id)); }
    @PostMapping("/api/character-legends")
    public Result<CharacterLegend> createLegend(@RequestBody CharacterLegend row) { return Result.ok(service.createLegend(row)); }
    @PutMapping("/api/character-legends/{id}")
    public Result<CharacterLegend> updateLegend(@PathVariable Long id, @RequestBody CharacterLegend row) { return Result.ok(service.updateLegend(id, row)); }
    @DeleteMapping("/api/character-legends/{id}")
    public Result<Void> deleteLegend(@PathVariable Long id) { service.deleteLegend(id); return Result.ok(); }

    // 理念特技
    @GetMapping("/api/character-perks")
    public Result<List<CharacterPerk>> listPerks() { return Result.ok(service.listPerks()); }
    @GetMapping("/api/character-perks/{id}")
    public Result<CharacterPerk> getPerk(@PathVariable Long id) { return Result.ok(service.getPerk(id)); }
    @PostMapping("/api/character-perks")
    public Result<CharacterPerk> createPerk(@RequestBody CharacterPerk row) { return Result.ok(service.createPerk(row)); }
    @PutMapping("/api/character-perks/{id}")
    public Result<CharacterPerk> updatePerk(@PathVariable Long id, @RequestBody CharacterPerk row) { return Result.ok(service.updatePerk(id, row)); }
    @DeleteMapping("/api/character-perks/{id}")
    public Result<Void> deletePerk(@PathVariable Long id) { service.deletePerk(id); return Result.ok(); }

    // 野心
    @GetMapping("/api/character-ambitions")
    public Result<List<CharacterAmbition>> listAmbitions() { return Result.ok(service.listAmbitions()); }
    @GetMapping("/api/character-ambitions/{id}")
    public Result<CharacterAmbition> getAmbition(@PathVariable Long id) { return Result.ok(service.getAmbition(id)); }
    @PostMapping("/api/character-ambitions")
    public Result<CharacterAmbition> createAmbition(@RequestBody CharacterAmbition row) { return Result.ok(service.createAmbition(row)); }
    @PutMapping("/api/character-ambitions/{id}")
    public Result<CharacterAmbition> updateAmbition(@PathVariable Long id, @RequestBody CharacterAmbition row) { return Result.ok(service.updateAmbition(id, row)); }
    @DeleteMapping("/api/character-ambitions/{id}")
    public Result<Void> deleteAmbition(@PathVariable Long id) { service.deleteAmbition(id); return Result.ok(); }

    // 技能树节点
    @GetMapping("/api/character-skill-nodes")
    public Result<List<CharacterSkillNode>> listSkillNodes(@RequestParam(required = false) String ownerType,
                                                            @RequestParam(required = false) Long ownerId) {
        return Result.ok(service.listSkillNodes(ownerType, ownerId));
    }
    @GetMapping("/api/character-skill-nodes/{id}")
    public Result<CharacterSkillNode> getSkillNode(@PathVariable Long id) { return Result.ok(service.getSkillNode(id)); }
    @PostMapping("/api/character-skill-nodes")
    public Result<CharacterSkillNode> createSkillNode(@RequestBody CharacterSkillNode row) { return Result.ok(service.createSkillNode(row)); }
    @PutMapping("/api/character-skill-nodes/{id}")
    public Result<CharacterSkillNode> updateSkillNode(@PathVariable Long id, @RequestBody CharacterSkillNode row) { return Result.ok(service.updateSkillNode(id, row)); }
    @DeleteMapping("/api/character-skill-nodes/{id}")
    public Result<Void> deleteSkillNode(@PathVariable Long id) { service.deleteSkillNode(id); return Result.ok(); }
}
