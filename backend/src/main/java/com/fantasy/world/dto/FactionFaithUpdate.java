package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 阵营信仰配置提交体：整体重写该阵营的派系列表。
 */
@Data
public class FactionFaithUpdate {

    private List<FaithInput> faiths = new ArrayList<>();

    @Data
    public static class FaithInput {
        /** 派系 ID（必填） */
        private Long sectId;
        private Integer ratio;
        private String attitude;
        private String note;
    }
}
