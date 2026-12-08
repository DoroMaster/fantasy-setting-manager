package com.fantasy.world.service;

import com.fantasy.world.dto.DiplomacyActionMatrixDto;
import com.fantasy.world.entity.DiplomacyAction;
import com.fantasy.world.entity.DiplomacyAttitude;
import com.fantasy.world.entity.DiplomacyStance;

/** 外交互动表服务：姿态 × 态度 × 互动的评价增减值 */
public interface DiplomacyActionMatrixService {

    /** 读取某姿态下的互动表；未手调的单元格返回默认计算值 */
    DiplomacyActionMatrixDto getMatrix(Long stanceId);

    /** 覆盖单个单元格 */
    DiplomacyActionMatrixDto saveCell(Long stanceId, Long attitudeId, Long actionId, Integer value);

    /** 恢复某姿态下全部互动表默认值 */
    DiplomacyActionMatrixDto resetMatrix(Long stanceId);

    /** 新增姿态时补齐该姿态下的互动表 */
    void createCellsForStance(Long stanceId);

    /** 新增态度时补齐所有姿态下的该行 */
    void createCellsForAttitude(Long attitudeId);

    /** 删除姿态 / 态度时清理对应互动表单元格 */
    void deleteByStanceId(Long stanceId);

    void deleteByAttitudeId(Long attitudeId);

    /** 读取单元格；未单独设置过时按互动基础值 × 态度倍率 × 姿态倍率计算默认值 */
    int cellValue(DiplomacyStance stance, DiplomacyAttitude attitude, DiplomacyAction action);
}
