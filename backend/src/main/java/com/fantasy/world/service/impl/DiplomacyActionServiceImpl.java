package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.FactionDiplomacyRules;
import com.fantasy.world.entity.DiplomacyAction;
import com.fantasy.world.entity.DiplomacyAttitude;
import com.fantasy.world.entity.DiplomacyStance;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.FactionDiplomacy;
import com.fantasy.world.entity.FactionDiplomacyAction;
import com.fantasy.world.mapper.DiplomacyActionMapper;
import com.fantasy.world.mapper.FactionDiplomacyActionMapper;
import com.fantasy.world.mapper.FactionDiplomacyMapper;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.service.DiplomacyActionMatrixService;
import com.fantasy.world.service.DiplomacyActionService;
import com.fantasy.world.service.DiplomacyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/** 外交互动业务实现：互动为单向行为，按当前姿态与目标态度查互动表取值并写快照 */
@Service
@RequiredArgsConstructor
public class DiplomacyActionServiceImpl implements DiplomacyActionService {

    private final DiplomacyActionMapper actionMapper;
    private final FactionDiplomacyActionMapper recordMapper;
    private final FactionDiplomacyMapper relationMapper;
    private final FactionMapper factionMapper;
    private final DiplomacyService diplomacyService;
    private final DiplomacyActionMatrixService actionMatrixService;

    @Override
    public List<DiplomacyAction> listActions() {
        return actionMapper.selectList(Wrappers.lambdaQuery(DiplomacyAction.class)
                .orderByAsc(DiplomacyAction::getSortOrder)
                .orderByAsc(DiplomacyAction::getId));
    }

    @Override
    public List<FactionDiplomacyAction> listFor(Long factionId, Long targetFactionId) {
        return recordMapper.selectList(Wrappers.lambdaQuery(FactionDiplomacyAction.class)
                .eq(FactionDiplomacyAction::getFactionId, factionId)
                .eq(FactionDiplomacyAction::getTargetFactionId, targetFactionId)
                .orderByDesc(FactionDiplomacyAction::getCreatedAt)
                .orderByDesc(FactionDiplomacyAction::getId));
    }

    @Override
    public int totalFor(Long factionId, Long targetFactionId) {
        int total = 0;
        for (FactionDiplomacyAction record : listFor(factionId, targetFactionId)) {
            total += nvl(record.getValue());
        }
        return FactionDiplomacyRules.clamp(total);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactionDiplomacyAction apply(Long factionId, Long targetFactionId, Long actionId, String note) {
        requireFaction(factionId);
        requireFaction(targetFactionId);
        if (Objects.equals(factionId, targetFactionId)) {
            throw new IllegalArgumentException("不能对自己发起外交互动");
        }
        FactionDiplomacy relation = relationMapper.selectOne(Wrappers.lambdaQuery(FactionDiplomacy.class)
                .eq(FactionDiplomacy::getFactionId, factionId)
                .eq(FactionDiplomacy::getTargetFactionId, targetFactionId));
        if (relation == null) {
            throw new IllegalArgumentException("请先与该阵营建立外交关系，再发起互动");
        }
        if (actionId == null) {
            throw new IllegalArgumentException("请选择外交互动");
        }
        DiplomacyAction action = actionMapper.selectById(actionId);
        if (action == null) {
            throw new IllegalArgumentException("外交互动不存在，ID: " + actionId);
        }
        DiplomacyStance stance = resolveStance(factionId);
        DiplomacyAttitude attitude = resolveAttitude(relation.getAttitudeId());
        int value = actionMatrixService.cellValue(stance, attitude, action);
        String normalizedNote = normalizeNote(note);
        FactionDiplomacyAction record = new FactionDiplomacyAction();
        record.setFactionId(factionId);
        record.setTargetFactionId(targetFactionId);
        record.setActionId(actionId);
        record.setValue(FactionDiplomacyRules.clamp(value));
        record.setNote(normalizedNote);
        recordMapper.insert(record);
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void undo(Long factionId, Long recordId) {
        if (recordId == null) {
            throw new IllegalArgumentException("互动记录ID不能为空");
        }
        FactionDiplomacyAction record = recordMapper.selectById(recordId);
        if (record == null || !Objects.equals(record.getFactionId(), factionId)) {
            throw new IllegalArgumentException("互动记录不存在或不属于当前阵营");
        }
        recordMapper.deleteById(recordId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByPair(Long factionId, Long targetFactionId) {
        recordMapper.deleteByPair(factionId, targetFactionId);
    }

    private String normalizeNote(String note) {
        if (note == null) return null;
        String value = note.trim();
        if (value.length() > 500) {
            throw new IllegalArgumentException("互动备注不能超过 500 字");
        }
        return value.isEmpty() ? null : value;
    }

    private DiplomacyStance resolveStance(Long factionId) {
        Faction faction = factionMapper.selectById(factionId);
        if (faction == null || faction.getDiplomacyStanceId() == null) {
            return diplomacyService.defaultStance();
        }
        return diplomacyService.listStances().stream()
                .filter(item -> Objects.equals(item.getId(), faction.getDiplomacyStanceId()))
                .findFirst()
                .orElseGet(diplomacyService::defaultStance);
    }

    private DiplomacyAttitude resolveAttitude(Long attitudeId) {
        if (attitudeId == null) return diplomacyService.defaultAttitude();
        return diplomacyService.listAttitudes().stream()
                .filter(item -> Objects.equals(item.getId(), attitudeId))
                .findFirst()
                .orElseGet(diplomacyService::defaultAttitude);
    }

    private void requireFaction(Long id) {
        if (factionMapper.selectById(id) == null) {
            throw new IllegalArgumentException("阵营不存在，ID: " + id);
        }
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
