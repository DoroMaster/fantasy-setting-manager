package com.fantasy.world.service.impl;

import com.fantasy.world.entity.HexWorld;
import com.fantasy.world.service.HexWorldService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 启动时为历史地表世界补齐地下世界，保证「每个世界地图都有对应地下世界」的约束。
 * 依赖 HexWorldService 完成初始化后执行，避免目录缓存尚未就绪。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HexUnderworldInitializer {

    private final HexWorldService worldService;

    @PostConstruct
    public void init() {
        for (HexWorld world : worldService.listWorlds()) {
            if (world.getSurfaceWorldId() != null || "UNDERGROUND".equals(world.getLayer())) continue;
            try {
                HexWorld under = worldService.ensureUnderground(world.getId());
                log.info("世界 {} 的地下世界已就绪：{} (#{})", world.getName(), under.getName(), under.getId());
            } catch (Exception e) {
                log.error("为世界 {} 创建地下世界失败", world.getName(), e);
            }
        }
    }
}
