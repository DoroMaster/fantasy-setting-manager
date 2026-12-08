package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.entity.Faction;
import com.fantasy.world.entity.GlobalConfig;
import com.fantasy.world.entity.GlobalConfigHistory;
import com.fantasy.world.mapper.FactionMapper;
import com.fantasy.world.mapper.GlobalConfigHistoryMapper;
import com.fantasy.world.mapper.GlobalConfigMapper;
import com.fantasy.world.service.FactionService;
import com.fantasy.world.service.GlobalConfigService;
import com.fantasy.world.util.GlobalConfigRuntime;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GlobalConfigServiceImpl implements GlobalConfigService {

    private final GlobalConfigMapper mapper;
    private final GlobalConfigHistoryMapper historyMapper;
    private final FactionMapper factionMapper;
    private final FactionService factionService;
    private final ObjectMapper objectMapper;

    @PostConstruct
    public void initialize() {
        refreshRuntime();
    }

    @Override
    public List<GlobalConfig> list() {
        return mapper.selectList(Wrappers.lambdaQuery(GlobalConfig.class)
                .orderByAsc(GlobalConfig::getSortOrder).orderByAsc(GlobalConfig::getId));
    }

    @Override
    public GlobalConfig get(String code) {
        GlobalConfig row = mapper.selectOne(Wrappers.lambdaQuery(GlobalConfig.class)
                .eq(GlobalConfig::getCode, code));
        if (row == null) throw new IllegalArgumentException("配置项不存在：" + code);
        return row;
    }

    @Override
    public Map<String, Object> effective() {
        Map<String, Object> result = new LinkedHashMap<>();
        for (GlobalConfig row : list()) {
            if (!Boolean.FALSE.equals(row.getEnabled())) {
                result.put(row.getCode(), readJson(row.getValueJson()));
            }
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GlobalConfig update(String code, Object value, String reason) {
        GlobalConfig row = get(code);
        Object normalized = normalizeAndValidate(row, value);
        String oldValue = row.getValueJson();
        if ("ideology.enabled".equals(code) && Boolean.FALSE.equals(normalized)) {
            snapshotDevelopment();
        }
        String newValue = writeJson(normalized);
        row.setValueJson(newValue);
        mapper.updateById(row);
        record(code, oldValue, newValue, reason);
        refreshRuntime();
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GlobalConfig reset(String code) {
        GlobalConfig row = get(code);
        Object restored = readJson(row.getDefaultJson());
        String oldValue = row.getValueJson();
        String newValue = row.getDefaultJson();
        row.setValueJson(newValue);
        mapper.updateById(row);
        record(code, oldValue, newValue, "恢复默认");
        refreshRuntime();
        return row;
    }

    @Override
    public List<GlobalConfigHistory> history(String code) {
        return historyMapper.selectList(Wrappers.lambdaQuery(GlobalConfigHistory.class)
                .eq(GlobalConfigHistory::getConfigCode, code)
                .orderByDesc(GlobalConfigHistory::getChangedAt)
                .orderByDesc(GlobalConfigHistory::getId));
    }

    private void record(String code, String oldValue, String newValue, String reason) {
        GlobalConfigHistory history = new GlobalConfigHistory();
        history.setConfigCode(code);
        history.setOldValue(oldValue);
        history.setNewValue(newValue);
        history.setReason(reason);
        history.setOperator("system");
        historyMapper.insert(history);
    }

    /** 由五维切到直录前，把当前计算出的社会发展度快照写入每个阵营。 */
    private void snapshotDevelopment() {
        List<Faction> factions = factionService.listAll();
        for (Faction faction : factions) {
            if (faction.getId() == null || faction.getManualSocialDevelopment() != null) continue;
            factionMapper.update(null, Wrappers.lambdaUpdate(Faction.class)
                    .eq(Faction::getId, faction.getId())
                    .set(Faction::getManualSocialDevelopment, faction.getSocialDevelopment()));
        }
    }

    private void refreshRuntime() {
        GlobalConfigRuntime.refresh(effective());
    }

    private Object normalizeAndValidate(GlobalConfig row, Object value) {
        String schema = row.getSchemaKey() == null ? "" : row.getSchemaKey();
        if (value == null) throw new IllegalArgumentException("配置值不能为空");
        if ("BOOLEAN".equals(schema)) {
            if (value instanceof Boolean) return value;
            if (value instanceof String) {
                String text = ((String) value).trim();
                if ("true".equalsIgnoreCase(text)) return true;
                if ("false".equalsIgnoreCase(text)) return false;
            }
            throw new IllegalArgumentException("配置值必须是布尔值");
        }
        if (schema.startsWith("INT_ASC")) {
            List<?> list = asList(value);
            int expected = schema.endsWith("5") ? 5 : 4;
            if (list.size() != expected) throw new IllegalArgumentException("必须提供 " + expected + " 个门槛值");
            List<Integer> result = new ArrayList<>();
            for (Object item : list) {
                int number = intOf(item, row);
                checkRange(number, row);
                if (!result.isEmpty() && number <= result.get(result.size() - 1)) {
                    throw new IllegalArgumentException("门槛值必须严格递增");
                }
                result.add(number);
            }
            return result;
        }
        if ("DEV_WEIGHTS".equals(schema)) {
            Map<?, ?> map = asMap(value);
            Map<String, Integer> result = new LinkedHashMap<>();
            for (String key : new String[]{"organization", "tech", "alliance", "value"}) {
                Object item = map.get(key);
                if (!(item instanceof Number)) throw new IllegalArgumentException("缺少权重：" + key);
                int number = intOf(item, row);
                if (number < 0 || number > 10) throw new IllegalArgumentException("权重须在 0~10 之间");
                result.put(key, number);
            }
            return result;
        }
        if ("PURPOSE_DECAY".equals(schema)) {
            Map<?, ?> map = asMap(value);
            int step = map.containsKey("step") ? intOf(map.get("step"), row) : 10;
            int min = map.containsKey("min") ? intOf(map.get("min"), row) : 60;
            if (step < 0 || step > 100 || min < 0 || min > 100) {
                throw new IllegalArgumentException("衰减参数须在 0~100 之间");
            }
            Map<String, Integer> result = new LinkedHashMap<>();
            result.put("step", step);
            result.put("min", min);
            return result;
        }
        if ("SECT_WEIGHTS".equals(schema)) {
            Map<?, ?> map = asMap(value);
            Map<String, Integer> result = new LinkedHashMap<>();
            for (String key : new String[]{"faith", "classic", "value", "organization", "heresy"}) {
                Object item = map.get(key);
                if (!(item instanceof Number)) throw new IllegalArgumentException("缺少权重：" + key);
                int number = intOf(item, row);
                if (number < 0 || number > 100) throw new IllegalArgumentException("权重须在 0~100 之间");
                result.put(key, number);
            }
            return result;
        }
        return value;
    }

    private List<?> asList(Object value) {
        if (value instanceof List) return (List<?>) value;
        try {
            return objectMapper.readValue(String.valueOf(value), new TypeReference<List<Object>>() {});
        } catch (Exception e) {
            throw new IllegalArgumentException("配置值必须是数组");
        }
    }

    private Map<?, ?> asMap(Object value) {
        if (value instanceof Map) return (Map<?, ?>) value;
        try {
            return objectMapper.readValue(String.valueOf(value), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new IllegalArgumentException("配置值必须是对象");
        }
    }

    private int intOf(Object value, GlobalConfig row) {
        if (value instanceof Number) return ((Number) value).intValue();
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("配置项「" + row.getName() + "」存在非整数值");
        }
    }

    private void checkRange(int number, GlobalConfig row) {
        BigDecimal min = row.getMinValue();
        BigDecimal max = row.getMaxValue();
        if (min != null && number < min.intValue()) throw new IllegalArgumentException("数值不能小于 " + min.intValue());
        if (max != null && number > max.intValue()) throw new IllegalArgumentException("数值不能大于 " + max.intValue());
    }

    private Object readJson(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (Exception e) {
            return json;
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("配置序列化失败");
        }
    }
}
