package com.fantasy.world.dto;

import com.fantasy.world.entity.WarEvent;
import com.fantasy.world.entity.WarParty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 战争保存请求：主体字段 + 参战方 + 事件年表（全量替换）。 */
@Data
public class WarRequest {
    private Long id;
    private String code;
    private String name;
    private String background;
    private String result;
    private String impact;
    private String color;
    private Integer sortOrder;
    private Boolean enabled;
    /** 为 null 表示本次不修改参战方；空数组表示清空 */
    private List<WarParty> parties;
    /** 为 null 表示本次不修改事件年表；空数组表示清空 */
    private List<WarEvent> events;
}
