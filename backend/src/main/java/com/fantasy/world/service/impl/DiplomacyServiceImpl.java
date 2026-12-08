package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.FactionDiplomacyRules;
import com.fantasy.world.dto.DiplomacyMatrixDto;
import com.fantasy.world.entity.DiplomacyAttitude;
import com.fantasy.world.entity.DiplomacyImpact;
import com.fantasy.world.entity.DiplomacyMatrix;
import com.fantasy.world.entity.DiplomacyStance;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.mapper.DiplomacyAttitudeMapper;
import com.fantasy.world.mapper.DiplomacyImpactMapper;
import com.fantasy.world.mapper.DiplomacyMatrixMapper;
import com.fantasy.world.mapper.DiplomacyStanceMapper;
import com.fantasy.world.mapper.FactionDiplomacyMapper;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.service.DiplomacyActionMatrixService;
import com.fantasy.world.service.DiplomacyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 外交姿态 / 态度 / 影响表业务实现 */
@Service
@RequiredArgsConstructor
public class DiplomacyServiceImpl implements DiplomacyService {

    private final DiplomacyStanceMapper stanceMapper;
    private final DiplomacyAttitudeMapper attitudeMapper;
    private final DiplomacyImpactMapper impactMapper;
    private final DiplomacyMatrixMapper matrixMapper;
    private final DiplomacyActionMatrixService actionMatrixService;
    private final FactionDiplomacyMapper factionDiplomacyMapper;
    private final FactionMapper factionMapper;

