package com.fantasy.world.dto;

import lombok.Data;

/** 由装备制造图纸产出装备：图纸 + 阵营资源 */
@Data
public class EquipmentCraftRequest {

    private Long blueprintId;

    /** 装备名称（留空则用图纸产出名） */
    private String name;

    /** 材质（如 铁质，留空则用图纸主要材料或消耗资源推断） */
    private String material;

    /** 品质（留空则普通） */
    private String quality;

    /** 装备说明（留空则继承图纸说明） */
    private String description;
}
