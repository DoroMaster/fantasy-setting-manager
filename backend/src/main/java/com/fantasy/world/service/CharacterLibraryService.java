package com.fantasy.world.service;

import com.fantasy.world.entity.CharacterAmbition;
import com.fantasy.world.entity.CharacterCareer;
import com.fantasy.world.entity.CharacterIdentity;
import com.fantasy.world.entity.CharacterLegend;
import com.fantasy.world.entity.CharacterPerk;
import com.fantasy.world.entity.CharacterSkillNode;
import com.fantasy.world.entity.CharacterTrait;

import java.util.List;

/** 角色模块六个全局库与两类技能树的统一服务。 */
public interface CharacterLibraryService {

    List<CharacterIdentity> listIdentities();
    CharacterIdentity getIdentity(Long id);
    CharacterIdentity createIdentity(CharacterIdentity row);
    CharacterIdentity updateIdentity(Long id, CharacterIdentity row);
    void deleteIdentity(Long id);

    List<CharacterTrait> listTraits();
    CharacterTrait getTrait(Long id);
    CharacterTrait createTrait(CharacterTrait row);
    CharacterTrait updateTrait(Long id, CharacterTrait row);
    void deleteTrait(Long id);

    List<CharacterCareer> listCareers();
    CharacterCareer getCareer(Long id);
    CharacterCareer createCareer(CharacterCareer row);
    CharacterCareer updateCareer(Long id, CharacterCareer row);
    void deleteCareer(Long id);

    List<CharacterLegend> listLegends();
    CharacterLegend getLegend(Long id);
    CharacterLegend createLegend(CharacterLegend row);
    CharacterLegend updateLegend(Long id, CharacterLegend row);
    void deleteLegend(Long id);

    List<CharacterPerk> listPerks();
    CharacterPerk getPerk(Long id);
    CharacterPerk createPerk(CharacterPerk row);
    CharacterPerk updatePerk(Long id, CharacterPerk row);
    void deletePerk(Long id);

    List<CharacterAmbition> listAmbitions();
    CharacterAmbition getAmbition(Long id);
    CharacterAmbition createAmbition(CharacterAmbition row);
    CharacterAmbition updateAmbition(Long id, CharacterAmbition row);
    void deleteAmbition(Long id);

    List<CharacterSkillNode> listSkillNodes(String ownerType, Long ownerId);
    CharacterSkillNode getSkillNode(Long id);
    CharacterSkillNode createSkillNode(CharacterSkillNode row);
    CharacterSkillNode updateSkillNode(Long id, CharacterSkillNode row);
    void deleteSkillNode(Long id);
}
