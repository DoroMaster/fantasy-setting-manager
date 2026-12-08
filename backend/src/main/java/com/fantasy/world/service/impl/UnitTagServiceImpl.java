package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.entity.Blueprint;
import com.fantasy.world.entity.Drill;
import com.fantasy.world.entity.FactionUnit;
import com.fantasy.world.entity.Unit;
import com.fantasy.world.entity.UnitTag;
import com.fantasy.world.mapper.BlueprintMapper;
import com.fantasy.world.mapper.DrillMapper;
import com.fantasy.world.mapper.FactionUnitMapper;
import com.fantasy.world.mapper.UnitMapper;
import com.fantasy.world.mapper.UnitTagMapper;
import com.fantasy.world.service.UnitTagService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UnitTagServiceImpl implements UnitTagService {

    private final UnitTagMapper mapper;
    private final DrillMapper drillMapper;
    private final BlueprintMapper blueprintMapper;
    private final UnitMapper unitMapper;
    private final FactionUnitMapper factionUnitMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<UnitTag> list() {
        return mapper.selectList(Wrappers.lambdaQuery(UnitTag.class)
                .orderByAsc(UnitTag::getSortOrder).orderByAsc(UnitTag::getId));
    }

    @Override
    public UnitTag get(Long id) {
        UnitTag tag = mapper.selectById(id);
        if (tag == null) throw new IllegalArgumentException("单位标签不存在，ID: " + id);
        return tag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UnitTag create(UnitTag tag) {
        if (tag == null) tag = new UnitTag();
        tag.setId(null);
        validate(tag, null);
        if (tag.getSortOrder() == null) {
            UnitTag last = mapper.selectList(Wrappers.lambdaQuery(UnitTag.class)
                    .orderByDesc(UnitTag::getSortOrder).last("LIMIT 1")).stream().findFirst().orElse(null);
            tag.setSortOrder(last == null || last.getSortOrder() == null ? 10 : last.getSortOrder() + 10);
        }
        mapper.insert(tag);
        return get(tag.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UnitTag update(Long id, UnitTag tag) {
        get(id);
        if (tag == null) tag = new UnitTag();
        tag.setId(id);
        validate(tag, id);
        mapper.updateById(tag);
        return get(id);
    }

    /** 删除标签时同步摘除操典 / 图纸 / 单位上的引用，保留其它标签 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        get(id);
        for (Drill row : drillMapper.selectList(Wrappers.lambdaQuery(Drill.class).isNotNull(Drill::getTagIds))) {
            String next = removeId(row.getTagIds(), id);
            if (!Objects.equals(next, row.getTagIds())) {
                row.setTagIds(next);
                drillMapper.updateById(row);
            }
        }
        for (Blueprint row : blueprintMapper.selectList(Wrappers.lambdaQuery(Blueprint.class).isNotNull(Blueprint::getTagIds))) {
            String next = removeId(row.getTagIds(), id);
            if (!Objects.equals(next, row.getTagIds())) {
                row.setTagIds(next);
                blueprintMapper.updateById(row);
            }
        }
        for (Unit row : unitMapper.selectList(Wrappers.lambdaQuery(Unit.class).isNotNull(Unit::getTagIds))) {
            String next = removeId(row.getTagIds(), id);
            if (!Objects.equals(next, row.getTagIds())) {
                row.setTagIds(next);
                unitMapper.updateById(row);
            }
        }
        for (FactionUnit row : factionUnitMapper.selectList(Wrappers.lambdaQuery(FactionUnit.class).isNotNull(FactionUnit::getTagIds))) {
            String next = removeId(row.getTagIds(), id);
            if (!Objects.equals(next, row.getTagIds())) {
                row.setTagIds(next);
                factionUnitMapper.updateById(row);
            }
        }
        mapper.deleteById(id);
    }

    @Override
    public void validateTagIds(String json) {
        if (!StringUtils.hasText(json)) return;
        List<Long> ids = parseIds(json);
        if (ids.isEmpty()) return;
        Set<Long> unique = new LinkedHashSet<>(ids);
        List<UnitTag> found = mapper.selectBatchIds(unique);
        if (found == null || found.size() != unique.size()) {
            throw new IllegalArgumentException("单位标签ID存在无效项");
        }
    }

    private void validate(UnitTag tag, Long excludeId) {
        if (!StringUtils.hasText(tag.getName())) throw new IllegalArgumentException("单位标签名称不能为空");
        tag.setName(tag.getName().trim());
        if (!StringUtils.hasText(tag.getCode())) {
            tag.setCode("UT" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
        }
        if (!StringUtils.hasText(tag.getColor())) tag.setColor("#d8b45a");
        var query = Wrappers.lambdaQuery(UnitTag.class).eq(UnitTag::getName, tag.getName());
        if (excludeId != null) query.ne(UnitTag::getId, excludeId);
        if (mapper.selectCount(query) > 0) throw new IllegalArgumentException("单位标签名称已存在：" + tag.getName());
        var codeQuery = Wrappers.lambdaQuery(UnitTag.class).eq(UnitTag::getCode, tag.getCode());
        if (excludeId != null) codeQuery.ne(UnitTag::getId, excludeId);
        if (mapper.selectCount(codeQuery) > 0) throw new IllegalArgumentException("单位标签代码已存在：" + tag.getCode());
    }

    private List<Long> parseIds(String json) {
        try {
            List<Long> ids = objectMapper.readValue(json, new TypeReference<List<Long>>() {});
            return ids == null ? new ArrayList<>() : new ArrayList<>(ids);
        } catch (Exception e) {
            throw new IllegalArgumentException("单位标签数据格式错误，须为 JSON 数组");
        }
    }

    /** 从 JSON 数组里摘除一个标签；未命中时返回原字符串，避免无谓更新 */
    private String removeId(String json, Long id) {
        List<Long> ids = parseIds(json);
        if (!ids.remove(id)) return json;
        try {
            return objectMapper.writeValueAsString(ids);
        } catch (Exception e) {
            throw new IllegalStateException("序列化单位标签失败");
        }
    }
}
