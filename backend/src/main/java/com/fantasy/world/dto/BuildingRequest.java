package com.fantasy.world.dto;

import com.fantasy.world.entity.BuildingCondition;
import lombok.Data;

import java.util.List;

/**
 * 建筑新建 / 更新请求。
 *
 * <p>conditions 为 null 表示不修改条件；空数组表示清空全部条件。</p>
 */
@Data
public class BuildingRequest {

    private String code;

    private String name;

    private String description;

    private String category;

    private String effect;

    private List<BuildingCondition> conditions;
}
