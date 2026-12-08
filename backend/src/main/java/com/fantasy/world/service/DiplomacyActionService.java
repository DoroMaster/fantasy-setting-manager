package com.fantasy.world.service;

import com.fantasy.world.entity.DiplomacyAction;
import com.fantasy.world.entity.FactionDiplomacyAction;

import java.util.List;

/** 外交互动库与互动记录服务 */
public interface DiplomacyActionService {

    /** 固定互动库列表 */
    List<DiplomacyAction> listActions();

    /** 某方向已发起的互动记录 */
    List<FactionDiplomacyAction> listFor(Long factionId, Long targetFactionId);

    /** 互动增减合计 */
    int totalFor(Long factionId, Long targetFactionId);

    /** 对已建交阵营发起互动（单向记录） */
    FactionDiplomacyAction apply(Long factionId, Long targetFactionId, Long actionId, String note);

    /** 撤销本方发起的一条互动 */
    void undo(Long factionId, Long recordId);

    /** 删除两个阵营之间的全部互动记录 */
    void deleteByPair(Long factionId, Long targetFactionId);
}
