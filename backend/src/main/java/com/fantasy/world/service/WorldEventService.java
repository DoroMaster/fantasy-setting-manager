package com.fantasy.world.service;

import com.fantasy.world.dto.WorldEventRequest;
import com.fantasy.world.entity.WorldEvent;

import java.util.List;

/** 通用事件业务接口。 */
public interface WorldEventService {

    List<WorldEvent> listEvents();

    WorldEvent getEvent(Long id);

    WorldEvent createEvent(WorldEventRequest request);

    WorldEvent updateEvent(Long id, WorldEventRequest request);

    void deleteEvent(Long id);

    /** 某主体参与的事件；阵营额外包含所属联盟参与的事件 */
    List<WorldEvent> listByParty(String partyType, Long partyId);

    /** 全局时间轴用：全部启用的事件 */
    List<WorldEvent> listAllEnabled();

    /** 删除阵营 / 联盟 / 角色时清理其参与者记录 */
    void deleteByFaction(Long factionId);

    void deleteByAlliance(Long allianceId);

    void deleteByCharacter(Long characterId);
}
