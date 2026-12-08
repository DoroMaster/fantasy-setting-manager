package com.fantasy.world.service;

import com.fantasy.world.dto.DiplomacyMatrixDto;
import com.fantasy.world.entity.DiplomacyAttitude;
import com.fantasy.world.entity.DiplomacyImpact;
import com.fantasy.world.entity.DiplomacyStance;

import java.util.List;

/** 外交姿态 / 态度 / 固定影响 / 影响表服务 */
public interface DiplomacyService {

    List<DiplomacyStance> listStances();

    DiplomacyStance createStance(DiplomacyStance input);

    DiplomacyStance updateStance(Long id, DiplomacyStance input);

    void deleteStance(Long id);

    List<DiplomacyAttitude> listAttitudes();

    DiplomacyAttitude createAttitude(DiplomacyAttitude input);

    DiplomacyAttitude updateAttitude(Long id, DiplomacyAttitude input);

    void deleteAttitude(Long id);

    /** 固定触发条件，只读 */
    List<DiplomacyImpact> listImpacts();

    DiplomacyMatrixDto getMatrix(Long stanceId);

    DiplomacyMatrixDto saveCell(Long stanceId, Long attitudeId, Long impactId, Integer value);

    DiplomacyMatrixDto resetMatrix(Long stanceId);

    DiplomacyStance defaultStance();

    DiplomacyAttitude defaultAttitude();

    /** 读取单元格；未单独设置过时按基础值 × 态度倍率 × 姿态倍率计算默认值 */
    int cellValue(DiplomacyStance stance, DiplomacyAttitude attitude, DiplomacyImpact impact);
}
