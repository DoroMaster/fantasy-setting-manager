package com.fantasy.world.service;

import com.fantasy.world.entity.Character;
import com.fantasy.world.entity.ValueAxis;

import java.util.List;
import java.util.Map;

/** 角色列表业务：位阶、职业/传奇技能树、理念特技槽位、价值观选择与五项社会理念汇总。 */
public interface CharacterService {

    List<Character> list();
    Character get(Long id);
    Character create(Character character);
    Character update(Long id, Character character);
    void delete(Long id);

    /** 角色可选的价值观轴：通用轴 + 所属文化特有轴 + 所属信仰特有轴 */
    List<ValueAxis> listValueAxes(Long id);

    /** 保存角色的价值观选择与个人信条 */
    Character updateValues(Long id, Map<String, Object> selections, String beliefs);
}
