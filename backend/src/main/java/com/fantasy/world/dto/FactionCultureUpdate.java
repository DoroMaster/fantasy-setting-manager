package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 阵营文化配置更新请求：提交完整的文化条目列表 */
@Data
public class FactionCultureUpdate {

    private List<CultureInput> cultures = new ArrayList<>();

    @Data
    public static class CultureInput {
        private Long cultureId;

        /** 文化占比（0~100），同一阵营合计必须为 100 */
        private Integer ratio;

        /** 阵营态度：OFFICIAL 官方 / RECOGNIZED 认可 / TOLERATED 容忍 / OPPOSED 反对 */
        private String attitude;

        private String note;
    }
}
