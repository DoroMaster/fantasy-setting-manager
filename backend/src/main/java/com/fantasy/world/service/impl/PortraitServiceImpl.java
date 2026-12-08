package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fantasy.world.common.CharacterGender;
import com.fantasy.world.common.PortraitGender;
import com.fantasy.world.common.PortraitPartType;
import com.fantasy.world.common.PortraitUniversalLibrary;
import com.fantasy.world.dto.CharacterPortraitRequest;
import com.fantasy.world.dto.PortraitAccessoryOffsetRequest;
import com.fantasy.world.dto.PortraitResolveDTO;
import com.fantasy.world.entity.Character;
import com.fantasy.world.entity.CharacterPortrait;
import com.fantasy.world.entity.PortraitPart;
import com.fantasy.world.entity.PortraitTemplate;
import com.fantasy.world.entity.PortraitUniversalPart;
import com.fantasy.world.entity.Race;
import com.fantasy.world.mapper.CharacterMapper;
import com.fantasy.world.mapper.CharacterPortraitMapper;
import com.fantasy.world.mapper.PortraitPartMapper;
import com.fantasy.world.mapper.PortraitTemplateMapper;
import com.fantasy.world.mapper.PortraitUniversalPartMapper;
import com.fantasy.world.mapper.RaceMapper;
import com.fantasy.world.service.PortraitService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/** 角色形象业务实现。 */
@Service
@RequiredArgsConstructor
public class PortraitServiceImpl implements PortraitService {

    private static final Pattern COLOR = Pattern.compile("^#[0-9a-fA-F]{6}$");
    private static final String IMAGE_PREFIX = "/api/portrait/files/";
    private static final long MAX_UPLOAD = 2L * 1024 * 1024;
    private static final ObjectMapper JSON = new ObjectMapper();

    private final PortraitTemplateMapper templateMapper;
    private final PortraitPartMapper partMapper;
    private final PortraitUniversalPartMapper universalPartMapper;
    private final CharacterPortraitMapper characterPortraitMapper;
    private final CharacterMapper characterMapper;
    private final RaceMapper raceMapper;

    @Value("${portrait.upload-dir:./uploads/portrait}")
    private String uploadDir;

    // ==================== 模板 ====================

    @Override
    public List<PortraitTemplate> listTemplates() {
        return templateMapper.selectList(Wrappers.lambdaQuery(PortraitTemplate.class)
                .orderByAsc(PortraitTemplate::getSortOrder).orderByAsc(PortraitTemplate::getId));
    }

