package com.fantasy.world.dto;

import com.fantasy.world.entity.RaceRight;
import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 阵营种族配置（主体 + 次要 + 预设次要权利） */
@Data
public class FactionRaceConfig {

    private Long factionId;

    /** 主体种族ID */
    private Long mainRaceId;
    private String mainRaceName;
    /** 主体种族人口占比 */
    private Integer mainRatio = 0;
    /** 主体种族的权利选择 rightId -> optionId */
    private Map<Long, Long> mainRights = new LinkedHashMap<>();

    /** 次要种族列表 */
    private List<MinorityEntry> minorities = new ArrayList<>();

    /** 预设次要种族权利 rightId -> optionId（race_id=0） */
    private Map<Long, Long> presetRights = new LinkedHashMap<>();

    /** 主体 + 次要种族占比之和 */
    private Integer assignedRatio = 0;
    /** 其他种族占比 = 100 - assignedRatio */
    private Integer otherRatio = 100;

    /** 全部启用的种族权利及档位（前端据此计算解锁可见性） */
    private List<RaceRight> availableRights = new ArrayList<>();

    @Data
    public static class MinorityEntry {
        private Long raceId;
        private String raceName;
        private Integer ratio = 0;
        /** 该种族的权利选择 rightId -> optionId */
        private Map<Long, Long> rights = new LinkedHashMap<>();
    }
}
