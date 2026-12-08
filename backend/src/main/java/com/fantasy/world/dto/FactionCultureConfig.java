package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 阵营文化配置。
 *
 * <p>每条文化包含两个字段：
 * <ul>
 *     <li>ratio 占比：0~100，同一阵营所有文化的占比合计必须为 100；</li>
 *     <li>attitude 阵营态度：OFFICIAL 官方 / RECOGNIZED 认可 / TOLERATED 容忍 / OPPOSED 反对。</li>
 * </ul>
 * 主流文化不再手动指定，而是由占比与父子层级派生：某文化与其亚文化合计超过 50% 时为主流；
 * 单个亚文化超过 50% 时以该亚文化为主流。主流文化与态度为官方文化的文化，
 * 其「文化特有」价值观轴对该阵营开放。
 */
@Data
public class FactionCultureConfig {

    /** 派生出的主流文化 ID；没有超过半数者为 null */
    private Long mainCultureId;

    private List<CultureItem> cultures = new ArrayList<>();

    @Data
    public static class CultureItem {
        private Long cultureId;
        private String cultureName;

        /** 文化占比（0~100），同一阵营合计为 100 */
        private Integer ratio;

        /** 阵营态度：OFFICIAL 官方 / RECOGNIZED 认可 / TOLERATED 容忍 / OPPOSED 反对 */
        private String attitude;

        private String note;
    }
}
