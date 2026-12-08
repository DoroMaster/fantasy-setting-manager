package com.fantasy.world.service;

import com.fantasy.world.dto.CharacterPortraitRequest;
import com.fantasy.world.dto.PortraitResolveDTO;
import com.fantasy.world.entity.CharacterPortrait;
import com.fantasy.world.entity.PortraitPart;
import com.fantasy.world.entity.PortraitTemplate;
import com.fantasy.world.entity.PortraitUniversalPart;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** 角色形象模板、部件与角色组合的业务接口。 */
public interface PortraitService {

    List<PortraitTemplate> listTemplates();

    PortraitTemplate getTemplate(Long id);

    PortraitTemplate createTemplate(PortraitTemplate template);

    PortraitTemplate updateTemplate(Long id, PortraitTemplate template);

    void deleteTemplate(Long id);

    List<PortraitPart> listParts(Long templateId);

    PortraitPart createPart(Long templateId, PortraitPart part);

    PortraitPart updatePart(Long id, PortraitPart part);

    void deletePart(Long id);

    List<PortraitUniversalPart> listUniversalParts(String library);

    PortraitUniversalPart createUniversalPart(PortraitUniversalPart part);

    PortraitUniversalPart updateUniversalPart(Long id, PortraitUniversalPart part);

    void deleteUniversalPart(Long id);

    /** 按种族（含亚种继承）与角色性别解析可用模板与部件 */
    PortraitResolveDTO resolve(Long raceId, String gender);

    CharacterPortrait getCharacterPortrait(Long characterId);

    CharacterPortrait saveCharacterPortrait(Long characterId, CharacterPortraitRequest request);

    Map<String, Object> upload(MultipartFile file);
}
