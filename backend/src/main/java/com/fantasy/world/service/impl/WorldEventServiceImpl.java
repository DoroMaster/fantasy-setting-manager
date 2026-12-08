package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.dto.WorldEventRequest;
import com.fantasy.world.entity.*;
import com.fantasy.world.mapper.*;
import com.fantasy.world.service.WorldEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 通用事件业务实现。 */
@Service
@RequiredArgsConstructor
public class WorldEventServiceImpl implements WorldEventService {

    private final WorldEventMapper worldEventMapper;
    private final WorldEventPartyMapper worldEventPartyMapper;
    private final CalendarMapper calendarMapper;
    private final FactionMapper factionMapper;
    private final AllianceMapper allianceMapper;
    private final AllianceMemberMapper allianceMemberMapper;
    private final CharacterMapper characterMapper;

    private static final Set<String> PARTY_TYPES = Set.of(
            WorldEventParty.TYPE_FACTION, WorldEventParty.TYPE_ALLIANCE, WorldEventParty.TYPE_CHARACTER);

    @Override
    public List<WorldEvent> listEvents() {
        List<WorldEvent> rows = worldEventMapper.selectList(Wrappers.lambdaQuery(WorldEvent.class)
                .orderByAsc(WorldEvent::getSortOrder).orderByAsc(WorldEvent::getId));
        for (WorldEvent event : rows) fill(event);
        return rows;
    }

