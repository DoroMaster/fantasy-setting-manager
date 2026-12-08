package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 某一外交姿态下的完整影响表：固定影响为列，可增删改的外交态度为行。 */
@Data
public class DiplomacyMatrixDto {

    private Long stanceId;
    private String stanceName;
    private String stanceDescription;

    /** 横轴：固定外交影响 */
    private List<ImpactColumn> impacts = new ArrayList<>();

    /** 纵轴：外交态度 + 每列评价增减值 */
    private List<MatrixRow> rows = new ArrayList<>();

    @Data
    public static class ImpactColumn {
        private Long id;
        private String code;
        private String name;
        private String description;
        private String kind;
    }

    @Data
    public static class MatrixRow {
        private Long attitudeId;
        private String attitudeName;
        private String description;
        private String color;

        /** 该态度的影响倍率百分比 */
        private Integer weight;

        /** impactId（字符串键，便于前端按列取值） -> 评价增减值 */
        private Map<String, Integer> values = new LinkedHashMap<>();
    }
}
