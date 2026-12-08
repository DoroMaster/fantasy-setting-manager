package com.fantasy.world.service;

import com.fantasy.world.dto.FactionRaceConfig;
import com.fantasy.world.dto.FactionRaceRightUpdate;
import com.fantasy.world.dto.FactionRaceUpdate;

/** 阵营种族配置业务接口 */
public interface FactionRaceService {

    /** 读取阵营种族配置（主体、次要、比例、权利、预设） */
    FactionRaceConfig getConfig(Long factionId);

    /** 保存主体种族与次要种族（含比例，总和不得超过100） */
    FactionRaceConfig saveRaces(Long factionId, FactionRaceUpdate update);

    /** 保存某个种族（或预设次要 raceId=0）的权利选择，带解锁规则校验 */
    FactionRaceConfig saveRights(Long factionId, FactionRaceRightUpdate update);

    /** 删除阵营时清理全部关联 */
    void deleteByFactionId(Long factionId);
}
