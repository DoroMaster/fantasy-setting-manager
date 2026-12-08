package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.dto.TreatyRequest;
import com.fantasy.world.dto.WarRequest;
import com.fantasy.world.dto.WarTimeline;
import com.fantasy.world.entity.*;
import com.fantasy.world.mapper.*;
import com.fantasy.world.service.WarService;
import com.fantasy.world.service.WorldEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 战争与合约业务实现。 */
@Service
@RequiredArgsConstructor
public class WarServiceImpl implements WarService {

    private final WarMapper warMapper;
    private final WarPartyMapper warPartyMapper;
    private final WarEventMapper warEventMapper;
    private final TreatyMapper treatyMapper;
    private final TreatyPartyMapper treatyPartyMapper;
    private final CalendarMapper calendarMapper;
    private final AllianceMapper allianceMapper;
    private final AllianceMemberMapper allianceMemberMapper;
    private final FactionMapper factionMapper;
    private final CharacterMapper characterMapper;
    private final WorldEventService worldEventService;

    private static final Set<String> WAR_PARTY_TYPES = Set.of("FACTION", "ALLIANCE");
    /** 时间轴主体额外支持角色（角色只参与通用事件） */
    private static final Set<String> TIMELINE_PARTY_TYPES = Set.of("FACTION", "ALLIANCE", "CHARACTER");
    private static final Set<String> EVENT_TYPES = Set.of(
            "CAUSE", "BATTLE", "JOIN", "EXIT", "END", "OTHER");

    // ==================== 战争 ====================

    @Override
    public List<War> listWars() {
        List<War> rows = warMapper.selectList(Wrappers.lambdaQuery(War.class)
                .orderByAsc(War::getSortOrder).orderByAsc(War::getId));
        for (War war : rows) fillWar(war);
        return rows;
    }

