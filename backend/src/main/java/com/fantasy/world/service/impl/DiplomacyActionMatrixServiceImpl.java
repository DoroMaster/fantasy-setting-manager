package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.FactionDiplomacyRules;
import com.fantasy.world.dto.DiplomacyActionMatrixDto;
import com.fantasy.world.entity.DiplomacyAction;
import com.fantasy.world.entity.DiplomacyActionMatrix;
import com.fantasy.world.entity.DiplomacyAttitude;
import com.fantasy.world.entity.DiplomacyStance;
import com.fantasy.world.mapper.DiplomacyActionMapper;
import com.fantasy.world.mapper.DiplomacyActionMatrixMapper;
import com.fantasy.world.mapper.DiplomacyAttitudeMapper;
import com.fantasy.world.mapper.DiplomacyStanceMapper;
import com.fantasy.world.service.DiplomacyActionMatrixService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 外交互动表业务实现 */
@Service
@RequiredArgsConstructor
public class DiplomacyActionMatrixServiceImpl implements DiplomacyActionMatrixService {

    private final DiplomacyActionMatrixMapper matrixMapper;
    private final DiplomacyStanceMapper stanceMapper;
    private final DiplomacyAttitudeMapper attitudeMapper;
    private final DiplomacyActionMapper actionMapper;

