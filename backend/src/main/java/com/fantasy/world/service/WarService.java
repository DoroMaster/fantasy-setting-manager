package com.fantasy.world.service;

import com.fantasy.world.dto.TreatyRequest;
import com.fantasy.world.dto.WarRequest;
import com.fantasy.world.dto.WarTimeline;
import com.fantasy.world.entity.Treaty;
import com.fantasy.world.entity.War;

import java.util.List;

/** 战争与合约业务接口。 */
public interface WarService {

    // 战争
    List<War> listWars();
    War getWar(Long id);
    War createWar(WarRequest request);
    War updateWar(Long id, WarRequest request);
    void deleteWar(Long id);

    // 合约
    List<Treaty> listTreaties();
    Treaty getTreaty(Long id);
    Treaty createTreaty(TreatyRequest request);
    Treaty updateTreaty(Long id, TreatyRequest request);
    void deleteTreaty(Long id);

    /** 某主体（阵营/联盟）的战争与合约时间轴，含联盟成员共享 */
    WarTimeline timeline(String partyType, Long partyId);

    /** 全局战争与合约时间轴（全部启用的战争与合约） */
    WarTimeline globalTimeline();

    /** 设置联盟成员的加入时间（关联历法年月日） */
    void updateMemberJoinDate(Long allianceId, Long factionId, Long calendarId,
                              Integer year, Integer month, Integer day);

    /** 删除阵营时清理其参与方记录 */
    void deleteByFaction(Long factionId);

    /** 删除联盟时清理其参与方记录 */
    void deleteByAlliance(Long allianceId);
}
