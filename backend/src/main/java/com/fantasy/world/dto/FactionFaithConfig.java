package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 阵营信仰配置：每条记录关联一个派系（派系从属于信仰）。
 *
 * <p>态度：STATE 国教 / RECOGNIZED 认可 / TOLERATED 容忍 / OPPOSED 反对 / BANNED 清除。
 * 主流派系由占比与所属信仰派生，不由用户手动指定。</p>
 */
@Data
public class FactionFaithConfig {

    /** 派生出的主流派系 ID；没有超过半数者为 null */
    private Long mainSectId;

    /** 兼容字段：主流派系所属信仰 ID */
    private Long mainFaithId;

    private List<FaithItem> faiths = new ArrayList<>();

    @Data
    public static class FaithItem {
        /** 登记的派系 ID */
        private Long sectId;
        private String sectName;

        /** 派系所属信仰 ID 与名称（用于树状展示） */
        private Long faithId;
        private String faithName;

        /** 派系占比（0~100），同一阵营合计为 100 */
        private Integer ratio;

        /** 阵营态度 */
        private String attitude;

        private String note;
    }
}
