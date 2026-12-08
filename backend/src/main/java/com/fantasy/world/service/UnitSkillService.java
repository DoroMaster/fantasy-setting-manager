package com.fantasy.world.service;

import com.fantasy.world.entity.UnitSkill;

import java.util.List;

/** 单位技能全局库：CRUD、引用校验、名称同步与删除清理 */
public interface UnitSkillService {

    List<UnitSkill> list();

    UnitSkill get(Long id);

    UnitSkill create(UnitSkill skill);

    UnitSkill update(Long id, UnitSkill skill);

    void delete(Long id);

    /** 校验 JSON 数组中的技能 ID 均存在，供操典 / 图纸 / 单位保存时复用 */
    void validateSkillIds(String json);

    /** 按技能 ID 数组解析出名称 JSON 数组；空白输入返回 null 表示不改写既有 skills */
    String resolveNamesJson(String json);
}