    @Override
    public War getWar(Long id) {
        War war = requireWar(id);
        fillWar(war);
        return war;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public War createWar(WarRequest request) {
        War war = new War();
        applyWarFields(war, request);
        validateWar(war);
        normalizeWar(war);
        if (war.getSortOrder() == null) war.setSortOrder(nextWarSortOrder());
        warMapper.insert(war);
        saveWarParties(war.getId(), request.getParties());
        saveWarEvents(war.getId(), request.getEvents());
        return getWar(war.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public War updateWar(Long id, WarRequest request) {
        War existing = requireWar(id);
        War war = new War();
        war.setId(id);
        applyWarFields(war, request);
        // 未提交字段保留原值
        if (war.getCode() == null) war.setCode(existing.getCode());
        if (war.getName() == null) war.setName(existing.getName());
        if (war.getBackground() == null) war.setBackground(existing.getBackground());
        if (war.getResult() == null) war.setResult(existing.getResult());
        if (war.getImpact() == null) war.setImpact(existing.getImpact());
        if (war.getColor() == null) war.setColor(existing.getColor());
        if (war.getSortOrder() == null) war.setSortOrder(existing.getSortOrder());
        if (war.getEnabled() == null) war.setEnabled(existing.getEnabled());
        validateWar(war);
        normalizeWar(war);
        warMapper.updateById(war);
        if (request.getParties() != null) saveWarParties(id, request.getParties());
        if (request.getEvents() != null) saveWarEvents(id, request.getEvents());
        return getWar(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteWar(Long id) {
        requireWar(id);
        warPartyMapper.delete(Wrappers.lambdaQuery(WarParty.class).eq(WarParty::getWarId, id));
        warEventMapper.delete(Wrappers.lambdaQuery(WarEvent.class).eq(WarEvent::getWarId, id));
        warMapper.deleteById(id);
    }

    // ==================== 合约 ====================

    @Override
    public List<Treaty> listTreaties() {
        List<Treaty> rows = treatyMapper.selectList(Wrappers.lambdaQuery(Treaty.class)
                .orderByAsc(Treaty::getSortOrder).orderByAsc(Treaty::getId));
        for (Treaty treaty : rows) fillTreaty(treaty);
        return rows;
    }

    @Override
    public Treaty getTreaty(Long id) {
        Treaty treaty = requireTreaty(id);
        fillTreaty(treaty);
        return treaty;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Treaty createTreaty(TreatyRequest request) {
        Treaty treaty = new Treaty();
        applyTreatyFields(treaty, request);
        validateTreaty(treaty);
        normalizeTreaty(treaty);
        if (treaty.getSortOrder() == null) treaty.setSortOrder(nextTreatySortOrder());
        treatyMapper.insert(treaty);
        saveTreatyParties(treaty.getId(), request.getParties());
        return getTreaty(treaty.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Treaty updateTreaty(Long id, TreatyRequest request) {
        Treaty existing = requireTreaty(id);
        Treaty treaty = new Treaty();
        treaty.setId(id);
        applyTreatyFields(treaty, request);
        if (treaty.getCode() == null) treaty.setCode(existing.getCode());
        if (treaty.getName() == null) treaty.setName(existing.getName());
        if (treaty.getContent() == null) treaty.setContent(existing.getContent());
        if (treaty.getColor() == null) treaty.setColor(existing.getColor());
        if (treaty.getEnabled() == null) treaty.setEnabled(existing.getEnabled());
        if (treaty.getSortOrder() == null) treaty.setSortOrder(existing.getSortOrder());
        // 时间字段：null 表示保留原值（无法区分"未提交"与"清空"，清空请显式传 0 或由前端传 -1 标记）
        if (treaty.getSignCalendarId() == null) treaty.setSignCalendarId(existing.getSignCalendarId());
        if (treaty.getSignCalendarYear() == null) treaty.setSignCalendarYear(existing.getSignCalendarYear());
        if (treaty.getSignCalendarMonth() == null) treaty.setSignCalendarMonth(existing.getSignCalendarMonth());
        if (treaty.getSignCalendarDay() == null) treaty.setSignCalendarDay(existing.getSignCalendarDay());
        if (treaty.getBreakCalendarId() == null) treaty.setBreakCalendarId(existing.getBreakCalendarId());
        if (treaty.getBreakCalendarYear() == null) treaty.setBreakCalendarYear(existing.getBreakCalendarYear());
        if (treaty.getBreakCalendarMonth() == null) treaty.setBreakCalendarMonth(existing.getBreakCalendarMonth());
        if (treaty.getBreakCalendarDay() == null) treaty.setBreakCalendarDay(existing.getBreakCalendarDay());
        validateTreaty(treaty);
        normalizeTreaty(treaty);
        treatyMapper.updateById(treaty);
        if (request.getParties() != null) saveTreatyParties(id, request.getParties());
        return getTreaty(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTreaty(Long id) {
        requireTreaty(id);
        treatyPartyMapper.delete(Wrappers.lambdaQuery(TreatyParty.class).eq(TreatyParty::getTreatyId, id));
        treatyMapper.deleteById(id);
    }

    // ==================== 时间轴 ====================

    @Override
    public WarTimeline timeline(String partyType, Long partyId) {
        if (partyId == null || !TIMELINE_PARTY_TYPES.contains(partyType)) {
            throw new IllegalArgumentException("缺少有效的参与方");
        }
        WarTimeline result = new WarTimeline();
        result.setPartyType(partyType);
        result.setPartyId(partyId);
        result.setPartyName(partyName(partyType, partyId));

        // 该主体直接参与的战争/合约 ID；阵营额外包含所属联盟的（共享）
        Set<Long> warIds = new LinkedHashSet<>();
        Set<Long> treatyIds = new LinkedHashSet<>();
        collectPartyIds(partyType, partyId, warIds, treatyIds);

        if ("FACTION".equals(partyType)) {
            result.setAllianceName(allianceNameOfFaction(partyId));
        }
        return buildTimeline(result, warIds, treatyIds, worldEventService.listByParty(partyType, partyId));
    }

    @Override
    public WarTimeline globalTimeline() {
        WarTimeline result = new WarTimeline();
        result.setPartyType("ALL");
        result.setPartyName("全部事件");
        Set<Long> warIds = warMapper.selectList(Wrappers.lambdaQuery(War.class).select(War::getId))
                .stream().map(War::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Long> treatyIds = treatyMapper.selectList(Wrappers.lambdaQuery(Treaty.class).select(Treaty::getId))
                .stream().map(Treaty::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return buildTimeline(result, warIds, treatyIds, worldEventService.listAllEnabled());
    }

    /** 按战争/合约 ID 集合构建时间轴；停用的不进入。 */
    private WarTimeline buildTimeline(WarTimeline result, Set<Long> warIds, Set<Long> treatyIds,
                                      List<WorldEvent> events) {
        List<War> wars = warIds.stream().map(id -> warMapper.selectById(id))
                .filter(Objects::nonNull).filter(w -> w.getEnabled() == null || w.getEnabled())
                .collect(Collectors.toList());
        for (War war : wars) fillWar(war);
        result.setWars(wars);

        List<Treaty> treaties = treatyIds.stream().map(id -> treatyMapper.selectById(id))
                .filter(Objects::nonNull).filter(t -> t.getEnabled() == null || t.getEnabled())
                .collect(Collectors.toList());
        for (Treaty treaty : treaties) fillTreaty(treaty);
        result.setTreaties(treaties);

        List<WorldEvent> safeEvents = events == null ? new ArrayList<>() : events;
        result.setEvents(safeEvents);

        // 构建时间轴条目：战争取每个事件的年份；合约取签订与撕毁年份；通用事件取发生年份
        List<WarTimeline.Entry> entries = new ArrayList<>();
        for (War war : wars) {
            for (WarEvent event : war.getEvents()) {
                if (event.getAbsoluteYear() == null) continue;
                WarTimeline.Entry entry = new WarTimeline.Entry();
                entry.setType("WAR");
                entry.setId(war.getId());
                entry.setName(war.getName());
                entry.setColor(war.getColor());
                entry.setYear(event.getAbsoluteYear());
                entry.setDateLabel(dateLabel(event.getCalendarName(), event.getCalendarYear(),
                        event.getCalendarMonth(), event.getCalendarDay()));
                String eventTitle = event.getTitle();
                // JOIN/EXIT 事件在年表与时间轴中统一带出关联阵营名
                if (StringUtils.hasText(event.getFactionName())
                        && !eventTitle.contains(event.getFactionName())) {
                    eventTitle = event.getFactionName() + " · " + eventTitle;
                }
                entry.setDescription(eventTitle);
                entry.setRelation(relationOf(event.getAbsoluteYear(), war));
                entries.add(entry);
            }
        }
        for (Treaty treaty : treaties) {
            if (treaty.getSignAbsoluteYear() != null) {
                entries.add(treatyEntry(treaty, treaty.getSignAbsoluteYear(), "签订",
                        treaty.getSignCalendarName(), treaty.getSignCalendarYear(),
                        treaty.getSignCalendarMonth(), treaty.getSignCalendarDay()));
            }
            if (treaty.getBreakAbsoluteYear() != null) {
                entries.add(treatyEntry(treaty, treaty.getBreakAbsoluteYear(), "撕毁",
                        treaty.getBreakCalendarName(), treaty.getBreakCalendarYear(),
                        treaty.getBreakCalendarMonth(), treaty.getBreakCalendarDay()));
            }
        }
        for (WorldEvent event : safeEvents) {
            if (event.getAbsoluteYear() == null) continue;
            WarTimeline.Entry entry = new WarTimeline.Entry();
            entry.setType("EVENT");
            entry.setId(event.getId());
            entry.setName(event.getName());
            entry.setColor(event.getColor());
            entry.setYear(event.getAbsoluteYear());
            entry.setDateLabel(dateLabel(event.getCalendarName(), event.getCalendarYear(),
                    event.getCalendarMonth(), event.getCalendarDay()));
            entry.setDescription(StringUtils.hasText(event.getDescription())
                    ? event.getDescription() : event.getName());
            String participants = event.getParties() == null ? "" : event.getParties().stream()
                    .map(WorldEventParty::getPartyName)
                    .filter(StringUtils::hasText)
                    .collect(Collectors.joining("、"));
            entry.setRelation(StringUtils.hasText(participants) ? participants : "事件");
            entries.add(entry);
        }
        entries.sort(Comparator.comparing(WarTimeline.Entry::getYear,
                Comparator.nullsLast(Comparator.naturalOrder())));
        result.setEntries(entries);
        return result;
    }

    private WarTimeline.Entry treatyEntry(Treaty treaty, int year, String action,
                                           String calendarName, Integer cy, Integer cm, Integer cd) {
        WarTimeline.Entry entry = new WarTimeline.Entry();
        entry.setType("TREATY");
        entry.setId(treaty.getId());
        entry.setName(treaty.getName());
        entry.setColor(treaty.getColor());
        entry.setYear(year);
        entry.setDateLabel(dateLabel(calendarName, cy, cm, cd));
        entry.setDescription(action + "：" + treaty.getName());
        entry.setRelation("合约" + action);
        return entry;
    }

    private String relationOf(int year, War war) {
        if (war.getStartYear() != null && year == war.getStartYear()) return "战争爆发";
        if (war.getEndYear() != null && year == war.getEndYear()) return "战争结束";
        return "战争事件";
    }

    private void collectPartyIds(String partyType, Long partyId, Set<Long> warIds, Set<Long> treatyIds) {
        // 直接参与
        for (WarParty wp : warPartyMapper.selectList(Wrappers.lambdaQuery(WarParty.class)
                .eq(WarParty::getPartyType, partyType).eq(WarParty::getPartyId, partyId))) {
            warIds.add(wp.getWarId());
        }
        for (TreatyParty tp : treatyPartyMapper.selectList(Wrappers.lambdaQuery(TreatyParty.class)
                .eq(TreatyParty::getPartyType, partyType).eq(TreatyParty::getPartyId, partyId))) {
            treatyIds.add(tp.getTreatyId());
        }
        // 阵营所属联盟的战争与合约共享给成员
        if ("FACTION".equals(partyType)) {
            List<Long> allianceIds = allianceMemberMapper.selectList(Wrappers.lambdaQuery(AllianceMember.class)
                            .eq(AllianceMember::getFactionId, partyId))
                    .stream().map(AllianceMember::getAllianceId).distinct().collect(Collectors.toList());
            for (Long allianceId : allianceIds) {
                for (WarParty wp : warPartyMapper.selectList(Wrappers.lambdaQuery(WarParty.class)
                        .eq(WarParty::getPartyType, "ALLIANCE").eq(WarParty::getPartyId, allianceId))) {
                    warIds.add(wp.getWarId());
                }
                for (TreatyParty tp : treatyPartyMapper.selectList(Wrappers.lambdaQuery(TreatyParty.class)
                        .eq(TreatyParty::getPartyType, "ALLIANCE").eq(TreatyParty::getPartyId, allianceId))) {
                    treatyIds.add(tp.getTreatyId());
                }
            }
        }
    }

    // ==================== 联盟成员加入时间 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMemberJoinDate(Long allianceId, Long factionId, Long calendarId,
                                     Integer year, Integer month, Integer day) {
        AllianceMember member = allianceMemberMapper.selectOne(Wrappers.lambdaQuery(AllianceMember.class)
                .eq(AllianceMember::getAllianceId, allianceId)
                .eq(AllianceMember::getFactionId, factionId));
        if (member == null) throw new IllegalArgumentException("该阵营不在联盟中");
        member.setJoinCalendarId(calendarId);
        member.setJoinCalendarYear(year);
        member.setJoinCalendarMonth(month);
        member.setJoinCalendarDay(day);
        allianceMemberMapper.updateById(member);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByFaction(Long factionId) {
        if (factionId == null) return;
        for (WarParty wp : warPartyMapper.selectList(Wrappers.lambdaQuery(WarParty.class)
                .eq(WarParty::getPartyType, "FACTION").eq(WarParty::getPartyId, factionId))) {
            warPartyMapper.deleteById(wp.getId());
        }
        for (TreatyParty tp : treatyPartyMapper.selectList(Wrappers.lambdaQuery(TreatyParty.class)
                .eq(TreatyParty::getPartyType, "FACTION").eq(TreatyParty::getPartyId, factionId))) {
            treatyPartyMapper.deleteById(tp.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByAlliance(Long allianceId) {
        if (allianceId == null) return;
        for (WarParty wp : warPartyMapper.selectList(Wrappers.lambdaQuery(WarParty.class)
                .eq(WarParty::getPartyType, "ALLIANCE").eq(WarParty::getPartyId, allianceId))) {
            warPartyMapper.deleteById(wp.getId());
        }
        for (TreatyParty tp : treatyPartyMapper.selectList(Wrappers.lambdaQuery(TreatyParty.class)
                .eq(TreatyParty::getPartyType, "ALLIANCE").eq(TreatyParty::getPartyId, allianceId))) {
            treatyPartyMapper.deleteById(tp.getId());
        }
    }

    // ==================== 私有工具 ====================

    private void applyWarFields(War target, WarRequest request) {
        if (request == null) return;
        target.setCode(request.getCode());
        target.setName(request.getName());
        target.setBackground(request.getBackground());
        target.setResult(request.getResult());
        target.setImpact(request.getImpact());
        target.setColor(request.getColor());
        target.setSortOrder(request.getSortOrder());
        target.setEnabled(request.getEnabled());
    }

    private void applyTreatyFields(Treaty target, TreatyRequest request) {
        if (request == null) return;
        target.setCode(request.getCode());
        target.setName(request.getName());
        target.setContent(request.getContent());
        target.setColor(request.getColor());
        target.setSignCalendarId(request.getSignCalendarId());
        target.setSignCalendarYear(request.getSignCalendarYear());
        target.setSignCalendarMonth(request.getSignCalendarMonth());
        target.setSignCalendarDay(request.getSignCalendarDay());
        target.setBreakCalendarId(request.getBreakCalendarId());
        target.setBreakCalendarYear(request.getBreakCalendarYear());
        target.setBreakCalendarMonth(request.getBreakCalendarMonth());
        target.setBreakCalendarDay(request.getBreakCalendarDay());
        target.setSortOrder(request.getSortOrder());
        target.setEnabled(request.getEnabled());
    }

    private void validateWar(War war) {
        if (!StringUtils.hasText(war.getName())) throw new IllegalArgumentException("战争名称不能为空");
        war.setName(war.getName().trim());
        if (!StringUtils.hasText(war.getCode())) throw new IllegalArgumentException("战争代号不能为空");
        war.setCode(war.getCode().trim());
        Long count = warMapper.selectCount(Wrappers.lambdaQuery(War.class)
                .eq(War::getCode, war.getCode())
                .ne(war.getId() != null, War::getId, war.getId()));
        if (count != null && count > 0) throw new IllegalArgumentException("战争代号已存在：" + war.getCode());
    }

    private void validateTreaty(Treaty treaty) {
        if (!StringUtils.hasText(treaty.getName())) throw new IllegalArgumentException("合约名称不能为空");
        treaty.setName(treaty.getName().trim());
        if (!StringUtils.hasText(treaty.getCode())) throw new IllegalArgumentException("合约代号不能为空");
        treaty.setCode(treaty.getCode().trim());
        Long count = treatyMapper.selectCount(Wrappers.lambdaQuery(Treaty.class)
                .eq(Treaty::getCode, treaty.getCode())
                .ne(treaty.getId() != null, Treaty::getId, treaty.getId()));
        if (count != null && count > 0) throw new IllegalArgumentException("合约代号已存在：" + treaty.getCode());
        if (treaty.getBreakCalendarId() != null && treaty.getSignCalendarId() == null) {
            throw new IllegalArgumentException("已撕毁的合约必须填写签订时间");
        }
    }

    private void normalizeWar(War war) {
        if (!StringUtils.hasText(war.getColor())) war.setColor("#e5484d");
        if (war.getEnabled() == null) war.setEnabled(true);
    }

    private void normalizeTreaty(Treaty treaty) {
        if (!StringUtils.hasText(treaty.getColor())) treaty.setColor("#3b82f6");
        if (treaty.getEnabled() == null) treaty.setEnabled(true);
    }

    private void saveWarParties(Long warId, List<WarParty> parties) {
        warPartyMapper.delete(Wrappers.lambdaQuery(WarParty.class).eq(WarParty::getWarId, warId));
        if (parties == null) return;
        int order = 10;
        for (WarParty party : parties) {
            if (party == null || party.getPartyId() == null) continue;
            if (!WAR_PARTY_TYPES.contains(party.getPartyType())) party.setPartyType("FACTION");
            validateParty(party.getPartyType(), party.getPartyId());
            party.setId(null);
            party.setWarId(warId);
            party.setSortOrder(party.getSortOrder() == null ? order : party.getSortOrder());
            warPartyMapper.insert(party);
            order += 10;
        }
    }

    private void saveWarEvents(Long warId, List<WarEvent> events) {
        warEventMapper.delete(Wrappers.lambdaQuery(WarEvent.class).eq(WarEvent::getWarId, warId));
        if (events == null) return;
        int order = 10;
        for (WarEvent event : events) {
            if (event == null || !StringUtils.hasText(event.getTitle())) continue;
            if (!EVENT_TYPES.contains(event.getEventType())) event.setEventType("OTHER");
            // JOIN/EXIT 事件可关联阵营；其它类型一律清除该字段，避免脏数据
            boolean joinOrExit = "JOIN".equals(event.getEventType()) || "EXIT".equals(event.getEventType());
            if (!joinOrExit) {
                event.setFactionId(null);
            } else if (event.getFactionId() != null && factionMapper.selectById(event.getFactionId()) == null) {
                throw new IllegalArgumentException("事件关联阵营不存在：" + event.getFactionId());
            }
            event.setId(null);
            event.setWarId(warId);
            event.setSortOrder(event.getSortOrder() == null ? order : event.getSortOrder());
            warEventMapper.insert(event);
            order += 10;
        }
    }

    private void saveTreatyParties(Long treatyId, List<TreatyParty> parties) {
        treatyPartyMapper.delete(Wrappers.lambdaQuery(TreatyParty.class).eq(TreatyParty::getTreatyId, treatyId));
        if (parties == null) return;
        int order = 10;
        for (TreatyParty party : parties) {
            if (party == null || party.getPartyId() == null) continue;
            if (!WAR_PARTY_TYPES.contains(party.getPartyType())) party.setPartyType("FACTION");
            validateParty(party.getPartyType(), party.getPartyId());
            party.setId(null);
            party.setTreatyId(treatyId);
            party.setSortOrder(party.getSortOrder() == null ? order : party.getSortOrder());
            treatyPartyMapper.insert(party);
            order += 10;
        }
    }

    private void validateParty(String type, Long id) {
        boolean exists = "FACTION".equals(type)
                ? factionMapper.selectById(id) != null
                : allianceMapper.selectById(id) != null;
        if (!exists) throw new IllegalArgumentException("参与方不存在：" + type + " #" + id);
    }

    private void fillWar(War war) {
        List<WarParty> parties = warPartyMapper.selectList(Wrappers.lambdaQuery(WarParty.class)
                .eq(WarParty::getWarId, war.getId()).orderByAsc(WarParty::getSortOrder));
        for (WarParty party : parties) {
            party.setPartyName(partyName(party.getPartyType(), party.getPartyId()));
            party.setJoinAbsoluteYear(absoluteYear(party.getJoinCalendarId(), party.getJoinCalendarYear()));
            party.setExitAbsoluteYear(absoluteYear(party.getExitCalendarId(), party.getExitCalendarYear()));
        }
        war.setParties(parties);

        List<WarEvent> events = warEventMapper.selectList(Wrappers.lambdaQuery(WarEvent.class)
                .eq(WarEvent::getWarId, war.getId()).orderByAsc(WarEvent::getSortOrder));
        List<Integer> years = new ArrayList<>();
        for (WarEvent event : events) {
            Integer abs = absoluteYear(event.getCalendarId(), event.getCalendarYear());
            event.setAbsoluteYear(abs);
            event.setCalendarName(calendarName(event.getCalendarId()));
            if (event.getFactionId() != null) {
                Faction faction = factionMapper.selectById(event.getFactionId());
                event.setFactionName(faction == null ? null : faction.getName());
            }
            if (abs != null) years.add(abs);
        }
        events.sort(Comparator.comparing(WarEvent::getAbsoluteYear,
                Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(WarEvent::getSortOrder,
                Comparator.nullsLast(Comparator.naturalOrder())));
        war.setEvents(events);
        if (!years.isEmpty()) {
            war.setStartYear(Collections.min(years));
            war.setEndYear(Collections.max(years));
        }
    }

    private void fillTreaty(Treaty treaty) {
        List<TreatyParty> parties = treatyPartyMapper.selectList(Wrappers.lambdaQuery(TreatyParty.class)
                .eq(TreatyParty::getTreatyId, treaty.getId()).orderByAsc(TreatyParty::getSortOrder));
        for (TreatyParty party : parties) party.setPartyName(partyName(party.getPartyType(), party.getPartyId()));
        treaty.setParties(parties);
        treaty.setSignAbsoluteYear(absoluteYear(treaty.getSignCalendarId(), treaty.getSignCalendarYear()));
        treaty.setBreakAbsoluteYear(absoluteYear(treaty.getBreakCalendarId(), treaty.getBreakCalendarYear()));
        treaty.setSignCalendarName(calendarName(treaty.getSignCalendarId()));
        treaty.setBreakCalendarName(calendarName(treaty.getBreakCalendarId()));
    }

    /** 历法年份 -> 绝对年份：epoch_offset + year - 1 */
    private Integer absoluteYear(Long calendarId, Integer year) {
        if (calendarId == null || year == null) return null;
        Calendar calendar = calendarMapper.selectById(calendarId);
        if (calendar == null) return null;
        int offset = calendar.getEpochOffset() == null ? 0 : calendar.getEpochOffset();
        return offset + year - 1;
    }

    private String calendarName(Long calendarId) {
        if (calendarId == null) return null;
        Calendar calendar = calendarMapper.selectById(calendarId);
        return calendar == null ? null : calendar.getName();
    }

    private String partyName(String type, Long id) {
        if (id == null) return null;
        if ("ALLIANCE".equals(type)) {
            Alliance alliance = allianceMapper.selectById(id);
            return alliance == null ? null : alliance.getName();
        }
        if ("CHARACTER".equals(type)) {
            com.fantasy.world.entity.Character character = characterMapper.selectById(id);
            return character == null ? null : character.getName();
        }
        Faction faction = factionMapper.selectById(id);
        return faction == null ? null : faction.getName();
    }

    private String allianceNameOfFaction(Long factionId) {
        for (AllianceMember member : allianceMemberMapper.selectList(Wrappers.lambdaQuery(AllianceMember.class)
                .eq(AllianceMember::getFactionId, factionId))) {
            Alliance alliance = allianceMapper.selectById(member.getAllianceId());
            if (alliance != null) return alliance.getName();
        }
        return null;
    }

    private String dateLabel(String calendarName, Integer year, Integer month, Integer day) {
        if (year == null) return "";
        StringBuilder sb = new StringBuilder();
        if (StringUtils.hasText(calendarName)) sb.append(calendarName);
        sb.append(year <= 0 ? "前" + (1 - year) + "年" : year + "年");
        if (month != null && month > 0) sb.append(month).append("月");
        if (day != null && day > 0) sb.append(day).append("日");
        return sb.toString();
    }

    private War requireWar(Long id) {
        if (id == null) throw new IllegalArgumentException("缺少战争ID");
        War war = warMapper.selectById(id);
        if (war == null) throw new IllegalArgumentException("战争不存在");
        return war;
    }

    private Treaty requireTreaty(Long id) {
        if (id == null) throw new IllegalArgumentException("缺少合约ID");
        Treaty treaty = treatyMapper.selectById(id);
        if (treaty == null) throw new IllegalArgumentException("合约不存在");
        return treaty;
    }

    private int nextWarSortOrder() {
        War last = warMapper.selectList(Wrappers.lambdaQuery(War.class)
                .orderByDesc(War::getSortOrder).last("LIMIT 1")).stream().findFirst().orElse(null);
        return last == null || last.getSortOrder() == null ? 10 : last.getSortOrder() + 10;
    }

    private int nextTreatySortOrder() {
        Treaty last = treatyMapper.selectList(Wrappers.lambdaQuery(Treaty.class)
                .orderByDesc(Treaty::getSortOrder).last("LIMIT 1")).stream().findFirst().orElse(null);
        return last == null || last.getSortOrder() == null ? 10 : last.getSortOrder() + 10;
    }
}
