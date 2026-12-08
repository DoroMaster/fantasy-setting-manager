package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.FactionRaceConfig;
import com.fantasy.world.dto.FactionRaceRightUpdate;
import com.fantasy.world.dto.FactionRaceUpdate;
import com.fantasy.world.service.FactionRaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 阵营种族配置 REST 接口 */
@RestController
@RequestMapping("/api/factions")
@RequiredArgsConstructor
public class FactionRaceController {

    private final FactionRaceService factionRaceService;

    /** 读取阵营种族配置 */
    @GetMapping("/{id}/races")
    public Result<FactionRaceConfig> getConfig(@PathVariable Long id) {
        return Result.ok(factionRaceService.getConfig(id));
    }

    /** 保存主体种族、次要种族与占比 */
    @PutMapping("/{id}/races")
    public Result<FactionRaceConfig> saveRaces(@PathVariable Long id, @RequestBody FactionRaceUpdate update) {
        return Result.ok(factionRaceService.saveRaces(id, update));
    }

    /** 保存某种族（或预设次要 raceId=0）的权利选择 */
    @PutMapping("/{id}/race-rights")
    public Result<FactionRaceConfig> saveRights(@PathVariable Long id, @RequestBody FactionRaceRightUpdate update) {
        return Result.ok(factionRaceService.saveRights(id, update));
    }
}
