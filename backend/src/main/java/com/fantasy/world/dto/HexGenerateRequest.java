package com.fantasy.world.dto;

import lombok.Data;

/**
 * 程序化生成请求。cols/rows 为空时沿用世界当前尺寸。
 */
@Data
public class HexGenerateRequest {

    private Integer cols;

    private Integer rows;

    private String seed;

    /** 生成后按新地形自动划分行省（会替换原有行省定义与归属） */
    private Boolean autoProvinces;

    /** 生成后按新地形自动生成定居点（会替换原有定居点定义与归属） */
    private Boolean autoSettlements;
}
