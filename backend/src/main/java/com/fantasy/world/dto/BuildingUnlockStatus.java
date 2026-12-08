package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 某阵营对一座建筑的解锁结果：所有条件均满足才解锁。
 */
@Data
public class BuildingUnlockStatus {

    private Long buildingId;

    private String buildingName;

    private boolean unlocked;

    private List<ConditionStatus> conditions = new ArrayList<>();

    @Data
    public static class ConditionStatus {
        private String type;
        private String label;
        private String name;
        private boolean met;
    }
}
