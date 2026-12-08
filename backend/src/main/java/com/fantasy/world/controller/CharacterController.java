package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.CharacterValueRequest;
import com.fantasy.world.entity.Character;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.service.CharacterService;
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
@RequestMapping("/api/characters")
@RequiredArgsConstructor
public class CharacterController {

    private final CharacterService characterService;

    @GetMapping
    public Result<List<Character>> list() {
        return Result.ok(characterService.list());
    }

    @GetMapping("/{id}")
    public Result<Character> get(@PathVariable Long id) {
        return Result.ok(characterService.get(id));
    }

    @PostMapping
    public Result<Character> create(@RequestBody Character character) {
        return Result.ok(characterService.create(character));
    }

    @PutMapping("/{id}")
    public Result<Character> update(@PathVariable Long id, @RequestBody Character character) {
        return Result.ok(characterService.update(id, character));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        characterService.delete(id);
        return Result.ok();
    }

    /** 角色可选的价值观轴：通用轴 + 所属文化特有轴 + 所属信仰特有轴 */
    @GetMapping("/{id}/value-axes")
    public Result<List<ValueAxis>> valueAxes(@PathVariable Long id) {
        return Result.ok(characterService.listValueAxes(id));
    }

    /** 保存角色的价值观选择与个人信条 */
    @PutMapping("/{id}/values")
    public Result<Character> updateValues(@PathVariable Long id, @RequestBody CharacterValueRequest request) {
        return Result.ok(characterService.updateValues(id, request.getSelections(), request.getBeliefs()));
    }
}
