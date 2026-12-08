package com.fantasy.world.dto;

import lombok.Data;

import java.util.List;

/**
 * 目录项新增 / 编辑请求。kind 走路径参数；编辑时 code 不可变。
 */
@Data
public class HexCatalogItemRequest {

    private String code;

    private String label;

    private String color;

    private List<String> allowedTerrains;

    private String description;

    private String symbol;

    private Boolean showOnMap;

    private String layer;

    private Boolean portal;

    private Integer sortOrder;
}
