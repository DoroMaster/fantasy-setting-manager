package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.DiplomacyActionMatrixDto;
import com.fantasy.world.dto.DiplomacyMatrixDto;
import com.fantasy.world.entity.DiplomacyAction;
import com.fantasy.world.entity.DiplomacyAttitude;
import com.fantasy.world.entity.DiplomacyImpact;
import com.fantasy.world.entity.DiplomacyStance;
import com.fantasy.world.service.DiplomacyActionMatrixService;
import com.fantasy.world.service.DiplomacyActionService;
import com.fantasy.world.service.DiplomacyService;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 外交姿态 / 态度 / 固定影响 / 影响表 REST 接口 */
@RestController
@RequestMapping("/api/diplomacy")
@RequiredArgsConstructor
public class DiplomacyController {

    private final DiplomacyService diplomacyService;
    private final DiplomacyActionService diplomacyActionService;
    private final DiplomacyActionMatrixService actionMatrixService;

    /** 一次性取得姿态、态度、固定影响与外交互动库，供管理页初始化 */
    @GetMapping("/bootstrap")
    public Result<Map<String, Object>> bootstrap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("stances", diplomacyService.listStances());
        data.put("attitudes", diplomacyService.listAttitudes());
        data.put("impacts", diplomacyService.listImpacts());
        data.put("actions", diplomacyActionService.listActions());
        return Result.ok(data);
    }

    /** 外交互动库（固定条目，只读） */
    @GetMapping("/actions")
    public Result<List<DiplomacyAction>> listActions() {
        return Result.ok(diplomacyActionService.listActions());
    }

    @GetMapping("/stances")
    public Result<List<DiplomacyStance>> listStances() {
        return Result.ok(diplomacyService.listStances());
    }

    @PostMapping("/stances")
    public Result<DiplomacyStance> createStance(@RequestBody DiplomacyStance input) {
        return Result.ok(diplomacyService.createStance(input));
    }

    @PutMapping("/stances/{id}")
    public Result<DiplomacyStance> updateStance(@PathVariable Long id, @RequestBody DiplomacyStance input) {
        return Result.ok(diplomacyService.updateStance(id, input));
    }

    @DeleteMapping("/stances/{id}")
    public Result<Void> deleteStance(@PathVariable Long id) {
        diplomacyService.deleteStance(id);
        return Result.ok();
    }

    @GetMapping("/attitudes")
    public Result<List<DiplomacyAttitude>> listAttitudes() {
        return Result.ok(diplomacyService.listAttitudes());
    }

    @PostMapping("/attitudes")
    public Result<DiplomacyAttitude> createAttitude(@RequestBody DiplomacyAttitude input) {
        return Result.ok(diplomacyService.createAttitude(input));
    }

    @PutMapping("/attitudes/{id}")
    public Result<DiplomacyAttitude> updateAttitude(@PathVariable Long id, @RequestBody DiplomacyAttitude input) {
        return Result.ok(diplomacyService.updateAttitude(id, input));
    }

    @DeleteMapping("/attitudes/{id}")
    public Result<Void> deleteAttitude(@PathVariable Long id) {
        diplomacyService.deleteAttitude(id);
        return Result.ok();
    }

    /** 固定触发条件只读 */
    @GetMapping("/impacts")
    public Result<List<DiplomacyImpact>> listImpacts() {
        return Result.ok(diplomacyService.listImpacts());
    }

    /** 按姿态读取影响表；未手调的单元格返回默认计算值 */
    @GetMapping("/matrix")
    public Result<DiplomacyMatrixDto> getMatrix(@RequestParam Long stanceId) {
        return Result.ok(diplomacyService.getMatrix(stanceId));
    }

    @PutMapping("/matrix/cell")
    public Result<DiplomacyMatrixDto> saveCell(@RequestBody Map<String, Object> body) {
        return Result.ok(diplomacyService.saveCell(
                toLong(body == null ? null : body.get("stanceId")),
                toLong(body == null ? null : body.get("attitudeId")),
                toLong(body == null ? null : body.get("impactId")),
                toInt(body == null ? null : body.get("value"))));
    }

    /** 按姿态恢复默认影响表（会覆盖该姿态下所有手调值） */
    @PostMapping("/matrix/{stanceId}/reset")
    public Result<DiplomacyMatrixDto> resetMatrix(@PathVariable Long stanceId) {
        return Result.ok(diplomacyService.resetMatrix(stanceId));
    }

    /** 按姿态读取外交互动表；未手调的单元格返回默认计算值 */
    @GetMapping("/action-matrix")
    public Result<DiplomacyActionMatrixDto> getActionMatrix(@RequestParam Long stanceId) {
        return Result.ok(actionMatrixService.getMatrix(stanceId));
    }

    @PutMapping("/action-matrix/cell")
    public Result<DiplomacyActionMatrixDto> saveActionCell(@RequestBody Map<String, Object> body) {
        return Result.ok(actionMatrixService.saveCell(
                toLong(body == null ? null : body.get("stanceId")),
                toLong(body == null ? null : body.get("attitudeId")),
                toLong(body == null ? null : body.get("actionId")),
                toInt(body == null ? null : body.get("value"))));
    }

    /** 按姿态恢复默认互动表（会覆盖该姿态下所有手调值） */
    @PostMapping("/action-matrix/{stanceId}/reset")
    public Result<DiplomacyActionMatrixDto> resetActionMatrix(@PathVariable Long stanceId) {
        return Result.ok(actionMatrixService.resetMatrix(stanceId));
    }

    private static Long toLong(Object value) {
        if (value == null) return null;
        return value instanceof Number ? ((Number) value).longValue() : Long.valueOf(value.toString());
    }

    private static Integer toInt(Object value) {
        if (value == null) return null;
        return value instanceof Number ? ((Number) value).intValue() : Integer.valueOf(value.toString());
    }
}
