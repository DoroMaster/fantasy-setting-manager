package com.fantasy.world.service;

import com.fantasy.world.dto.HexSettlementTilesRequest;
import com.fantasy.world.entity.HexSettlement;

import java.util.List;
import java.util.Map;

/**
 * 世界定居点业务接口：四级规模（村庄 / 乡镇 / 城市 / 城市群）、多地块成员编组与统计。
 */
public interface HexSettlementService {

    List<HexSettlement> listSettlements(Long worldId);

    HexSettlement getSettlement(Long worldId, Long settlementId);

    HexSettlement createSettlement(Long worldId, HexSettlement input);

    HexSettlement updateSettlement(Long worldId, Long settlementId, HexSettlement input);

    void deleteSettlement(Long worldId, Long settlementId);

    int updateSettlementTiles(Long worldId, Long settlementId, HexSettlementTilesRequest request);

    /** 定居点统计：地块数、占比、地形与资源分布 */
    Map<String, Object> stats(Long worldId, Long settlementId);
}