    @Override
    public WorldEvent getEvent(Long id) {
        WorldEvent event = requireEvent(id);
        fill(event);
        return event;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorldEvent createEvent(WorldEventRequest request) {
        WorldEvent event = new WorldEvent();
        applyFields(event, request);
        if (event.getColor() == null || !StringUtils.hasText(event.getColor())) event.setColor("#a78bfa");
        if (event.getEnabled() == null) event.setEnabled(true);
        if (event.getSortOrder() == null) event.setSortOrder(nextSortOrder());
        validate(event, null);
        worldEventMapper.insert(event);
        saveParties(event.getId(), request.getParties());
        return getEvent(event.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorldEvent updateEvent(Long id, WorldEventRequest request) {
        WorldEvent event = requireEvent(id);
        applyFields(event, request);
        validate(event, id);
        worldEventMapper.updateById(event);
        saveParties(id, request.getParties());
        return getEvent(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteEvent(Long id) {
        requireEvent(id);
        worldEventPartyMapper.delete(Wrappers.lambdaQuery(WorldEventParty.class)
                .eq(WorldEventParty::getEventId, id));
        worldEventMapper.deleteById(id);
    }

    @Override
    public List<WorldEvent> listByParty(String partyType, Long partyId) {
        if (partyId == null || !PARTY_TYPES.contains(partyType)) return new ArrayList<>();
        Set<Long> ids = new LinkedHashSet<>();
        collectEventIds(partyType, partyId, ids);
        if (ids.isEmpty()) return new ArrayList<>();
        List<WorldEvent> rows = ids.stream().map(worldEventMapper::selectById)
                .filter(Objects::nonNull)
                .filter(e -> e.getEnabled() == null || e.getEnabled())
                .collect(Collectors.toList());
        for (WorldEvent event : rows) fill(event);
        return rows;
    }

    @Override
    public List<WorldEvent> listAllEnabled() {
        List<WorldEvent> rows = worldEventMapper.selectList(Wrappers.lambdaQuery(WorldEvent.class)
                .orderByAsc(WorldEvent::getSortOrder).orderByAsc(WorldEvent::getId)).stream()
                .filter(e -> e.getEnabled() == null || e.getEnabled())
                .collect(Collectors.toList());
        for (WorldEvent event : rows) fill(event);
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByFaction(Long factionId) {
        worldEventPartyMapper.delete(Wrappers.lambdaQuery(WorldEventParty.class)
                .eq(WorldEventParty::getPartyType, WorldEventParty.TYPE_FACTION)
                .eq(WorldEventParty::getPartyId, factionId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByAlliance(Long allianceId) {
        worldEventPartyMapper.delete(Wrappers.lambdaQuery(WorldEventParty.class)
                .eq(WorldEventParty::getPartyType, WorldEventParty.TYPE_ALLIANCE)
                .eq(WorldEventParty::getPartyId, allianceId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByCharacter(Long characterId) {
        worldEventPartyMapper.delete(Wrappers.lambdaQuery(WorldEventParty.class)
                .eq(WorldEventParty::getPartyType, WorldEventParty.TYPE_CHARACTER)
                .eq(WorldEventParty::getPartyId, characterId));
    }

    // ==================== 内部方法 ====================

    private void applyFields(WorldEvent event, WorldEventRequest request) {
        if (request.getName() != null) event.setName(request.getName().trim());
        if (request.getCode() != null) event.setCode(request.getCode().trim());
        if (request.getDescription() != null) event.setDescription(request.getDescription());
        if (request.getColor() != null) event.setColor(request.getColor());
        if (request.getCalendarId() != null) event.setCalendarId(request.getCalendarId());
        if (request.getCalendarYear() != null) event.setCalendarYear(request.getCalendarYear());
        if (request.getCalendarMonth() != null) event.setCalendarMonth(request.getCalendarMonth());
        if (request.getCalendarDay() != null) event.setCalendarDay(request.getCalendarDay());
        if (request.getSortOrder() != null) event.setSortOrder(request.getSortOrder());
        if (request.getEnabled() != null) event.setEnabled(request.getEnabled());
    }

    private void validate(WorldEvent event, Long excludeId) {
        if (!StringUtils.hasText(event.getName())) throw new IllegalArgumentException("事件名称不能为空");
        if (!StringUtils.hasText(event.getCode())) throw new IllegalArgumentException("事件代号不能为空");
        Long count = worldEventMapper.selectCount(Wrappers.lambdaQuery(WorldEvent.class)
                .eq(WorldEvent::getCode, event.getCode())
                .ne(excludeId != null, WorldEvent::getId, excludeId));
        if (count != null && count > 0) throw new IllegalArgumentException("事件代号已存在");
    }

    private int nextSortOrder() {
        Long count = worldEventMapper.selectCount(Wrappers.lambdaQuery(WorldEvent.class));
        int base = count == null ? 0 : count.intValue();
        return (base + 1) * 10;
    }

    private WorldEvent requireEvent(Long id) {
        WorldEvent event = worldEventMapper.selectById(id);
        if (event == null) throw new IllegalArgumentException("事件不存在");
        return event;
    }

    private void saveParties(Long eventId, List<WorldEventParty> parties) {
        if (parties == null) return;
        worldEventPartyMapper.delete(Wrappers.lambdaQuery(WorldEventParty.class)
                .eq(WorldEventParty::getEventId, eventId));
        int order = 10;
        for (WorldEventParty party : parties) {
            String type = StringUtils.hasText(party.getPartyType())
                    ? party.getPartyType() : WorldEventParty.TYPE_FACTION;
            validateParty(type, party.getPartyId());
            party.setId(null);
            party.setEventId(eventId);
            party.setPartyType(type);
            party.setRole(party.getRole() == null ? "" : party.getRole());
            party.setSortOrder(party.getSortOrder() == null ? order : party.getSortOrder());
            worldEventPartyMapper.insert(party);
            order += 10;
        }
    }

    private void validateParty(String type, Long partyId) {
        if (!PARTY_TYPES.contains(type) || partyId == null) {
            throw new IllegalArgumentException("事件参与者类型或 ID 无效");
        }
        boolean exists;
        if (WorldEventParty.TYPE_FACTION.equals(type)) {
            exists = factionMapper.selectById(partyId) != null;
        } else if (WorldEventParty.TYPE_ALLIANCE.equals(type)) {
            exists = allianceMapper.selectById(partyId) != null;
        } else {
            exists = characterMapper.selectById(partyId) != null;
        }
        if (!exists) throw new IllegalArgumentException("事件参与者不存在");
    }

    private void collectEventIds(String partyType, Long partyId, Set<Long> ids) {
        for (WorldEventParty party : worldEventPartyMapper.selectList(Wrappers.lambdaQuery(WorldEventParty.class)
                .eq(WorldEventParty::getPartyType, partyType).eq(WorldEventParty::getPartyId, partyId))) {
            ids.add(party.getEventId());
        }
        // 阵营所属联盟参与的事件同样共享给成员
        if (WorldEventParty.TYPE_FACTION.equals(partyType)) {
            List<Long> allianceIds = allianceMemberMapper.selectList(Wrappers.lambdaQuery(AllianceMember.class)
                            .eq(AllianceMember::getFactionId, partyId))
                    .stream().map(AllianceMember::getAllianceId).distinct().collect(Collectors.toList());
            for (Long allianceId : allianceIds) {
                for (WorldEventParty party : worldEventPartyMapper.selectList(
                        Wrappers.lambdaQuery(WorldEventParty.class)
                                .eq(WorldEventParty::getPartyType, WorldEventParty.TYPE_ALLIANCE)
                                .eq(WorldEventParty::getPartyId, allianceId))) {
                    ids.add(party.getEventId());
                }
            }
        }
    }

    private void fill(WorldEvent event) {
        if (event == null) return;
        if (event.getCalendarId() != null) {
            Calendar calendar = calendarMapper.selectById(event.getCalendarId());
            if (calendar != null) {
                event.setCalendarName(calendar.getName());
                if (event.getCalendarYear() != null && calendar.getEpochOffset() != null) {
                    event.setAbsoluteYear(calendar.getEpochOffset() + event.getCalendarYear() - 1);
                }
            }
        }
        List<WorldEventParty> parties = worldEventPartyMapper.selectList(
                Wrappers.lambdaQuery(WorldEventParty.class)
                        .eq(WorldEventParty::getEventId, event.getId())
                        .orderByAsc(WorldEventParty::getSortOrder).orderByAsc(WorldEventParty::getId));
        for (WorldEventParty party : parties) party.setPartyName(partyName(party.getPartyType(), party.getPartyId()));
        event.setParties(parties);
    }

    private String partyName(String type, Long id) {
        if (id == null) return null;
        if (WorldEventParty.TYPE_ALLIANCE.equals(type)) {
            Alliance alliance = allianceMapper.selectById(id);
            return alliance == null ? null : alliance.getName();
        }
        if (WorldEventParty.TYPE_CHARACTER.equals(type)) {
            com.fantasy.world.entity.Character character = characterMapper.selectById(id);
            return character == null ? null : character.getName();
        }
        Faction faction = factionMapper.selectById(id);
        return faction == null ? null : faction.getName();
    }
}
