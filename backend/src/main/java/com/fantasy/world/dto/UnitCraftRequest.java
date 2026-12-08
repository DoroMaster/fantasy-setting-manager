package com.fantasy.world.dto;

import lombok.Data;

import java.util.List;

/** 由单位制造图纸产出制造单位：图纸 + 阵营资源 + 装备 + 科技，可按需求调整型号 */
@Data
public class UnitCraftRequest {

    private Long blueprintId;

    /** 型号（留空则用图纸产出名） */
    private String model;

    /** 单位名称（留空则自动生成：型号 + 图纸产出名） */
    private String name;

    /** 配备的阵营装备ID列表 */
    private List<Long> equipmentIds;

    /** 单位说明（留空则继承图纸说明） */
    private String description;

    /** 单位位阶（留空默认核心） */
    private String rank;
}
