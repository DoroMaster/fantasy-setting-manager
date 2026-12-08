package com.fantasy.world.service;

import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.CultureCustom;
import com.fantasy.world.entity.CultureReference;
import com.fantasy.world.entity.ValueAxis;

import java.util.List;
import java.util.Map;

/**
 * 文化模块业务接口：文化档案、价值尺度、习俗制度与引用关系。
 */
public interface CultureService {

    /** 文化列表（含引用数量） */
    List<Culture> listAll();

    /** 文化详情（含价值选择、习俗、引用与可选轴） */
    Culture getById(Long id);

    /** 新建主文化，立即落库并返回真实 ID */
    Culture create();

    /** 新建亚文化：parentId 为主文化ID，初始继承主文化的价值尺度与习俗 */
    Culture createSub(Long parentId);

    /** 更新文化基本信息 */
    Culture update(Long id, Culture culture);

    /** 删除文化并级联清理子表 */
    void delete(Long id);

    /** 设置某条价值轴的选择；optionId 为空表示清除该轴 */
    Culture setValue(Long id, Long axisId, Long optionId);

    /** 重写文化引用的习俗列表（customIds 为习俗库条目 ID） */
    Culture saveCustoms(Long id, List<Long> customIds);

    /** 十五种精神特质选项（五项单项 + 十项两两组合） */
    List<Map<String, Object>> listEthoses();

    /** 设置文化精神特质；code 为空表示清除 */
    Culture saveEthos(Long id, String code);

    /** 全局习俗库列表 */
    List<CultureCustom> listCustoms();

    /** 新增习俗库条目 */
    CultureCustom createCustom(CultureCustom custom);

    /** 更新习俗库条目 */
    CultureCustom updateCustom(Long id, CultureCustom custom);

    /** 删除习俗库条目（同时清理所有文化对该习俗的引用） */
    void deleteCustom(Long id);

    /** 重写引用阵营列表 */
    Culture saveReferences(Long id, List<CultureReference> references);

    /** 全局可用的通用价值轴（含五个尺度），供管理页与接口使用 */
    List<ValueAxis> listAvailableAxes();

    /** 某文化可用的价值轴：通用轴 + 该文化特有的轴（含五个尺度） */
    List<ValueAxis> listAvailableAxesForCulture(Long cultureId);
}
