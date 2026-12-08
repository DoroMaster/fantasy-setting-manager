package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.TreatyRequest;
import com.fantasy.world.dto.WarRequest;
import com.fantasy.world.dto.WarTimeline;
import com.fantasy.world.entity.Treaty;
import com.fantasy.world.entity.War;
import com.fantasy.world.service.WarService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 战争与合约 REST 接口。 */
@RestController
@RequestMapping("/api/war")
@RequiredArgsConstructor
public class WarController {

    private final WarService warService;

    // ==================== 战争 ====================
    @GetMapping("/wars")
    public Result<List<War>> listWars() {
        return Result.ok(warService.listWars());
    }

    @GetMapping("/wars/{id}")
    public Result<War> getWar(@PathVariable Long id) {
        return Result.ok(warService.getWar(id));
    }

    @PostMapping("/wars")
    public Result<War> createWar(@RequestBody WarRequest request) {
        return Result.ok(warService.createWar(request));
    }

    @PutMapping("/wars/{id}")
    public Result<War> updateWar(@PathVariable Long id, @RequestBody WarRequest request) {
        return Result.ok(warService.updateWar(id, request));
    }

    @DeleteMapping("/wars/{id}")
    public Result<Void> deleteWar(@PathVariable Long id) {
        warService.deleteWar(id);
        return Result.ok();
    }

    // ==================== 合约 ====================
    @GetMapping("/treaties")
    public Result<List<Treaty>> listTreaties() {
        return Result.ok(warService.listTreaties());
    }

    @GetMapping("/treaties/{id}")
    public Result<Treaty> getTreaty(@PathVariable Long id) {
        return Result.ok(warService.getTreaty(id));
    }

    @PostMapping("/treaties")
    public Result<Treaty> createTreaty(@RequestBody TreatyRequest request) {
        return Result.ok(warService.createTreaty(request));
    }

    @PutMapping("/treaties/{id}")
    public Result<Treaty> updateTreaty(@PathVariable Long id, @RequestBody TreatyRequest request) {
        return Result.ok(warService.updateTreaty(id, request));
    }

    @DeleteMapping("/treaties/{id}")
    public Result<Void> deleteTreaty(@PathVariable Long id) {
        warService.deleteTreaty(id);
        return Result.ok();
    }

    // ==================== 时间轴 ====================
    /** 全局战争与合约时间轴（全部启用的战争与合约） */
    @GetMapping("/timeline/global")
    public Result<WarTimeline> globalTimeline() {
        return Result.ok(warService.globalTimeline());
    }

    /** 某主体的战争与合约时间轴；阵营传 FACTION，联盟传 ALLIANCE */
    @GetMapping("/timeline")
    public Result<WarTimeline> timeline(@RequestParam String partyType, @RequestParam Long partyId) {
        return Result.ok(warService.timeline(partyType, partyId));
    }

    /** 设置联盟成员加入时间（关联历法年月日） */
    @PutMapping("/alliances/{allianceId}/members/{factionId}/join-date")
    public Result<Void> updateMemberJoinDate(@PathVariable Long allianceId, @PathVariable Long factionId,
                                             @RequestBody Map<String, Object> body) {
        warService.updateMemberJoinDate(allianceId, factionId,
                toLong(body.get("calendarId")),
                toInt(body.get("year")), toInt(body.get("month")), toInt(body.get("day")));
        return Result.ok();
    }

    private Long toLong(Object value) {
        if (value == null) return null;
        return value instanceof Number ? ((Number) value).longValue() : Long.valueOf(value.toString());
    }

    private Integer toInt(Object value) {
        if (value == null) return null;
        return value instanceof Number ? ((Number) value).intValue() : Integer.valueOf(value.toString());
    }
}
