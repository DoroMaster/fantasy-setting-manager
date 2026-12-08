package com.fantasy.world.service;

import java.util.Map;

/**
 * 按种子生成世界后的自动编组：行省划分与定居点布点。
 *
 * <p>只写归属列与编组表，不改动地块的地形 / 地貌 / 资源。
 * 生成前会清理该世界已有的编组定义，避免留下空壳或重复名称。</p>
 */
public interface HexAutoLayoutService {

    /** 自动划分行省，返回行省数与成员格数 */
    Map<String, Object> generateProvinces(Long worldId, int cols, int rows, long seed);

    /** 自动生成定居点，返回定居点数与成员格数 */
    Map<String, Object> generateSettlements(Long worldId, int cols, int rows, long seed);
}
