package com.fantasy.world.dto;

import com.fantasy.world.entity.TreatyParty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 合约保存请求：主体字段 + 合约主体（全量替换）。 */
@Data
public class TreatyRequest {
    private Long id;
    private String code;
    private String name;
    private String content;
    private String color;
    private Long signCalendarId;
    private Integer signCalendarYear;
    private Integer signCalendarMonth;
    private Integer signCalendarDay;
    private Long breakCalendarId;
    private Integer breakCalendarYear;
    private Integer breakCalendarMonth;
    private Integer breakCalendarDay;
    private Integer sortOrder;
    private Boolean enabled;
    /** 为 null 表示本次不修改主体；空数组表示清空 */
    private List<TreatyParty> parties;
}
