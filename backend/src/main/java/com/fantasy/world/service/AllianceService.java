package com.fantasy.world.service;

import com.fantasy.world.dto.AllianceCohesionRuleRequest;
import com.fantasy.world.dto.AlliancePurposeLevelEffect;
import com.fantasy.world.dto.AllianceRequest;
import com.fantasy.world.entity.Alliance;
import com.fantasy.world.entity.AllianceCohesionFactor;
import com.fantasy.world.entity.AllianceCohesionItem;
import com.fantasy.world.entity.AllianceIdeology;
import com.fantasy.world.entity.AllianceIdeologySelection;
import com.fantasy.world.entity.AlliancePurpose;
import com.fantasy.world.entity.AlliancePurposeCohesionModifier;
import com.fantasy.world.entity.AllianceRule;
import com.fantasy.world.entity.AllianceValueSelection;
import com.fantasy.world.entity.ValueAxis;

import java.util.List;
import java.util.Map;

/** 阵营联盟业务接口 */
public interface AllianceService {

    /** 一次性取得目的、团结度条目、原则库与联盟列表 */
    Map<String, Object> bootstrap();

    List<Alliance> listAll();

    Alliance getById(Long id);

    Alliance create(AllianceRequest request);

    Alliance update(Long id, AllianceRequest request);

    void delete(Long id);

    /** 阵营被删除时清理其发起 / 加入的联盟 */
    void deleteByFaction(Long factionId);

    Alliance addMember(Long id, Long factionId);

    Alliance removeMember(Long id, Long factionId);

    /** 重算全部联盟的团结度与等级 */
    List<Alliance> recalculateAll();

    /** 某阵营加入的联盟 ID 列表 */
    List<Long> joinedAllianceIds(Long factionId);

    /** 某阵营从所有联盟获得的五项社会理念加成：毁灭 / 融合 / 秩序 / 理性 / 自然 */
    int[] ideologyBonus(Long factionId);

    /** 联盟目的库 CRUD；修改代号会级联更新联盟与原则限制中的引用 */
    List<AlliancePurpose> listPurposes();

    AlliancePurpose createPurpose(AlliancePurpose input);

    AlliancePurpose updatePurpose(Long id, AlliancePurpose input);

    void deletePurpose(Long id);

    /** 设置某联盟目的对六项非自定义团结度条目的百分比影响（全量替换） */
    List<AlliancePurposeCohesionModifier> savePurposeModifiers(Long purposeId, Map<String, Integer> modifiers);

    /** 设置某联盟目的 1~5 级产生的五项社会理念加成（全量替换） */
    List<AlliancePurposeLevelEffect> savePurposeLevelEffects(
            Long purposeId, List<AlliancePurposeLevelEffect> effects);

    /** 设置某非自定义团结度条目的基础值与特有计算规则，并立即重算全部联盟 */
    AllianceCohesionItem saveCohesionItemRule(Long itemId, AllianceCohesionRuleRequest request);

    List<AllianceIdeology> listIdeologies();

    AllianceIdeology createIdeology(AllianceIdeology input);

    AllianceIdeology updateIdeology(Long id, AllianceIdeology input);

    void deleteIdeology(Long id);

    Alliance setIdeologySelections(Long id, List<AllianceIdeologySelection> selections);

    /** 联盟可选的价值观轴（通用 + 已采用目的的特有轴，含五档尺度） */
    List<ValueAxis> listValueAxes(Long id);

    /** 整表保存联盟价值观，一条轴仅保留一档选择 */
    Alliance saveValueSelections(Long id, List<AllianceValueSelection> selections);

    AllianceCohesionFactor createFactor(Long id, AllianceCohesionFactor input);

    AllianceCohesionFactor updateFactor(Long id, Long factorId, AllianceCohesionFactor input);

    void deleteFactor(Long id, Long factorId);

    AllianceRule createRule(Long id, AllianceRule input);

    AllianceRule updateRule(Long id, Long ruleId, AllianceRule input);

    void deleteRule(Long id, Long ruleId);
}
