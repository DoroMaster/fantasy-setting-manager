package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 角色形象组合：只存部件 ID，前端实时合成；不存合成后的图片。 */
@Data
@TableName("t_character_portrait")
public class CharacterPortrait {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long characterId;
    private Long templateId;
    private Long headPartId;
    private Long bodyPartId;
    /** 背景部件 ID（通用背景库） */
    private Long backgroundPartId;
    /** 通用配件 ID 的 JSON 数组字符串 */
    private String accessoryPartIds;
    /** 通用配件角色级位置覆盖 JSON：配件ID -> {offsetX, offsetY}（相对库默认值） */
    private String accessoryOffsets;
    private String extra;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
