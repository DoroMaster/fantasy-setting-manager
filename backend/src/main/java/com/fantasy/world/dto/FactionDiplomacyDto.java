package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 阵营外交关系视图：即使尚未建立关系也返回一条预览记录，
 * 便于界面直接展示预测评价并提供「建立关系」入口。
 */
@Data
public class FactionDiplomacyDto {

    private Long id;
    private Long factionId;
    private Long targetFactionId;
    private String targetName;

    private Long attitudeId;
    private String attitudeName;

    /** 实时计算的评价 -100~100 */
    private Integer evaluation;

    private String evaluationLevel;
    private String evaluationLabel;

    private String note;

    /** 是否已建立外交关系 */
    private boolean established;

    /** 本次评价命中的外交影响及各自增减值 */
    private List<ImpactHit> triggers = new ArrayList<>();

    /** 本方已发起的外交互动记录（可撤销） */
    private List<InteractionHit> interactions = new ArrayList<>();

    @Data
    public static class ImpactHit {
        private String code;
        private String name;
        private String kind;
        private Integer value;
    }

    @Data
    public static class InteractionHit {
        private Long id;
        private Long actionId;
        private String code;
        private String name;
        private String kind;
        private Integer value;
        private String note;
        private java.time.LocalDateTime createdAt;
    }
}
