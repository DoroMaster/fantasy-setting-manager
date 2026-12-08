package com.fantasy.world.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/** 保存角色形象组合：只提交部件 ID。 */
@Data
public class CharacterPortraitRequest {

    private Long templateId;
    private Long headPartId;
    private Long bodyPartId;
    private Long backgroundPartId;
    private List<Long> accessoryPartIds;
    /** 配件ID -> 相对库默认位置的额外偏移，可为空 */
    private Map<Long, PortraitAccessoryOffsetRequest> accessoryOffsets;
}
