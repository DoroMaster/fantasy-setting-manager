package com.fantasy.world.dto;

import com.fantasy.world.entity.Treaty;
import com.fantasy.world.entity.War;
import com.fantasy.world.entity.WorldEvent;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 某阵营或联盟按时间轴展示的战争与合约。 */
@Data
public class WarTimeline {

    /** FACTION 阵营 / ALLIANCE 联盟 */
    private String partyType;
    private Long partyId;
    private String partyName;
    /** 该主体所属联盟名称（阵营时），用于说明共享来源 */
    private String allianceName;

    private List<War> wars = new ArrayList<>();
    private List<Treaty> treaties = new ArrayList<>();
    /** 通用事件（与战争 / 合约并列展示） */
    private List<WorldEvent> events = new ArrayList<>();
    /** 时间轴上的所有条目（按绝对年份排序），type 为 WAR / TREATY */
    private List<Entry> entries = new ArrayList<>();

    @Data
    public static class Entry {
        private String type;
        private Long id;
        private String name;
        private String color;
        private Integer year;
        private String dateLabel;
        private String description;
        /** 该条目与此主体的关系，如 直接参战 / 联盟共享 */
        private String relation;
    }
}
