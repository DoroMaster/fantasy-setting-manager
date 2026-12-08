package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 某一外交姿态下的完整互动表：外交互动为列，可增删改的外交态度为行。 */
@Data
public class DiplomacyActionMatrixDto {

    private Long stanceId;
    private String stanceName;
    private String stanceDescription;

    /** 横轴：外交互动 */
    private List<ActionColumn> actions = new ArrayList<>();

    /** 纵轴：外交态度 + 每列评价增减值 */
    private List<MatrixRow> rows = new ArrayList<>();

    @Data
    public static class ActionColumn {
        private Long id;
        private String code;
        private String name;
        private String description;
        private String kind;
        private String color;

        /** 互动库中的基础增减值，仅用于按倍率推算默认值 */
        private Integer baseValue;
    }

    @Data
    public static class MatrixRow {
        private Long attitudeId;
        private String attitudeName;
        private String description;
        private String color;

        /** 该态度的影响倍率百分比 */
        private Integer weight;

        /** actionId（字符串键，便于前端按列取值） -> 评价增减值 */
        private Map<String, Integer> values = new LinkedHashMap<>();
    }
}
