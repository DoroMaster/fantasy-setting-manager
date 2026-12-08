package com.fantasy.world.dto;

import com.fantasy.world.entity.WorldEventParty;
import lombok.Data;

import java.util.List;

/** 事件保存请求。parties 为 null 表示不修改，空数组表示清空。 */
@Data
public class WorldEventRequest {
    private Long id;
    private String code;
    private String name;
    private String description;
    private String color;
    private Long calendarId;
    private Integer calendarYear;
    private Integer calendarMonth;
    private Integer calendarDay;
    private Integer sortOrder;
    private Boolean enabled;
    /** 为 null 表示本次不修改参与者；空数组表示清空 */
    private List<WorldEventParty> parties;
}
