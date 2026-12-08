package com.fantasy.world.service;

import com.fantasy.world.dto.FactionDiplomacyDto;
import com.fantasy.world.entity.Faction;

import java.util.List;

/** 阵营外交关系与单方面评价服务 */
public interface FactionDiplomacyService {

    /** 列出与其余阵营的外交关系（未建立者也返回预测评价） */
    List<FactionDiplomacyDto> listRelations(Long factionId);

    /** 建立双向外交关系：同时写入本方与对方的单向记录 */
    List<FactionDiplomacyDto> createRelation(Long factionId, Long targetFactionId, Long attitudeId, String note);

    /** 更新本方对对方的态度与备注，只影响本方记录 */
    FactionDiplomacyDto updateRelation(Long factionId, Long targetFactionId, Long attitudeId, String note);

    /** 删除双方之间的全部外交关系记录 */
    void deleteRelation(Long factionId, Long targetFactionId);

    /** 设置阵营采用的外交姿态 */
    Faction setStance(Long factionId, Long stanceId);
}
