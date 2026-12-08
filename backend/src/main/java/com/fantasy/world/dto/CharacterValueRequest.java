package com.fantasy.world.dto;

import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

/** 角色价值观保存请求：selections 为「轴ID -> 档位ID」，beliefs 为个人信条自由文本。 */
@Data
public class CharacterValueRequest {

    /** 价值观选择：JSON 对象，键为价值观轴 ID，值为所选档位 ID */
    private Map<String, Object> selections = new LinkedHashMap<>();

    /** 个人信条（自由文本） */
    private String beliefs;
}
