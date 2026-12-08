package com.fantasy.world.dto;

import lombok.Data;

import java.util.List;

/** 由训练操典派生操典单位：操典 + 阵营种族 + 阵营装备 */
@Data
public class UnitDeriveRequest {

    private Long drillId;

    /** 使用的种族ID（须为阵营已配置种族） */
    private Long raceId;

    /** 配备的阵营装备ID列表 */
    private List<Long> equipmentIds;

    /** 派生单位名称（留空则自动生成：种族名 + 操典名） */
    private String name;

    /** 单位说明（留空则继承操典说明） */
    private String description;

    /** 单位位阶（留空默认核心） */
    private String rank;
}
