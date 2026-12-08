package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.Faith;
import com.fantasy.world.entity.FaithClassic;
import com.fantasy.world.entity.FaithDoctrine;
import com.fantasy.world.entity.FaithDoctrineGroup;
import com.fantasy.world.entity.FaithIdeal;
import com.fantasy.world.service.FaithService;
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
 * 信仰模块 REST 接口：信仰基础设定、派系组织库、经典库与理念库。
 * 派系组织引用与价值观由派系接口 /api/faith-sects 管理。
 */
@RestController
@RequestMapping("/api/faiths")
@RequiredArgsConstructor
public class FaithController {

    private final FaithService faithService;

    @GetMapping
    public Result<List<Faith>> list() {
        return Result.ok(faithService.listAll());
    }

    @GetMapping("/{id}")
    public Result<Faith> get(@PathVariable Long id) {
        return Result.ok(faithService.getById(id));
    }

    @PostMapping
    public Result<Faith> create() {
        return Result.ok(faithService.create());
    }

    @PutMapping("/{id}")
    public Result<Faith> update(@PathVariable Long id, @RequestBody Faith faith) {
        return Result.ok(faithService.update(id, faith));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        faithService.delete(id);
        return Result.ok();
    }

    /** 派系组织分组列表（大类 → 分组） */
    @GetMapping("/doctrine-groups")
    public Result<List<FaithDoctrineGroup>> listDoctrineGroups() {
        return Result.ok(faithService.listDoctrineGroups());
    }

    /** 新建派系组织分组 */
    @PostMapping("/doctrine-groups")
    public Result<FaithDoctrineGroup> createDoctrineGroup(@RequestBody FaithDoctrineGroup group) {
        return Result.ok(faithService.createDoctrineGroup(group));
    }

    /** 更新派系组织分组 */
    @PutMapping("/doctrine-groups/{id}")
    public Result<FaithDoctrineGroup> updateDoctrineGroup(@PathVariable Long id, @RequestBody FaithDoctrineGroup group) {
        return Result.ok(faithService.updateDoctrineGroup(id, group));
    }

    /** 删除派系组织分组（级联删除分组内选项与派系引用） */
    @DeleteMapping("/doctrine-groups/{id}")
    public Result<Void> deleteDoctrineGroup(@PathVariable Long id) {
        faithService.deleteDoctrineGroup(id);
        return Result.ok();
    }

    /** 同大类内上移 / 下移分组：direction=up|down */
    @PutMapping("/doctrine-groups/{id}/move")
    public Result<List<FaithDoctrineGroup>> moveDoctrineGroup(@PathVariable Long id, @RequestParam String direction) {
        return Result.ok(faithService.moveDoctrineGroup(id, direction));
    }

    /** 派系组织选项库列表（按大类 → 分组 → 选项） */
    @GetMapping("/doctrines")
    public Result<List<FaithDoctrine>> listDoctrines() {
        return Result.ok(faithService.listDoctrines());
    }

    /** 新建派系组织 */
    @PostMapping("/doctrines")
    public Result<FaithDoctrine> createDoctrine(@RequestBody FaithDoctrine doctrine) {
        return Result.ok(faithService.createDoctrine(doctrine));
    }

    /** 更新派系组织 */
    @PutMapping("/doctrines/{id}")
    public Result<FaithDoctrine> updateDoctrine(@PathVariable Long id, @RequestBody FaithDoctrine doctrine) {
        return Result.ok(faithService.updateDoctrine(id, doctrine));
    }

    /** 删除派系组织 */
    @DeleteMapping("/doctrines/{id}")
    public Result<Void> deleteDoctrine(@PathVariable Long id) {
        faithService.deleteDoctrine(id);
        return Result.ok();
    }

    /** 同分组内上移 / 下移派系组织：direction=up|down */
    @PutMapping("/doctrines/{id}/move")
    public Result<List<FaithDoctrine>> moveDoctrine(@PathVariable Long id, @RequestParam String direction) {
        return Result.ok(faithService.moveDoctrine(id, direction));
    }

    /** 全局经典库列表 */
    @GetMapping("/classics")
    public Result<List<FaithClassic>> listClassics() {
        return Result.ok(faithService.listClassics());
    }

    /** 经典库新建 */
    @PostMapping("/classics")
    public Result<FaithClassic> createClassic(@RequestBody FaithClassic classic) {
        return Result.ok(faithService.createClassic(classic));
    }

    /** 经典库更新 */
    @PutMapping("/classics/{id}")
    public Result<FaithClassic> updateClassic(@PathVariable Long id, @RequestBody FaithClassic classic) {
        return Result.ok(faithService.updateClassic(id, classic));
    }

    /** 经典库删除（同时清理所有信仰的引用） */
    @DeleteMapping("/classics/{id}")
    public Result<Void> deleteClassic(@PathVariable Long id) {
        faithService.deleteClassic(id);
        return Result.ok();
    }

    /** 某信仰引用的经典列表 */
    @GetMapping("/{id}/classics")
    public Result<List<FaithClassic>> classics(@PathVariable Long id) {
        return Result.ok(faithService.getById(id).getClassics());
    }

    /** 重写信仰引用的经典（经典库 ID 列表，整体替换） */
    @PutMapping("/{id}/classics")
    public Result<Faith> saveClassics(@PathVariable Long id, @RequestBody List<Long> classicIds) {
        return Result.ok(faithService.saveClassics(id, classicIds));
    }

    /** 全局理念库列表 */
    @GetMapping("/ideals")
    public Result<List<FaithIdeal>> listIdeals() {
        return Result.ok(faithService.listIdeals());
    }

    /** 理念库新建 */
    @PostMapping("/ideals")
    public Result<FaithIdeal> createIdeal(@RequestBody FaithIdeal ideal) {
        return Result.ok(faithService.createIdeal(ideal));
    }

    /** 理念库更新 */
    @PutMapping("/ideals/{id}")
    public Result<FaithIdeal> updateIdeal(@PathVariable Long id, @RequestBody FaithIdeal ideal) {
        return Result.ok(faithService.updateIdeal(id, ideal));
    }

    /** 理念库删除（同时清理所有经典对该理念的引用） */
    @DeleteMapping("/ideals/{id}")
    public Result<Void> deleteIdeal(@PathVariable Long id) {
        faithService.deleteIdeal(id);
        return Result.ok();
    }

    /** 某部经典包含的理念列表 */
    @GetMapping("/classics/{id}/ideals")
    public Result<List<FaithIdeal>> classicIdeals(@PathVariable Long id) {
        return Result.ok(faithService.listClassicIdeals(id));
    }

    /** 重写某部经典包含的理念（理念库 ID 列表，整体替换） */
    @PutMapping("/classics/{id}/ideals")
    public Result<FaithClassic> saveClassicIdeals(@PathVariable Long id, @RequestBody List<Long> idealIds) {
        return Result.ok(faithService.saveClassicIdeals(id, idealIds));
    }

}