    @Override
    public PortraitTemplate getTemplate(Long id) {
        PortraitTemplate template = templateMapper.selectById(id);
        if (template == null) throw new IllegalArgumentException("形象模板不存在，ID: " + id);
        return template;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PortraitTemplate createTemplate(PortraitTemplate template) {
        PortraitTemplate value = normalizeTemplate(template == null ? new PortraitTemplate() : template, null);
        templateMapper.insert(value);
        return value;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PortraitTemplate updateTemplate(Long id, PortraitTemplate template) {
        getTemplate(id);
        PortraitTemplate value = normalizeTemplate(template == null ? new PortraitTemplate() : template, id);
        // 显式 set：背景色/说明允许清空，updateById 默认忽略 null
        templateMapper.update(null, Wrappers.lambdaUpdate(PortraitTemplate.class)
                .eq(PortraitTemplate::getId, id)
                .set(PortraitTemplate::getCode, value.getCode())
                .set(PortraitTemplate::getName, value.getName())
                .set(PortraitTemplate::getDescription, value.getDescription())
                .set(PortraitTemplate::getCanvasWidth, value.getCanvasWidth())
                .set(PortraitTemplate::getCanvasHeight, value.getCanvasHeight())
                .set(PortraitTemplate::getAnchorX, value.getAnchorX())
                .set(PortraitTemplate::getAnchorY, value.getAnchorY())
                .set(PortraitTemplate::getBackgroundColor, value.getBackgroundColor())
                .set(PortraitTemplate::getSortOrder, value.getSortOrder()));
        return getTemplate(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTemplate(Long id) {
        getTemplate(id);
        partMapper.delete(Wrappers.lambdaQuery(PortraitPart.class).eq(PortraitPart::getTemplateId, id));
        characterPortraitMapper.delete(Wrappers.lambdaQuery(CharacterPortrait.class)
                .eq(CharacterPortrait::getTemplateId, id));
        raceMapper.update(null, Wrappers.lambdaUpdate(Race.class)
                .eq(Race::getPortraitTemplateId, id)
                .set(Race::getPortraitTemplateId, null));
        templateMapper.deleteById(id);
    }

    private PortraitTemplate normalizeTemplate(PortraitTemplate t, Long excludeId) {
        String code = StringUtils.hasText(t.getCode()) ? t.getCode().trim() : "TPL" + randomCode();
        var query = Wrappers.lambdaQuery(PortraitTemplate.class).eq(PortraitTemplate::getCode, code);
        if (excludeId != null) query.ne(PortraitTemplate::getId, excludeId);
        if (templateMapper.selectCount(query) > 0) throw new IllegalArgumentException("模板代号已存在：" + code);

        if (!StringUtils.hasText(t.getName())) throw new IllegalArgumentException("模板名称不能为空");
        int width = t.getCanvasWidth() == null ? 512 : t.getCanvasWidth();
        int height = t.getCanvasHeight() == null ? 512 : t.getCanvasHeight();
        if (width < 64 || width > 2048 || height < 64 || height > 2048) {
            throw new IllegalArgumentException("画布尺寸须在 64 ~ 2048 之间");
        }
        int anchorX = t.getAnchorX() == null ? width / 2 : t.getAnchorX();
        int anchorY = t.getAnchorY() == null ? (int) (height * 0.43) : t.getAnchorY();
        if (anchorX < 0 || anchorX > width || anchorY < 0 || anchorY > height) {
            throw new IllegalArgumentException("锚点须落在画布范围内");
        }
        String background = t.getBackgroundColor() == null || t.getBackgroundColor().isBlank()
                ? null : t.getBackgroundColor().trim();
        if (background != null && !COLOR.matcher(background).matches()) {
            throw new IllegalArgumentException("背景色须为 #RRGGBB 格式");
        }
        t.setCode(code);
        t.setName(t.getName().trim());
        t.setDescription(trimToNull(t.getDescription(), 500));
        t.setCanvasWidth(width);
        t.setCanvasHeight(height);
        t.setAnchorX(anchorX);
        t.setAnchorY(anchorY);
        t.setBackgroundColor(background);
        t.setSortOrder(t.getSortOrder() == null ? 0 : t.getSortOrder());
        return t;
    }

    // ==================== 部件 ====================

    @Override
    public List<PortraitPart> listParts(Long templateId) {
        if (templateId == null) return new ArrayList<>();
        return partMapper.selectList(Wrappers.lambdaQuery(PortraitPart.class)
                .eq(PortraitPart::getTemplateId, templateId)
                .orderByAsc(PortraitPart::getSortOrder).orderByAsc(PortraitPart::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PortraitPart createPart(Long templateId, PortraitPart part) {
        getTemplate(templateId);
        PortraitPart value = normalizePart(part == null ? new PortraitPart() : part, templateId, null);
        value.setTemplateId(templateId);
        partMapper.insert(value);
        return value;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PortraitPart updatePart(Long id, PortraitPart part) {
        PortraitPart existing = partMapper.selectById(id);
        if (existing == null) throw new IllegalArgumentException("形象部件不存在，ID: " + id);
        PortraitPart value = normalizePart(part == null ? new PortraitPart() : part,
                existing.getTemplateId(), id);
        value.setId(id);
        value.setTemplateId(existing.getTemplateId());
        partMapper.updateById(value);
        return partMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePart(Long id) {
        if (partMapper.selectById(id) == null) throw new IllegalArgumentException("形象部件不存在，ID: " + id);
        characterPortraitMapper.update(null, Wrappers.lambdaUpdate(CharacterPortrait.class)
                .eq(CharacterPortrait::getHeadPartId, id).set(CharacterPortrait::getHeadPartId, null));
        characterPortraitMapper.update(null, Wrappers.lambdaUpdate(CharacterPortrait.class)
                .eq(CharacterPortrait::getBodyPartId, id).set(CharacterPortrait::getBodyPartId, null));
        partMapper.deleteById(id);
    }

    // ==================== 通用部件库 ====================

    @Override
    public List<PortraitUniversalPart> listUniversalParts(String library) {
        var query = Wrappers.lambdaQuery(PortraitUniversalPart.class);
        if (library != null && !library.isBlank()) query.eq(PortraitUniversalPart::getLibrary, library.trim());
        return universalPartMapper.selectList(query
                .orderByAsc(PortraitUniversalPart::getZIndex)
                .orderByAsc(PortraitUniversalPart::getSortOrder)
                .orderByAsc(PortraitUniversalPart::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PortraitUniversalPart createUniversalPart(PortraitUniversalPart part) {
        PortraitUniversalPart value = normalizeUniversalPart(part == null ? new PortraitUniversalPart() : part, null);
        universalPartMapper.insert(value);
        return value;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PortraitUniversalPart updateUniversalPart(Long id, PortraitUniversalPart part) {
        PortraitUniversalPart existing = universalPartMapper.selectById(id);
        if (existing == null) throw new IllegalArgumentException("通用部件不存在，ID: " + id);
        PortraitUniversalPart value = normalizeUniversalPart(part == null ? new PortraitUniversalPart() : part, id);
        value.setId(id);
        universalPartMapper.updateById(value);
        return universalPartMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUniversalPart(Long id) {
        if (universalPartMapper.selectById(id) == null) throw new IllegalArgumentException("通用部件不存在，ID: " + id);
        // 清除角色形象中的引用
        characterPortraitMapper.update(null, Wrappers.lambdaUpdate(CharacterPortrait.class)
                .eq(CharacterPortrait::getBackgroundPartId, id).set(CharacterPortrait::getBackgroundPartId, null));
        for (CharacterPortrait cp : characterPortraitMapper.selectList(Wrappers.lambdaQuery(CharacterPortrait.class))) {
            List<Long> ids = parseAccessoryIds(cp.getAccessoryPartIds());
            Map<String, Map<String, Integer>> offsets = parseAccessoryOffsets(cp.getAccessoryOffsets());
            boolean changed = ids.removeIf(x -> x != null && x.equals(id));
            if (offsets.remove(String.valueOf(id)) != null) changed = true;
            if (!changed) continue;
            try {
                characterPortraitMapper.update(null, Wrappers.lambdaUpdate(CharacterPortrait.class)
                        .eq(CharacterPortrait::getId, cp.getId())
                        .set(CharacterPortrait::getAccessoryPartIds, JSON.writeValueAsString(ids))
                        .set(CharacterPortrait::getAccessoryOffsets, JSON.writeValueAsString(offsets)));
            } catch (Exception ignored) { }
        }
        universalPartMapper.deleteById(id);
    }

    private PortraitUniversalPart normalizeUniversalPart(PortraitUniversalPart p, Long excludeId) {
        if (!PortraitUniversalLibrary.isValid(p.getLibrary())) {
            throw new IllegalArgumentException("通用部件库只能是 BACKGROUND 或 ACCESSORY");
        }
        p.setLibrary(p.getLibrary().trim());
        String code = StringUtils.hasText(p.getCode()) ? p.getCode().trim() : "U" + randomCode();
        var query = Wrappers.lambdaQuery(PortraitUniversalPart.class)
                .eq(PortraitUniversalPart::getLibrary, p.getLibrary()).eq(PortraitUniversalPart::getCode, code);
        if (excludeId != null) query.ne(PortraitUniversalPart::getId, excludeId);
        if (universalPartMapper.selectCount(query) > 0) throw new IllegalArgumentException("通用部件代号已存在：" + code);
        if (!StringUtils.hasText(p.getName())) throw new IllegalArgumentException("部件名称不能为空");
        String url = p.getImageUrl() == null ? "" : p.getImageUrl().trim();
        if (!url.startsWith(IMAGE_PREFIX)) throw new IllegalArgumentException("部件图片须先通过形象素材上传");

        int anchorX = p.getAnchorX() == null ? 0 : p.getAnchorX();
        int anchorY = p.getAnchorY() == null ? 0 : p.getAnchorY();
        int offsetX = p.getOffsetX() == null ? 0 : p.getOffsetX();
        int offsetY = p.getOffsetY() == null ? 0 : p.getOffsetY();
        BigDecimal scale = p.getPartScale() == null ? BigDecimal.ONE : p.getPartScale();
        BigDecimal sx = p.getScaleX() == null ? BigDecimal.ONE : p.getScaleX();
        BigDecimal sy = p.getScaleY() == null ? BigDecimal.ONE : p.getScaleY();
        if (anchorX < -4096 || anchorX > 8192 || anchorY < -4096 || anchorY > 8192) {
            throw new IllegalArgumentException("部件锚点超出允许范围");
        }
        if (offsetX < -4096 || offsetX > 4096 || offsetY < -4096 || offsetY > 4096) {
            throw new IllegalArgumentException("部件偏移超出 -4096 ~ 4096");
        }
        if (scale.compareTo(new BigDecimal("0.01")) < 0 || scale.compareTo(new BigDecimal("20")) > 0
                || sx.compareTo(new BigDecimal("0.05")) < 0 || sx.compareTo(new BigDecimal("20")) > 0
                || sy.compareTo(new BigDecimal("0.05")) < 0 || sy.compareTo(new BigDecimal("20")) > 0) {
            throw new IllegalArgumentException("部件缩放/拉伸倍率超出允许范围");
        }
        int zIndex = p.getZIndex() == null ? PortraitUniversalLibrary.defaultZIndex(p.getLibrary()) : p.getZIndex();
        if (zIndex < -1000 || zIndex > 1000) throw new IllegalArgumentException("Z 层须在 -1000 ~ 1000 之间");

        p.setCode(code);
        p.setName(p.getName().trim());
        p.setDescription(trimToNull(p.getDescription(), 500));
        p.setImageUrl(url);
        p.setGender(PortraitGender.normalize(p.getGender()));
        p.setAnchorX(anchorX);
        p.setAnchorY(anchorY);
        p.setOffsetX(offsetX);
        p.setOffsetY(offsetY);
        p.setPartScale(scale);
        p.setScaleX(sx);
        p.setScaleY(sy);
        p.setZIndex(zIndex);
        p.setSortOrder(p.getSortOrder() == null ? 0 : p.getSortOrder());
        p.setEnabled(p.getEnabled() == null || p.getEnabled());
        return p;
    }

    private PortraitPart normalizePart(PortraitPart p, Long templateId, Long excludeId) {
        String code = StringUtils.hasText(p.getCode()) ? p.getCode().trim() : "P" + randomCode();
        var query = Wrappers.lambdaQuery(PortraitPart.class)
                .eq(PortraitPart::getTemplateId, templateId).eq(PortraitPart::getCode, code);
        if (excludeId != null) query.ne(PortraitPart::getId, excludeId);
        if (partMapper.selectCount(query) > 0) throw new IllegalArgumentException("部件代号已存在：" + code);

        if (!PortraitPartType.isValid(p.getPartType())) throw new IllegalArgumentException("部件类型只能是 HEAD 或 BODY");
        if (!StringUtils.hasText(p.getName())) throw new IllegalArgumentException("部件名称不能为空");
        String url = p.getImageUrl() == null ? "" : p.getImageUrl().trim();
        if (!url.startsWith(IMAGE_PREFIX)) throw new IllegalArgumentException("部件图片须先通过形象素材上传");
        int anchorX = p.getAnchorX() == null ? 0 : p.getAnchorX();
        int anchorY = p.getAnchorY() == null ? 0 : p.getAnchorY();
        int offsetX = p.getOffsetX() == null ? 0 : p.getOffsetX();
        int offsetY = p.getOffsetY() == null ? 0 : p.getOffsetY();
        BigDecimal scale = p.getPartScale() == null ? BigDecimal.ONE : p.getPartScale();
        if (anchorX < -2048 || anchorX > 4096 || anchorY < -2048 || anchorY > 4096) {
            throw new IllegalArgumentException("部件锚点超出允许范围");
        }
        if (offsetX < -2048 || offsetX > 2048 || offsetY < -2048 || offsetY > 2048) {
            throw new IllegalArgumentException("部件偏移超出 -2048 ~ 2048");
        }
        if (scale.compareTo(new BigDecimal("0.1")) < 0 || scale.compareTo(new BigDecimal("5")) > 0) {
            throw new IllegalArgumentException("部件缩放须在 0.1 ~ 5 之间");
        }
        BigDecimal sx = p.getScaleX() == null ? BigDecimal.ONE : p.getScaleX();
        BigDecimal sy = p.getScaleY() == null ? BigDecimal.ONE : p.getScaleY();
        if (sx.compareTo(new BigDecimal("0.05")) < 0 || sx.compareTo(new BigDecimal("10")) > 0
                || sy.compareTo(new BigDecimal("0.05")) < 0 || sy.compareTo(new BigDecimal("10")) > 0) {
            throw new IllegalArgumentException("横纵拉伸倍率须在 0.05 ~ 10 之间");
        }
        int zIndex = p.getZIndex() == null
                ? ("HEAD".equals(p.getPartType()) ? 30 : 10) : p.getZIndex();
        if (zIndex < -1000 || zIndex > 1000) throw new IllegalArgumentException("Z 层须在 -1000 ~ 1000 之间");
        p.setCode(code);
        p.setName(p.getName().trim());
        p.setPartType(p.getPartType().trim());
        p.setImageUrl(url);
        p.setGender(PortraitGender.normalize(p.getGender()));
        p.setAnchorX(anchorX);
        p.setAnchorY(anchorY);
        p.setOffsetX(offsetX);
        p.setOffsetY(offsetY);
        p.setPartScale(scale);
        p.setScaleX(sx);
        p.setScaleY(sy);
        p.setZIndex(zIndex);
        p.setSortOrder(p.getSortOrder() == null ? 0 : p.getSortOrder());
        p.setEnabled(p.getEnabled() == null || p.getEnabled());
        return p;
    }

    // ==================== 解析与角色组合 ====================

    @Override
    public PortraitResolveDTO resolve(Long raceId, String gender) {
        PortraitResolveDTO dto = new PortraitResolveDTO();
        dto.setRaceId(raceId);
        dto.setInherited(false);
        dto.setParts(new ArrayList<>());
        dto.setUniversalParts(new ArrayList<>());
        if (raceId == null) return dto;

        Race race = raceMapper.selectById(raceId);
        if (race == null) throw new IllegalArgumentException("种族不存在，ID: " + raceId);
        dto.setRaceName(race.getName());
        dto.setGenderLimit(race.getGenderLimit());

        Long templateId = race.getPortraitTemplateId();
        if (templateId == null && race.getParentId() != null) {
            Race parent = raceMapper.selectById(race.getParentId());
            if (parent != null && parent.getPortraitTemplateId() != null) {
                templateId = parent.getPortraitTemplateId();
                dto.setInherited(true);
            }
        }
        if (templateId == null) return dto;

        PortraitTemplate template = templateMapper.selectById(templateId);
        if (template == null) return dto;
        dto.setTemplateId(templateId);
        dto.setTemplate(template);

        String characterGender = CharacterGender.normalize(gender);
        List<PortraitPart> allowed = new ArrayList<>();
        for (PortraitPart part : listParts(templateId)) {
            if (!Boolean.TRUE.equals(part.getEnabled())) continue;
            if (!PortraitGender.allowed(part.getGender(), race.getGenderLimit(), characterGender)) continue;
            allowed.add(part);
        }
        dto.setParts(allowed);

        List<PortraitUniversalPart> allowedUniversal = new ArrayList<>();
        for (PortraitUniversalPart part : listUniversalParts(null)) {
            if (!Boolean.TRUE.equals(part.getEnabled())) continue;
            if (!PortraitGender.allowed(part.getGender(), race.getGenderLimit(), characterGender)) continue;
            allowedUniversal.add(part);
        }
        dto.setUniversalParts(allowedUniversal);
        return dto;
    }

    @Override
    public CharacterPortrait getCharacterPortrait(Long characterId) {
        return characterPortraitMapper.selectOne(Wrappers.lambdaQuery(CharacterPortrait.class)
                .eq(CharacterPortrait::getCharacterId, characterId).last("LIMIT 1"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CharacterPortrait saveCharacterPortrait(Long characterId, CharacterPortraitRequest request) {
        Character character = characterMapper.selectById(characterId);
        if (character == null) throw new IllegalArgumentException("角色不存在，ID: " + characterId);
        if (request == null || request.getTemplateId() == null) {
            throw new IllegalArgumentException("请选择形象模板");
        }
        PortraitTemplate template = getTemplate(request.getTemplateId());

        if (character.getRaceId() != null) {
            Long bound = resolve(character.getRaceId(), character.getGender()).getTemplateId();
            if (bound != null && !bound.equals(request.getTemplateId())) {
                throw new IllegalArgumentException("该角色必须使用种族绑定的形象模板");
            }
        }
        PortraitResolveDTO resolved = resolve(character.getRaceId(), character.getGender());
        if (request.getHeadPartId() != null) {
            requirePart(request.getHeadPartId(), template.getId(), PortraitPartType.HEAD, resolved);
        }
        if (request.getBodyPartId() != null) {
            requirePart(request.getBodyPartId(), template.getId(), PortraitPartType.BODY, resolved);
        }
        if (request.getBackgroundPartId() != null) {
            requireUniversalPart(request.getBackgroundPartId(), PortraitUniversalLibrary.BACKGROUND, resolved);
        }
        List<Long> accessoryIds = request.getAccessoryPartIds() == null
                ? new ArrayList<>() : new ArrayList<>(request.getAccessoryPartIds());
        if (accessoryIds.size() > 20) throw new IllegalArgumentException("通用配件最多选择 20 项");
        if (accessoryIds.stream().distinct().count() != accessoryIds.size()) {
            throw new IllegalArgumentException("通用配件不可重复选择");
        }
        for (Long accessoryId : accessoryIds) {
            requireUniversalPart(accessoryId, PortraitUniversalLibrary.ACCESSORY, resolved);
        }
        Map<String, Map<String, Integer>> accessoryOffsets = normalizeAccessoryOffsets(
                request.getAccessoryOffsets(), accessoryIds);
        String accessoryJson;
        String offsetJson;
        try {
            accessoryJson = JSON.writeValueAsString(accessoryIds);
            offsetJson = JSON.writeValueAsString(accessoryOffsets);
        } catch (Exception e) { throw new IllegalStateException("配件序列化失败"); }

        CharacterPortrait existing = getCharacterPortrait(characterId);
        if (existing == null) {
            CharacterPortrait created = new CharacterPortrait();
            created.setCharacterId(characterId);
            created.setTemplateId(template.getId());
            created.setHeadPartId(request.getHeadPartId());
            created.setBodyPartId(request.getBodyPartId());
            created.setBackgroundPartId(request.getBackgroundPartId());
            created.setAccessoryPartIds(accessoryJson);
            created.setAccessoryOffsets(offsetJson);
            created.setExtra("{}");
            characterPortraitMapper.insert(created);
            return created;
        }
        characterPortraitMapper.update(null, Wrappers.lambdaUpdate(CharacterPortrait.class)
                .eq(CharacterPortrait::getId, existing.getId())
                .set(CharacterPortrait::getTemplateId, template.getId())
                .set(CharacterPortrait::getHeadPartId, request.getHeadPartId())
                .set(CharacterPortrait::getBodyPartId, request.getBodyPartId())
                .set(CharacterPortrait::getBackgroundPartId, request.getBackgroundPartId())
                .set(CharacterPortrait::getAccessoryPartIds, accessoryJson)
                .set(CharacterPortrait::getAccessoryOffsets, offsetJson));
        return getCharacterPortrait(characterId);
    }

    private void requirePart(Long partId, Long templateId, String type, PortraitResolveDTO resolved) {
        PortraitPart part = partMapper.selectById(partId);
        if (part == null || !templateId.equals(part.getTemplateId())
                || !type.equals(part.getPartType()) || !Boolean.TRUE.equals(part.getEnabled())) {
            throw new IllegalArgumentException("所选部件不存在或不属于当前模板的" + PortraitPartType.label(type));
        }
        boolean allowed = resolved.getParts().stream().anyMatch(p -> p.getId().equals(partId));
        if (!allowed) throw new IllegalArgumentException("所选部件不符合当前种族的性别限制");
    }

    private void requireUniversalPart(Long partId, String library, PortraitResolveDTO resolved) {
        PortraitUniversalPart part = universalPartMapper.selectById(partId);
        if (part == null || !library.equals(part.getLibrary()) || !Boolean.TRUE.equals(part.getEnabled())) {
            throw new IllegalArgumentException("所选通用部件不存在或不属于" + PortraitUniversalLibrary.label(library));
        }
        boolean allowed = resolved.getUniversalParts() != null
                && resolved.getUniversalParts().stream().anyMatch(p -> p.getId().equals(partId));
        if (!allowed) throw new IllegalArgumentException("所选通用部件不符合当前种族的性别限制");
    }

    /** 解析角色已保存的配件 ID 列表，历史脏数据按空列表处理。 */
    private List<Long> parseAccessoryIds(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            List<Long> ids = JSON.readValue(json, new TypeReference<List<Long>>() {});
            return ids == null ? new ArrayList<>() : new ArrayList<>(ids);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** 解析角色级配件位置覆盖，历史脏数据按空对象处理。 */
    private Map<String, Map<String, Integer>> parseAccessoryOffsets(String json) {
        if (json == null || json.isBlank()) return new LinkedHashMap<>();
        try {
            Map<String, Map<String, Integer>> parsed = JSON.readValue(json,
                    new TypeReference<Map<String, Map<String, Integer>>>() {});
            return parsed == null ? new LinkedHashMap<>() : new LinkedHashMap<>(parsed);
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    /** 校验并压缩位置覆盖：只保留非零偏移，且必须对应当前已选配件。 */
    private Map<String, Map<String, Integer>> normalizeAccessoryOffsets(
            Map<Long, PortraitAccessoryOffsetRequest> request, List<Long> accessoryIds) {
        Map<String, Map<String, Integer>> result = new LinkedHashMap<>();
        if (request == null || request.isEmpty()) return result;
        for (Map.Entry<Long, PortraitAccessoryOffsetRequest> entry : request.entrySet()) {
            if (entry.getKey() == null) continue;
            String key = String.valueOf(entry.getKey());
            boolean selected = accessoryIds.stream()
                    .anyMatch(id -> id != null && key.equals(String.valueOf(id)));
            if (!selected) throw new IllegalArgumentException("配件位置只能调整当前已选配件");
            PortraitAccessoryOffsetRequest value = entry.getValue();
            if (value == null) continue;
            int ox = value.getOffsetX() == null ? 0 : value.getOffsetX();
            int oy = value.getOffsetY() == null ? 0 : value.getOffsetY();
            if (ox < -4096 || ox > 4096 || oy < -4096 || oy > 4096) {
                throw new IllegalArgumentException("配件位置偏移超出 -4096 ~ 4096");
            }
            if (ox == 0 && oy == 0) continue;
            Map<String, Integer> xy = new LinkedHashMap<>();
            xy.put("offsetX", ox);
            xy.put("offsetY", oy);
            result.put(key, xy);
        }
        return result;
    }

    // ==================== 素材上传 ====================

    @Override
    public Map<String, Object> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("请选择要上传的图片");
        if (file.getSize() > MAX_UPLOAD) throw new IllegalArgumentException("图片大小不能超过 2MB");
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String lower = original.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".png")) throw new IllegalArgumentException("形象素材仅支持 PNG 透明图片");
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String filename = UUID.randomUUID().toString().replace("-", "") + ".png";
            Path target = dir.resolve(filename).normalize();
            if (!target.startsWith(dir)) throw new IllegalArgumentException("非法的文件路径");
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("filename", filename);
            result.put("url", IMAGE_PREFIX + filename);
            result.put("size", file.getSize());
            return result;
        } catch (IOException e) {
            throw new IllegalStateException("上传形象素材失败：" + e.getMessage());
        }
    }

    private String randomCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private String trimToNull(String value, int max) {
        if (value == null || value.isBlank()) return null;
        String text = value.trim();
        return text.length() > max ? text.substring(0, max) : text;
    }
}