    @Override
    public List<DiplomacyStance> listStances() {
        return stanceMapper.selectList(Wrappers.lambdaQuery(DiplomacyStance.class)
                .orderByAsc(DiplomacyStance::getSortOrder)
                .orderByAsc(DiplomacyStance::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DiplomacyStance createStance(DiplomacyStance input) {
        if (input == null || !StringUtils.hasText(input.getName())) {
            throw new IllegalArgumentException("外交姿态名称不能为空");
        }
        String code = normalizeCode(input.getCode(), "STANCE");
        if (stanceMapper.selectOne(Wrappers.lambdaQuery(DiplomacyStance.class)
                .eq(DiplomacyStance::getCode, code)) != null) {
            throw new IllegalArgumentException("外交姿态代号已存在：" + code);
        }
        int factor = input.getFactor() == null ? 100 : input.getFactor();
        if (factor < 0 || factor > 300) {
            throw new IllegalArgumentException("姿态倍率必须在 0~300 之间");
        }
        DiplomacyStance stance = new DiplomacyStance();
        stance.setCode(code);
        stance.setName(input.getName().trim());
        stance.setDescription(input.getDescription());
        stance.setColor(input.getColor());
        stance.setFactor(factor);
        stance.setSortOrder(input.getSortOrder() == null ? 99 : input.getSortOrder());
        stanceMapper.insert(stance);

        // 新姿态自动获得一整套默认影响表与互动表
        for (DiplomacyAttitude attitude : listAttitudes()) {
            for (DiplomacyImpact impact : listImpacts()) {
                insertCell(stance.getId(), attitude.getId(), impact.getId(),
                        FactionDiplomacyRules.defaultValue(nvl(impact.getBaseValue()),
                                nvl(attitude.getWeight()), factor));
            }
        }
        actionMatrixService.createCellsForStance(stance.getId());
        return stanceMapper.selectById(stance.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DiplomacyStance updateStance(Long id, DiplomacyStance input) {
        DiplomacyStance existing = requireStance(id);
        if (input == null || !StringUtils.hasText(input.getName())) {
            throw new IllegalArgumentException("外交姿态名称不能为空");
        }
        int factor = input.getFactor() == null ? 100 : input.getFactor();
        if (factor < 0 || factor > 300) {
            throw new IllegalArgumentException("姿态倍率必须在 0~300 之间");
        }
        existing.setName(input.getName().trim());
        existing.setDescription(input.getDescription());
        existing.setColor(input.getColor());
        existing.setFactor(factor);
        existing.setSortOrder(input.getSortOrder() == null ? existing.getSortOrder() : input.getSortOrder());
        stanceMapper.updateById(existing);
        return stanceMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteStance(Long id) {
        DiplomacyStance stance = requireStance(id);
        if (FactionDiplomacyRules.DEFAULT_STANCE_CODE.equals(stance.getCode())) {
            throw new IllegalArgumentException("默认姿态「和平共处」不可删除");
        }
        Long fallback = defaultStance().getId();
        factionMapper.update(null, Wrappers.lambdaUpdate(Faction.class)
                .set(Faction::getDiplomacyStanceId, fallback)
                .eq(Faction::getDiplomacyStanceId, id));
        matrixMapper.deleteByStanceId(id);
        actionMatrixService.deleteByStanceId(id);
        stanceMapper.deleteById(id);
    }

    @Override
    public List<DiplomacyAttitude> listAttitudes() {
        return attitudeMapper.selectList(Wrappers.lambdaQuery(DiplomacyAttitude.class)
                .orderByAsc(DiplomacyAttitude::getSortOrder)
                .orderByAsc(DiplomacyAttitude::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DiplomacyAttitude createAttitude(DiplomacyAttitude input) {
        if (input == null || !StringUtils.hasText(input.getName())) {
            throw new IllegalArgumentException("外交态度名称不能为空");
        }
        String code = normalizeCode(input.getCode(), "ATTITUDE");
        if (attitudeMapper.selectOne(Wrappers.lambdaQuery(DiplomacyAttitude.class)
                .eq(DiplomacyAttitude::getCode, code)) != null) {
            throw new IllegalArgumentException("外交态度代号已存在：" + code);
        }
        int weight = input.getWeight() == null ? 100 : input.getWeight();
        validateWeight(weight);
        DiplomacyAttitude attitude = new DiplomacyAttitude();
        attitude.setCode(code);
        attitude.setName(input.getName().trim());
        attitude.setDescription(input.getDescription());
        attitude.setColor(input.getColor());
        attitude.setWeight(weight);
        attitude.setSortOrder(input.getSortOrder() == null ? 99 : input.getSortOrder());
        attitudeMapper.insert(attitude);

        for (DiplomacyStance stance : listStances()) {
            for (DiplomacyImpact impact : listImpacts()) {
                insertCell(stance.getId(), attitude.getId(), impact.getId(),
                        FactionDiplomacyRules.defaultValue(nvl(impact.getBaseValue()), weight,
                                nvl(stance.getFactor())));
            }
        }
        actionMatrixService.createCellsForAttitude(attitude.getId());
        return attitudeMapper.selectById(attitude.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DiplomacyAttitude updateAttitude(Long id, DiplomacyAttitude input) {
        DiplomacyAttitude existing = requireAttitude(id);
        if (input == null || !StringUtils.hasText(input.getName())) {
            throw new IllegalArgumentException("外交态度名称不能为空");
        }
        int weight = input.getWeight() == null ? 100 : input.getWeight();
        validateWeight(weight);
        existing.setName(input.getName().trim());
        existing.setDescription(input.getDescription());
        existing.setColor(input.getColor());
        existing.setWeight(weight);
        existing.setSortOrder(input.getSortOrder() == null ? existing.getSortOrder() : input.getSortOrder());
        attitudeMapper.updateById(existing);
        // 已手调的单元格视为用户数据，不因倍率变化覆盖；需要重置时由界面显式触发
        return attitudeMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAttitude(Long id) {
        DiplomacyAttitude attitude = requireAttitude(id);
        if (FactionDiplomacyRules.DEFAULT_ATTITUDE_CODE.equals(attitude.getCode())) {
            throw new IllegalArgumentException("默认态度「漠不关心」不可删除");
        }
        factionDiplomacyMapper.clearAttitude(id);
        matrixMapper.deleteByAttitudeId(id);
        actionMatrixService.deleteByAttitudeId(id);
        attitudeMapper.deleteById(id);
    }

    @Override
    public List<DiplomacyImpact> listImpacts() {
        return impactMapper.selectList(Wrappers.lambdaQuery(DiplomacyImpact.class)
                .orderByAsc(DiplomacyImpact::getSortOrder)
                .orderByAsc(DiplomacyImpact::getId));
    }

    @Override
    public DiplomacyMatrixDto getMatrix(Long stanceId) {
        DiplomacyStance stance = requireStance(stanceId);
        List<DiplomacyImpact> impacts = listImpacts();
        List<DiplomacyAttitude> attitudes = listAttitudes();

        DiplomacyMatrixDto dto = new DiplomacyMatrixDto();
        dto.setStanceId(stance.getId());
        dto.setStanceName(stance.getName());
        dto.setStanceDescription(stance.getDescription());
        for (DiplomacyImpact impact : impacts) {
            DiplomacyMatrixDto.ImpactColumn column = new DiplomacyMatrixDto.ImpactColumn();
            column.setId(impact.getId());
            column.setCode(impact.getCode());
            column.setName(impact.getName());
            column.setDescription(impact.getDescription());
            column.setKind(impact.getKind());
            dto.getImpacts().add(column);
        }

        Map<String, Integer> stored = new HashMap<>();
        for (DiplomacyMatrix cell : matrixMapper.selectList(
                Wrappers.lambdaQuery(DiplomacyMatrix.class).eq(DiplomacyMatrix::getStanceId, stanceId))) {
            stored.put(cellKey(cell.getAttitudeId(), cell.getImpactId()), cell.getValue());
        }
        for (DiplomacyAttitude attitude : attitudes) {
            DiplomacyMatrixDto.MatrixRow row = new DiplomacyMatrixDto.MatrixRow();
            row.setAttitudeId(attitude.getId());
            row.setAttitudeName(attitude.getName());
            row.setDescription(attitude.getDescription());
            row.setColor(attitude.getColor());
            row.setWeight(attitude.getWeight());
            for (DiplomacyImpact impact : impacts) {
                String key = cellKey(attitude.getId(), impact.getId());
                Integer value = stored.get(key);
                if (value == null) {
                    value = FactionDiplomacyRules.defaultValue(nvl(impact.getBaseValue()),
                            nvl(attitude.getWeight()), nvl(stance.getFactor()));
                }
                row.getValues().put(String.valueOf(impact.getId()), value);
            }
            dto.getRows().add(row);
        }
        return dto;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DiplomacyMatrixDto saveCell(Long stanceId, Long attitudeId, Long impactId, Integer value) {
        requireStance(stanceId);
        requireAttitude(attitudeId);
        requireImpact(impactId);
        if (value == null || value < FactionDiplomacyRules.EVALUATION_MIN
                || value > FactionDiplomacyRules.EVALUATION_MAX) {
            throw new IllegalArgumentException("外交影响数值必须在 -100~100 之间");
        }
        DiplomacyMatrix cell = matrixMapper.selectOne(Wrappers.lambdaQuery(DiplomacyMatrix.class)
                .eq(DiplomacyMatrix::getStanceId, stanceId)
                .eq(DiplomacyMatrix::getAttitudeId, attitudeId)
                .eq(DiplomacyMatrix::getImpactId, impactId));
        if (cell == null) {
            insertCell(stanceId, attitudeId, impactId, value);
        } else {
            cell.setValue(value);
            matrixMapper.updateById(cell);
        }
        return getMatrix(stanceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DiplomacyMatrixDto resetMatrix(Long stanceId) {
        DiplomacyStance stance = requireStance(stanceId);
        matrixMapper.deleteByStanceId(stanceId);
        for (DiplomacyAttitude attitude : listAttitudes()) {
            for (DiplomacyImpact impact : listImpacts()) {
                insertCell(stanceId, attitude.getId(), impact.getId(),
                        FactionDiplomacyRules.defaultValue(nvl(impact.getBaseValue()),
                                nvl(attitude.getWeight()), nvl(stance.getFactor())));
            }
        }
        return getMatrix(stanceId);
    }

    @Override
    public DiplomacyStance defaultStance() {
        DiplomacyStance stance = stanceMapper.selectOne(Wrappers.lambdaQuery(DiplomacyStance.class)
                .eq(DiplomacyStance::getCode, FactionDiplomacyRules.DEFAULT_STANCE_CODE));
        if (stance == null) {
            throw new IllegalArgumentException("系统缺少默认外交姿态，请检查外交迁移脚本");
        }
        return stance;
    }

    @Override
    public DiplomacyAttitude defaultAttitude() {
        DiplomacyAttitude attitude = attitudeMapper.selectOne(Wrappers.lambdaQuery(DiplomacyAttitude.class)
                .eq(DiplomacyAttitude::getCode, FactionDiplomacyRules.DEFAULT_ATTITUDE_CODE));
        if (attitude == null) {
            throw new IllegalArgumentException("系统缺少默认外交态度，请检查外交迁移脚本");
        }
        return attitude;
    }

    @Override
    public int cellValue(DiplomacyStance stance, DiplomacyAttitude attitude, DiplomacyImpact impact) {
        DiplomacyMatrix cell = matrixMapper.selectOne(Wrappers.lambdaQuery(DiplomacyMatrix.class)
                .eq(DiplomacyMatrix::getStanceId, stance.getId())
                .eq(DiplomacyMatrix::getAttitudeId, attitude.getId())
                .eq(DiplomacyMatrix::getImpactId, impact.getId()));
        if (cell != null && cell.getValue() != null) {
            return FactionDiplomacyRules.clamp(cell.getValue());
        }
        return FactionDiplomacyRules.defaultValue(nvl(impact.getBaseValue()),
                nvl(attitude.getWeight()), nvl(stance.getFactor()));
    }

    private void insertCell(Long stanceId, Long attitudeId, Long impactId, int value) {
        DiplomacyMatrix cell = new DiplomacyMatrix();
        cell.setStanceId(stanceId);
        cell.setAttitudeId(attitudeId);
        cell.setImpactId(impactId);
        cell.setValue(value);
        matrixMapper.insert(cell);
    }

    private String cellKey(Long attitudeId, Long impactId) {
        return attitudeId + ":" + impactId;
    }

    private void validateWeight(int weight) {
        if (weight < -100 || weight > 200) {
            throw new IllegalArgumentException("态度倍率必须在 -100~200 之间");
        }
    }

    private String normalizeCode(String code, String prefix) {
        if (!StringUtils.hasText(code)) {
            return prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        }
        return code.trim().toUpperCase(Locale.ROOT);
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

    private DiplomacyImpact requireImpact(Long id) {
        if (id == null) throw new IllegalArgumentException("外交影响ID不能为空");
        DiplomacyImpact impact = impactMapper.selectById(id);
        if (impact == null) throw new IllegalArgumentException("外交影响不存在，ID: " + id);
        return impact;
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