    @Override
    public DiplomacyActionMatrixDto getMatrix(Long stanceId) {
        DiplomacyStance stance = requireStance(stanceId);
        List<DiplomacyAttitude> attitudes = listAttitudes();
        List<DiplomacyAction> actions = listActions();

        DiplomacyActionMatrixDto dto = new DiplomacyActionMatrixDto();
        dto.setStanceId(stance.getId());
        dto.setStanceName(stance.getName());
        dto.setStanceDescription(stance.getDescription());
        for (DiplomacyAction action : actions) {
            DiplomacyActionMatrixDto.ActionColumn column = new DiplomacyActionMatrixDto.ActionColumn();
            column.setId(action.getId());
            column.setCode(action.getCode());
            column.setName(action.getName());
            column.setDescription(action.getDescription());
            column.setKind(action.getKind());
            column.setColor(action.getColor());
            column.setBaseValue(action.getValue());
            dto.getActions().add(column);
        }

        Map<String, Integer> stored = new HashMap<>();
        for (DiplomacyActionMatrix cell : matrixMapper.selectList(
                Wrappers.lambdaQuery(DiplomacyActionMatrix.class).eq(DiplomacyActionMatrix::getStanceId, stanceId))) {
            stored.put(cellKey(cell.getAttitudeId(), cell.getActionId()), cell.getValue());
        }
        for (DiplomacyAttitude attitude : attitudes) {
            DiplomacyActionMatrixDto.MatrixRow row = new DiplomacyActionMatrixDto.MatrixRow();
            row.setAttitudeId(attitude.getId());
            row.setAttitudeName(attitude.getName());
            row.setDescription(attitude.getDescription());
            row.setColor(attitude.getColor());
            row.setWeight(attitude.getWeight());
            for (DiplomacyAction action : actions) {
                Integer value = stored.get(cellKey(attitude.getId(), action.getId()));
                if (value == null) {
                    value = FactionDiplomacyRules.defaultValue(nvl(action.getValue()),
                            nvl(attitude.getWeight()), nvl(stance.getFactor()));
                }
                row.getValues().put(String.valueOf(action.getId()), value);
            }
            dto.getRows().add(row);
        }
        return dto;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DiplomacyActionMatrixDto saveCell(Long stanceId, Long attitudeId, Long actionId, Integer value) {
        requireStance(stanceId);
        requireAttitude(attitudeId);
        requireAction(actionId);
        validateValue(value);
        DiplomacyActionMatrix cell = matrixMapper.selectOne(Wrappers.lambdaQuery(DiplomacyActionMatrix.class)
                .eq(DiplomacyActionMatrix::getStanceId, stanceId)
                .eq(DiplomacyActionMatrix::getAttitudeId, attitudeId)
                .eq(DiplomacyActionMatrix::getActionId, actionId));
        if (cell == null) {
            insertCell(stanceId, attitudeId, actionId, value);
        } else {
            cell.setValue(value);
            matrixMapper.updateById(cell);
        }
        return getMatrix(stanceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DiplomacyActionMatrixDto resetMatrix(Long stanceId) {
        DiplomacyStance stance = requireStance(stanceId);
        matrixMapper.deleteByStanceId(stanceId);
        for (DiplomacyAttitude attitude : listAttitudes()) {
            for (DiplomacyAction action : listActions()) {
                insertCell(stanceId, attitude.getId(), action.getId(),
                        FactionDiplomacyRules.defaultValue(nvl(action.getValue()),
                                nvl(attitude.getWeight()), nvl(stance.getFactor())));
            }
        }
        return getMatrix(stanceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createCellsForStance(Long stanceId) {
        DiplomacyStance stance = requireStance(stanceId);
        for (DiplomacyAttitude attitude : listAttitudes()) {
            for (DiplomacyAction action : listActions()) {
                if (findCell(stanceId, attitude.getId(), action.getId()) != null) continue;
                insertCell(stanceId, attitude.getId(), action.getId(),
                        FactionDiplomacyRules.defaultValue(nvl(action.getValue()),
                                nvl(attitude.getWeight()), nvl(stance.getFactor())));
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createCellsForAttitude(Long attitudeId) {
        DiplomacyAttitude attitude = requireAttitude(attitudeId);
        for (DiplomacyStance stance : listStances()) {
            for (DiplomacyAction action : listActions()) {
                if (findCell(stance.getId(), attitudeId, action.getId()) != null) continue;
                insertCell(stance.getId(), attitudeId, action.getId(),
                        FactionDiplomacyRules.defaultValue(nvl(action.getValue()),
                                nvl(attitude.getWeight()), nvl(stance.getFactor())));
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByStanceId(Long stanceId) {
        matrixMapper.deleteByStanceId(stanceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByAttitudeId(Long attitudeId) {
        matrixMapper.deleteByAttitudeId(attitudeId);
    }

    @Override
    public int cellValue(DiplomacyStance stance, DiplomacyAttitude attitude, DiplomacyAction action) {
        DiplomacyActionMatrix cell = findCell(stance.getId(), attitude.getId(), action.getId());
        if (cell != null && cell.getValue() != null) {
            return FactionDiplomacyRules.clamp(cell.getValue());
        }
        return FactionDiplomacyRules.defaultValue(nvl(action.getValue()),
                nvl(attitude.getWeight()), nvl(stance.getFactor()));
    }

    private DiplomacyActionMatrix findCell(Long stanceId, Long attitudeId, Long actionId) {
        return matrixMapper.selectOne(Wrappers.lambdaQuery(DiplomacyActionMatrix.class)
                .eq(DiplomacyActionMatrix::getStanceId, stanceId)
                .eq(DiplomacyActionMatrix::getAttitudeId, attitudeId)
                .eq(DiplomacyActionMatrix::getActionId, actionId));
    }

    private void insertCell(Long stanceId, Long attitudeId, Long actionId, int value) {
        DiplomacyActionMatrix cell = new DiplomacyActionMatrix();
        cell.setStanceId(stanceId);
        cell.setAttitudeId(attitudeId);
        cell.setActionId(actionId);
        cell.setValue(value);
        matrixMapper.insert(cell);
    }

    private List<DiplomacyStance> listStances() {
        return stanceMapper.selectList(Wrappers.lambdaQuery(DiplomacyStance.class)
                .orderByAsc(DiplomacyStance::getSortOrder)
                .orderByAsc(DiplomacyStance::getId));
    }

    private List<DiplomacyAttitude> listAttitudes() {
        return attitudeMapper.selectList(Wrappers.lambdaQuery(DiplomacyAttitude.class)
                .orderByAsc(DiplomacyAttitude::getSortOrder)
                .orderByAsc(DiplomacyAttitude::getId));
    }

    private List<DiplomacyAction> listActions() {
        return actionMapper.selectList(Wrappers.lambdaQuery(DiplomacyAction.class)
                .orderByAsc(DiplomacyAction::getSortOrder)
                .orderByAsc(DiplomacyAction::getId));
    }

    private DiplomacyStance requireStance(Long id) {
        if (id == null) throw new IllegalArgumentException("外交姿态ID不能为空");
        DiplomacyStance stance = stanceMapper.selectById(id);
        if (stance == null) throw new IllegalArgumentException("外交姿态不存在，ID: " + id);
        return stance;
    }

    private DiplomacyAttitude requireAttitude(Long id) {
        if (id == null) throw new IllegalArgumentException("外交态度ID不能为空");
        DiplomacyAttitude attitude = attitudeMapper.selectById(id);
        if (attitude == null) throw new IllegalArgumentException("外交态度不存在，ID: " + id);
        return attitude;
    }

    private DiplomacyAction requireAction(Long id) {
        if (id == null) throw new IllegalArgumentException("外交互动ID不能为空");
        DiplomacyAction action = actionMapper.selectById(id);
        if (action == null) throw new IllegalArgumentException("外交互动不存在，ID: " + id);
        return action;
    }

    private void validateValue(Integer value) {
        if (value == null || value < FactionDiplomacyRules.EVALUATION_MIN
                || value > FactionDiplomacyRules.EVALUATION_MAX) {
            throw new IllegalArgumentException("外交互动评价影响必须在 -100~100 之间");
        }
    }

    private String cellKey(Long attitudeId, Long actionId) {
        return attitudeId + ":" + actionId;
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
