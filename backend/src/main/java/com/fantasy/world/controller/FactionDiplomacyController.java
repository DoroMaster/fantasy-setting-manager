package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.FactionDiplomacyDto;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.service.DiplomacyActionService;
import com.fantasy.world.service.FactionDiplomacyService;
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

/** 阵营外交标签页 REST 接口 */
@RestController
@RequestMapping("/api/factions/{factionId}/diplomacy")
@RequiredArgsConstructor
public class FactionDiplomacyController {

    private final FactionDiplomacyService factionDiplomacyService;
    private final DiplomacyActionService diplomacyActionService;

    /** 与其余阵营的关系及预测评价 */
    @GetMapping("/relations")
    public Result<List<FactionDiplomacyDto>> listRelations(@PathVariable Long factionId) {
        return Result.ok(factionDiplomacyService.listRelations(factionId));
    }

    /** 建立双向外交关系 */
    @PostMapping("/relations")
    public Result<List<FactionDiplomacyDto>> createRelation(@PathVariable Long factionId,
                                                            @RequestBody Map<String, Object> body) {
        return Result.ok(factionDiplomacyService.createRelation(factionId,
                toLong(body == null ? null : body.get("targetFactionId")),
                toLong(body == null ? null : body.get("attitudeId")),
                body == null ? null : asText(body.get("note"))));
    }

    /** 更新本方对对方的态度与备注 */
    @PutMapping("/relations/{targetId}")
    public Result<FactionDiplomacyDto> updateRelation(@PathVariable Long factionId,
                                                      @PathVariable Long targetId,
                                                      @RequestBody Map<String, Object> body) {
        return Result.ok(factionDiplomacyService.updateRelation(factionId, targetId,
                toLong(body == null ? null : body.get("attitudeId")),
                body == null ? null : asText(body.get("note"))));
    }

    /** 删除双方之间的全部关系记录 */
    @DeleteMapping("/relations/{targetId}")
    public Result<Void> deleteRelation(@PathVariable Long factionId, @PathVariable Long targetId) {
        factionDiplomacyService.deleteRelation(factionId, targetId);
        return Result.ok();
    }

    /** 发起外交互动：仅作用于本方对目标阵营的评价 */
    @PostMapping("/relations/{targetId}/actions")
    public Result<List<FactionDiplomacyDto>> applyAction(@PathVariable Long factionId,
                                                          @PathVariable Long targetId,
                                                          @RequestBody Map<String, Object> body) {
        diplomacyActionService.apply(factionId, targetId,
                toLong(body == null ? null : body.get("actionId")),
                body == null ? null : asText(body.get("note")));
        return Result.ok(factionDiplomacyService.listRelations(factionId));
    }

    /** 撤销本方发起的一条外交互动 */
    @DeleteMapping("/relations/{targetId}/actions/{recordId}")
    public Result<List<FactionDiplomacyDto>> undoAction(@PathVariable Long factionId,
                                                         @PathVariable Long targetId,
                                                         @PathVariable Long recordId) {
        diplomacyActionService.undo(factionId, recordId);
        return Result.ok(factionDiplomacyService.listRelations(factionId));
    }

    /** 设置阵营采用的外交姿态 */
    @PutMapping("/stance")
    public Result<Faction> setStance(@PathVariable Long factionId, @RequestBody Map<String, Object> body) {
        return Result.ok(factionDiplomacyService.setStance(factionId,
                toLong(body == null ? null : body.get("stanceId"))));
    }

    private static Long toLong(Object value) {
        if (value == null) return null;
        return value instanceof Number ? ((Number) value).longValue() : Long.valueOf(value.toString());
    }

    private static String asText(Object value) {
        return value == null ? null : value.toString();
    }
}
