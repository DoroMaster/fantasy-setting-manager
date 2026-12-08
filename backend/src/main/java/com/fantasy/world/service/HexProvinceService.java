package com.fantasy.world.service;

import com.fantasy.world.dto.HexProvinceTilesRequest;
import com.fantasy.world.entity.HexProvince;

import java.util.List;
import java.util.Map;

/**
 * 行省业务接口：行省属性与成员地块编组。
 */
public interface HexProvinceService {

    /** 行省列表，附带成员地块数 */
    List<HexProvince> listProvinces(Long worldId);

    /** 行省详情 */
    HexProvince getProvince(Long worldId, Long provinceId);

    /** 新建行省，立即落库并给出默认名称/颜色/类型 */
    HexProvince createProvince(Long worldId, HexProvince input);

    /** 局部更新行省属性 */
    HexProvince updateProvince(Long worldId, Long provinceId, HexProvince input);

    /** 删除行省，事务内先清空成员归属，地块本身保留 */
    void deleteProvince(Long worldId, Long provinceId);

    /** 批量划入/移出成员地块 */
    int updateProvinceTiles(Long worldId, Long provinceId, HexProvinceTilesRequest request);

    /** 行省统计：地块数、占比、地形与资源分布 */
    Map<String, Object> stats(Long worldId, Long provinceId);
}
