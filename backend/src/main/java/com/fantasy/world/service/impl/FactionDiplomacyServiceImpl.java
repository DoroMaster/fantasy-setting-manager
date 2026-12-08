package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.DiplomacyImpacts;
import com.fantasy.world.common.FactionDiplomacyRules;
import com.fantasy.world.common.SectDiplomacy;
import com.fantasy.world.dto.FactionDiplomacyDto;
import com.fantasy.world.entity.CultureReference;
import com.fantasy.world.entity.DiplomacyAction;
import com.fantasy.world.entity.DiplomacyAttitude;
import com.fantasy.world.entity.DiplomacyImpact;
import com.fantasy.world.entity.FactionDiplomacyAction;
import com.fantasy.world.entity.DiplomacyStance;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.FactionDiplomacy;
import com.fantasy.world.entity.FactionFaithReference;
import com.fantasy.world.entity.FaithSect;
import com.fantasy.world.entity.FaithSectRelation;
import com.fantasy.world.mapper.CultureReferenceMapper;
import com.fantasy.world.mapper.FactionDiplomacyMapper;
import com.fantasy.world.mapper.FactionFaithMapper;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.mapper.FaithSectMapper;
import com.fantasy.world.mapper.FaithSectRelationMapper;
import com.fantasy.world.service.DiplomacyActionService;
import com.fantasy.world.service.DiplomacyService;
import com.fantasy.world.service.FactionDiplomacyService;
import com.fantasy.world.service.FactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 阵营外交关系实现。
 *
 * <p>关系记录为单向（我方 -> 对方），建立时正反向成对写入；外交评价按方向独立计算：
 * 取我方采用的外交姿态页，对我方态度行 × 已触发影响列求和，截断到 -100~100 后映射五级。
 * 触发条件由双方五项有效理念、主流 / 官方文化、主流 / 国教信仰与派系异端关系实时判定。</p>
 */
@Service
@RequiredArgsConstructor
public class FactionDiplomacyServiceImpl implements FactionDiplomacyService {

    private final FactionMapper factionMapper;
    private final FactionService factionService;
    private final FactionDiplomacyMapper relationMapper;
    private final CultureReferenceMapper cultureReferenceMapper;
    private final FactionFaithMapper factionFaithMapper;
    private final FaithSectMapper faithSectMapper;
    private final FaithSectRelationMapper faithSectRelationMapper;
    private final FactionValueScopeService valueScopeService;
    private final DiplomacyService diplomacyService;
    private final DiplomacyActionService diplomacyActionService;

