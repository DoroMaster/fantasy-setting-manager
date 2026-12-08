package com.fantasy.world.dto;

import com.fantasy.world.entity.PortraitPart;
import com.fantasy.world.entity.PortraitTemplate;
import com.fantasy.world.entity.PortraitUniversalPart;
import lombok.Data;

import java.util.List;

/** 角色编辑页一次拉取的形象数据：模板 + 按种族性别限制过滤后的部件。 */
@Data
public class PortraitResolveDTO {

    private Long raceId;
    private String raceName;
    private String genderLimit;
    /** 实际生效的模板：种族绑定，或亚种继承主种族 */
    private Long templateId;
    private Boolean inherited;
    private PortraitTemplate template;
    private List<PortraitPart> parts;
    /** 通用部件库（背景 + 配件），按性别过滤 */
    private List<PortraitUniversalPart> universalParts;
}
