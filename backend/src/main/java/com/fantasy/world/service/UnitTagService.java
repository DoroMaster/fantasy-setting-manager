package com.fantasy.world.service;

import com.fantasy.world.entity.UnitTag;

import java.util.List;

/** 单位标签全局库：标签 CRUD、引用校验与删除清理 */
public interface UnitTagService {

    List<UnitTag> list();

    UnitTag get(Long id);

    UnitTag create(UnitTag tag);

    UnitTag update(Long id, UnitTag tag);

    void delete(Long id);

    /** 校验 JSON 数组中的标签 ID 均存在，供操典 / 图纸 / 单位保存时复用 */
    void validateTagIds(String json);
}
