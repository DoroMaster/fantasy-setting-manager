package com.fantasy.world.dto;

import lombok.Data;

import java.util.List;

/** 联盟基础设定请求：创建与编辑共用。 */
@Data
public class AllianceRequest {

    private String code;
    private String name;
    private String description;
    private Long founderFactionId;
    private List<String> purposeCodes;
    private String color;
}
