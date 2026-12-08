package com.fantasy.world.dto;

import lombok.Data;

/** 角色形象中单个通用配件相对库默认位置的偏移量。 */
@Data
public class PortraitAccessoryOffsetRequest {

    /** 相对通用配件 offsetX 的额外偏移 */
    private Integer offsetX;

    /** 相对通用配件 offsetY 的额外偏移 */
    private Integer offsetY;
}