    @Override
    public List<FactionDiplomacyDto> listRelations(Long factionId) {
        Faction self = requireFaction(factionId);
        Map<Long, FactionDiplomacy> relations = relationMapper.selectList(
                        Wrappers.lambdaQuery(FactionDiplomacy.class)
                                .eq(FactionDiplomacy::getFactionId, factionId))
                .stream()
                .collect(Collectors.toMap(FactionDiplomacy::getTargetFactionId, Function.identity(), (a, b) -> a));

        List<FactionDiplomacyDto> result = new ArrayList<>();
        for (Faction target : factionService.listAll()) {
            if (Objects.equals(target.getId(), self.getId())) continue;
            result.add(buildView(self, target, relations.get(target.getId())));
        }
        result.sort(Comparator
                .comparing(FactionDiplomacyDto::isEstablished).reversed()
                .thenComparing(FactionDiplomacyDto::getEvaluation, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(FactionDiplomacyDto::getTargetName, Comparator.nullsLast(String::compareTo)));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<FactionDiplomacyDto> createRelation(Long factionId, Long targetFactionId,
                                                     Long attitudeId, String note) {
        Faction self = requireFaction(factionId);
        Faction target = requireFaction(targetFactionId);
        if (Objects.equals(self.getId(), target.getId())) {
            throw new IllegalArgumentException("不能与自己建立外交关系");
        }
        if (relationMapper.selectOne(Wrappers.lambdaQuery(FactionDiplomacy.class)
                .eq(FactionDiplomacy::getFactionId, factionId)
                .eq(FactionDiplomacy::getTargetFactionId, targetFactionId)) != null) {
            throw new IllegalArgumentException("已经建立外交关系，请直接编辑");
        }
        Long resolvedAttitude = resolveAttitudeId(attitudeId);
        String normalizedNote = normalizeNote(note);

        FactionDiplomacy forward = newRelation(self.getId(), target.getId(), resolvedAttitude, normalizedNote);
        FactionDiplomacy backward = newRelation(target.getId(), self.getId(),
                diplomacyService.defaultAttitude().getId(), null);
        relationMapper.insert(forward);
        relationMapper.insert(backward);

        EvaluationResult forwardEval = evaluate(self, target, resolvedAttitude);
        EvaluationResult backwardEval = evaluate(target, self, backward.getAttitudeId());
        relationMapper.updateEvaluation(forward.getId(), forwardEval.getEvaluation());
        relationMapper.updateEvaluation(backward.getId(), backwardEval.getEvaluation());
        return listRelations(factionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionDiplomacyDto updateRelation(Long factionId, Long targetFactionId,
                                               Long attitudeId, String note) {
        requireFaction(factionId);
        requireFaction(targetFactionId);
        FactionDiplomacy row = relationMapper.selectOne(Wrappers.lambdaQuery(FactionDiplomacy.class)
                .eq(FactionDiplomacy::getFactionId, factionId)
                .eq(FactionDiplomacy::getTargetFactionId, targetFactionId));
        if (row == null) {
            throw new IllegalArgumentException("尚未建立外交关系，请先建立");
        }
        Long resolvedAttitude = resolveAttitudeId(attitudeId);
        relationMapper.update(null, Wrappers.lambdaUpdate(FactionDiplomacy.class)
                .set(FactionDiplomacy::getAttitudeId, resolvedAttitude)
                .set(FactionDiplomacy::getNote, normalizeNote(note))
                .eq(FactionDiplomacy::getId, row.getId()));

        EvaluationResult result = evaluate(requireFaction(factionId), requireFaction(targetFactionId), resolvedAttitude);
        relationMapper.updateEvaluation(row.getId(), result.getEvaluation());
        return buildView(requireFaction(factionId), requireFaction(targetFactionId),
                relationMapper.selectById(row.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRelation(Long factionId, Long targetFactionId) {
        requireFaction(factionId);
        requireFaction(targetFactionId);
        if (Objects.equals(factionId, targetFactionId)) {
            throw new IllegalArgumentException("不能删除自己的外交关系");
        }
        relationMapper.deleteByPair(factionId, targetFactionId);
        diplomacyActionService.deleteByPair(factionId, targetFactionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Faction setStance(Long factionId, Long stanceId) {
        requireFaction(factionId);
        Long resolvedStanceId = stanceId == null ? diplomacyService.defaultStance().getId() : stanceId;
        DiplomacyStance stance = diplomacyService.listStances().stream()
                .filter(item -> Objects.equals(item.getId(), resolvedStanceId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("外交姿态不存在，ID: " + resolvedStanceId));
        factionMapper.update(null, Wrappers.lambdaUpdate(Faction.class)
                .set(Faction::getDiplomacyStanceId, stance.getId())
                .eq(Faction::getId, factionId));
        return factionService.getById(factionId);
    }

    // ------------------------------------------------------------------
    // 评价计算
    // ------------------------------------------------------------------

    private FactionDiplomacyDto buildView(Faction self, Faction target, FactionDiplomacy row) {
        Long attitudeId = row == null ? diplomacyService.defaultAttitude().getId() : row.getAttitudeId();
        if (attitudeId == null) attitudeId = diplomacyService.defaultAttitude().getId();
        EvaluationResult evaluation = evaluate(self, target, attitudeId);

        FactionDiplomacyDto dto = new FactionDiplomacyDto();
        dto.setId(row == null ? null : row.getId());
        dto.setFactionId(self.getId());
        dto.setTargetFactionId(target.getId());
        dto.setTargetName(target.getName());
        dto.setAttitudeId(row == null || row.getAttitudeId() == null ? null : row.getAttitudeId());
        AttitudeLookup lookup = attitudeLookup(attitudeId);
        dto.setAttitudeName(row == null || row.getAttitudeId() == null ? null : lookup.getName());
        dto.setEvaluation(evaluation.getEvaluation());
        dto.setEvaluationLevel(evaluation.getLevel());
        dto.setEvaluationLabel(FactionDiplomacyRules.levelLabel(evaluation.getLevel()));
        dto.setNote(row == null ? null : row.getNote());
        dto.setEstablished(row != null);
        for (Map.Entry<String, Integer> hit : evaluation.getHits().entrySet()) {
            DiplomacyImpact impact = impactByCode(hit.getKey());
            FactionDiplomacyDto.ImpactHit item = new FactionDiplomacyDto.ImpactHit();
            item.setCode(hit.getKey());
            item.setName(impact == null ? hit.getKey() : impact.getName());
            item.setKind(impact == null ? null : impact.getKind());
            item.setValue(hit.getValue());
            dto.getTriggers().add(item);
        }
        Map<Long, DiplomacyAction> actionMap = diplomacyActionService.listActions().stream()
                .collect(Collectors.toMap(DiplomacyAction::getId, Function.identity(), (a, b) -> a));
        for (FactionDiplomacyAction record : diplomacyActionService.listFor(self.getId(), target.getId())) {
            DiplomacyAction action = actionMap.get(record.getActionId());
            FactionDiplomacyDto.InteractionHit item = new FactionDiplomacyDto.InteractionHit();
            item.setId(record.getId());
            item.setActionId(record.getActionId());
            item.setCode(action == null ? null : action.getCode());
            item.setName(action == null ? ("互动 #" + record.getActionId()) : action.getName());
            item.setKind(action == null ? null : action.getKind());
            item.setValue(record.getValue());
            item.setNote(record.getNote());
            item.setCreatedAt(record.getCreatedAt());
            dto.getInteractions().add(item);
        }
        return dto;
    }

    private EvaluationResult evaluate(Faction self, Faction target, Long attitudeId) {
        DiplomacyStance stance = stanceOf(self);
        AttitudeLookup attitude = attitudeLookup(attitudeId);
        Map<String, DiplomacyImpact> impactsByCode = new LinkedHashMap<>();
        for (DiplomacyImpact impact : diplomacyService.listImpacts()) {
            impactsByCode.put(impact.getCode(), impact);
        }

        Set<String> triggered = new LinkedHashSet<>();
        boolean ideologyEnabled = com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled();
        if (ideologyEnabled) {
            int[] selfIdeology = ideologyOf(self);
            int[] targetIdeology = ideologyOf(target);
            Integer selfTop = topIndex(selfIdeology);
            Integer targetTop = topIndex(targetIdeology);
            if (selfTop != null && selfTop.equals(targetTop)) {
                triggered.add(DiplomacyImpacts.SAME_TOP_IDEOLOGY);
            }
            if (selfTop != null && !selfTop.equals(targetTop)
                    && selfIdeology[selfTop] > targetIdeology[selfTop]) {
                triggered.add(DiplomacyImpacts.RELATIVE_TOP_IDEOLOGY);
            }
        }
        // 社会发展度由五项有效理念合计得出，方向固定：对方更强为压力，对方更弱为优势
        int selfDevelopment = nvl(self.getSocialDevelopment());
        int targetDevelopment = nvl(target.getSocialDevelopment());
        if (targetDevelopment > selfDevelopment) {
            triggered.add(DiplomacyImpacts.TARGET_SOCIAL_DEVELOPMENT_HIGHER);
        } else if (targetDevelopment < selfDevelopment) {
            triggered.add(DiplomacyImpacts.TARGET_SOCIAL_DEVELOPMENT_LOWER);
        }

        Long selfMainCulture = valueScopeService.resolveMainCultureId(self.getId());
        Long targetMainCulture = valueScopeService.resolveMainCultureId(target.getId());
        if (selfMainCulture != null && selfMainCulture.equals(targetMainCulture)) {
            triggered.add(DiplomacyImpacts.SAME_MAIN_CULTURE);
        }
        Set<Long> selfOfficialCultures = officialCultureIds(self.getId());
        selfOfficialCultures.retainAll(officialCultureIds(target.getId()));
        if (!selfOfficialCultures.isEmpty()) {
            triggered.add(DiplomacyImpacts.SAME_OFFICIAL_CULTURE);
        }

        Faiths selfFaiths = faithSnapshot(self.getId());
        Faiths targetFaiths = faithSnapshot(target.getId());
        if (selfFaiths.mainFaithId != null && selfFaiths.mainFaithId.equals(targetFaiths.mainFaithId)) {
            triggered.add(DiplomacyImpacts.SAME_MAIN_FAITH);
        }
        if (selfFaiths.stateSectId != null && selfFaiths.stateSectId.equals(targetFaiths.stateSectId)) {
            triggered.add(DiplomacyImpacts.SAME_STATE_FAITH);
        }
        if (stateFaithDeclaredHeretic(selfFaiths, targetFaiths)) {
            triggered.add(DiplomacyImpacts.STATE_FAITH_HERESY);
        }
        if (targetFaiths.suppressedFaithIds.stream().anyMatch(selfFaiths.faithIds::contains)) {
            triggered.add(DiplomacyImpacts.FAITH_SUPPRESSED);
        }

        Map<String, Integer> hits = new LinkedHashMap<>();
        int total = 0;
        for (Map.Entry<String, DiplomacyImpact> entry : impactsByCode.entrySet()) {
            if (!triggered.contains(entry.getKey())) continue;
            int value = diplomacyService.cellValue(stance, attitude.getAttitude(), entry.getValue());
            hits.put(entry.getKey(), value);
            total += value;
        }
        // 外交互动为主动行为，产生固定评价增减，不受姿态 / 态度倍率影响
        total += diplomacyActionService.totalFor(self.getId(), target.getId());
        int evaluation = FactionDiplomacyRules.clamp(total);
        return new EvaluationResult(evaluation, FactionDiplomacyRules.levelOf(evaluation), hits);
    }

    private DiplomacyStance stanceOf(Faction faction) {
        if (faction.getDiplomacyStanceId() != null) {
            DiplomacyStance stance = diplomacyService.listStances().stream()
                    .filter(item -> Objects.equals(item.getId(), faction.getDiplomacyStanceId()))
                    .findFirst()
                    .orElse(null);
            if (stance != null) return stance;
        }
        return diplomacyService.defaultStance();
    }

    private AttitudeLookup attitudeLookup(Long attitudeId) {
        DiplomacyAttitude attitude = diplomacyService.listAttitudes().stream()
                .filter(item -> Objects.equals(item.getId(), attitudeId))
                .findFirst()
                .orElseGet(diplomacyService::defaultAttitude);
        return new AttitudeLookup(attitude, attitude.getName());
    }

    private DiplomacyImpact impactByCode(String code) {
        return diplomacyService.listImpacts().stream()
                .filter(item -> Objects.equals(item.getCode(), code))
                .findFirst()
                .orElse(null);
    }

    private Faiths faithSnapshot(Long factionId) {
        Faiths snapshot = new Faiths();
        Map<Long, FaithSect> sectMap = faithSectMapper.selectList(null).stream()
                .collect(Collectors.toMap(FaithSect::getId, Function.identity(), (a, b) -> a));
        List<FactionFaithReference> refs = factionFaithMapper.selectList(
                Wrappers.lambdaQuery(FactionFaithReference.class).eq(FactionFaithReference::getFactionId, factionId));
        for (FactionFaithReference ref : refs) {
            FaithSect sect = sectMap.get(ref.getSectId());
            if (sect != null && sect.getFaithId() != null) {
                snapshot.faithIds.add(sect.getFaithId());
                if ("OPPOSED".equals(ref.getAttitude()) || "BANNED".equals(ref.getAttitude())) {
                    snapshot.suppressedFaithIds.add(sect.getFaithId());
                }
            }
            if ("STATE".equals(ref.getAttitude())) {
                snapshot.stateSectId = ref.getSectId();
            }
        }
        Long mainSectId = valueScopeService.resolveMainSectId(factionId);
        FaithSect mainSect = mainSectId == null ? null : sectMap.get(mainSectId);
        snapshot.mainFaithId = mainSect == null ? null : mainSect.getFaithId();
        snapshot.stateSect = snapshot.stateSectId == null ? null : sectMap.get(snapshot.stateSectId);
        return snapshot;
    }

    private boolean stateFaithDeclaredHeretic(Faiths self, Faiths target) {
        if (self.stateSectId == null || target.stateSectId == null) return false;
        FaithSectRelation relation = faithSectRelationMapper.selectOne(
                Wrappers.lambdaQuery(FaithSectRelation.class)
                        .and(w -> w.eq(FaithSectRelation::getSectAId, self.stateSectId)
                                .eq(FaithSectRelation::getSectBId, target.stateSectId))
                        .or(w -> w.eq(FaithSectRelation::getSectAId, target.stateSectId)
                                .eq(FaithSectRelation::getSectBId, self.stateSectId)));
        if (relation == null || !SectDiplomacy.HERETICAL.equals(relation.getAttitude())) return false;
        boolean orthodoxDeclaration = self.stateSect != null && Boolean.TRUE.equals(self.stateSect.getIsOrthodox());
        return orthodoxDeclaration || nvl(relation.getDivergence()) >= SectDiplomacy.heresyThreshold();
    }

    private Set<Long> officialCultureIds(Long factionId) {
        Set<Long> ids = new HashSet<>();
        for (CultureReference ref : cultureReferenceMapper.selectList(
                Wrappers.lambdaQuery(CultureReference.class)
                        .eq(CultureReference::getFactionId, factionId)
                        .eq(CultureReference::getAttitude, "OFFICIAL"))) {
            if (ref.getCultureId() != null) ids.add(ref.getCultureId());
        }
        return ids;
    }

    private int[] ideologyOf(Faction faction) {
        return new int[]{
                nvl(faction.getPolityDestruction()) + nvl(faction.getTechDestruction()) + nvl(faction.getValueDestruction()),
                nvl(faction.getPolityFusion()) + nvl(faction.getTechFusion()) + nvl(faction.getValueFusion()),
                nvl(faction.getPolityOrder()) + nvl(faction.getTechOrder()) + nvl(faction.getValueOrder()),
                nvl(faction.getPolityReason()) + nvl(faction.getTechReason()) + nvl(faction.getValueReason()),
                nvl(faction.getPolityNature()) + nvl(faction.getTechNature()) + nvl(faction.getValueNature())
        };
    }

    /** 返回五项中唯一最高项的索引；全部不为正或并列最高时返回 null */
    private Integer topIndex(int[] values) {
        int max = 0;
        Integer index = null;
        boolean tie = false;
        for (int i = 0; i < values.length; i++) {
            if (values[i] > max) {
                max = values[i];
                index = i;
                tie = false;
            } else if (values[i] == max && max > 0) {
                tie = true;
            }
        }
        return tie ? null : index;
    }

    private FactionDiplomacy newRelation(Long factionId, Long targetId, Long attitudeId, String note) {
        FactionDiplomacy row = new FactionDiplomacy();
        row.setFactionId(factionId);
        row.setTargetFactionId(targetId);
        row.setAttitudeId(attitudeId);
        row.setEvaluation(0);
        row.setNote(note);
        return row;
    }

    private Long resolveAttitudeId(Long attitudeId) {
        if (attitudeId == null) return diplomacyService.defaultAttitude().getId();
        boolean exists = diplomacyService.listAttitudes().stream()
                .anyMatch(item -> Objects.equals(item.getId(), attitudeId));
        if (!exists) throw new IllegalArgumentException("外交态度不存在，ID: " + attitudeId);
        return attitudeId;
    }

    private String normalizeNote(String note) {
        if (note == null) return null;
        String value = note.trim();
        if (value.length() > 500) throw new IllegalArgumentException("关系备注不能超过 500 字");
        return value.isEmpty() ? null : value;
    }

    private Faction requireFaction(Long id) {
        if (id == null || !StringUtils.hasText(String.valueOf(id))) {
            throw new IllegalArgumentException("阵营ID不能为空");
        }
        if (factionMapper.selectById(id) == null) {
            throw new IllegalArgumentException("阵营不存在，ID: " + id);
        }
        // 必须取带政体 / 科技 / 价值观贡献的视图，否则五项有效理念全为 0，无法判定触发条件
        return factionService.getById(id);
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private static class Faiths {
        private final Set<Long> faithIds = new HashSet<>();
        private final Set<Long> suppressedFaithIds = new HashSet<>();
        private Long mainFaithId;
        private Long stateSectId;
        private FaithSect stateSect;
    }

    private static class AttitudeLookup {
        private final DiplomacyAttitude attitude;
        private final String name;

        private AttitudeLookup(DiplomacyAttitude attitude, String name) {
            this.attitude = attitude;
            this.name = name;
        }

        private DiplomacyAttitude getAttitude() {
            return attitude;
        }

        private String getName() {
            return name;
        }
    }

    private static class EvaluationResult {
        private final int evaluation;
        private final String level;
        private final Map<String, Integer> hits;

        private EvaluationResult(int evaluation, String level, Map<String, Integer> hits) {
            this.evaluation = evaluation;
            this.level = level;
            this.hits = hits;
        }

        private int getEvaluation() {
            return evaluation;
        }

        private String getLevel() {
            return level;
        }

        private Map<String, Integer> getHits() {
            return hits;
        }
    }
}
