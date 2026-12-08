package com.fantasy.world.service;

import com.fantasy.world.entity.GlobalConfig;
import com.fantasy.world.entity.GlobalConfigHistory;

import java.util.List;
import java.util.Map;

/** 全局配置业务接口。 */
public interface GlobalConfigService {

    /** 全部分组配置 */
    List<GlobalConfig> list();

    /** 单项配置 */
    GlobalConfig get(String code);

    /** 一次性下发生效值 */
    Map<String, Object> effective();

    /** 保存配置（自动记录变更、刷新缓存、处理模式切换副作用） */
    GlobalConfig update(String code, Object value, String reason);

    /** 恢复默认值 */
    GlobalConfig reset(String code);

    /** 变更记录 */
    List<GlobalConfigHistory> history(String code);
}
