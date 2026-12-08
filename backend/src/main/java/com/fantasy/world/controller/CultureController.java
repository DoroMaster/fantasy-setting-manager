package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.Culture;
import com.fantasy.world.entity.CultureCustom;
import com.fantasy.world.entity.CultureReference;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.service.CultureService;
import com.fantasy.world.service.UnitLibraryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 文化模块 REST 接口（社群意识形态，独立于种族）
 */
@RestController
@RequestMapping("/api/cultures")
@RequiredArgsConstructor
public class CultureController {

    private final CultureService cultureService;
    private final UnitLibraryService unitLibraryService;

    /** 文化列表 */
    @GetMapping
    public Result<List<Culture>> list() {
        return Result.ok(cultureService.listAll());
    }

    /** 文化可用的通用价值轴（含五个尺度） */
    @GetMapping("/axes")
    public Result<List<ValueAxis>> axes() {
        return Result.ok(cultureService.listAvailableAxes());
    }

    /** 文化详情 */
    @GetMapping("/{id}")
    public Result<Culture> get(@PathVariable Long id) {
        return Result.ok(cultureService.getById(id));
    }

    /** 新建文化；带 parentId 时创建亚文化并继承主文化的价值尺度与习俗 */
    @PostMapping
    public Result<Culture> create(@RequestParam(required = false) Long parentId) {
        return Result.ok(parentId == null ? cultureService.create() : cultureService.createSub(parentId));
    }

    /** 更新文化基本信息 */
    @PutMapping("/{id}")
    public Result<Culture> update(@PathVariable Long id, @RequestBody Culture culture) {
        return Result.ok(cultureService.update(id, culture));
    }

    /** 删除文化 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        cultureService.delete(id);
        return Result.ok();
    }

    /** 设置一条价值轴的选择；optionId 为空表示清除 */
    @PutMapping("/{id}/values")
    public Result<Culture> setValue(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long axisId = toLong(body.get("axisId"));
        Long optionId = toLong(body.get("optionId"));
        return Result.ok(cultureService.setValue(id, axisId, optionId));
    }

    /** 重写文化引用的习俗（请求体为习俗库条目 ID 列表） */
    @PutMapping("/{id}/customs")
    public Result<Culture> saveCustoms(@PathVariable Long id, @RequestBody List<Long> customIds) {
        return Result.ok(cultureService.saveCustoms(id, customIds));
    }

    /** 十五种精神特质选项（五项单项 + 十项两两组合） */
    @GetMapping("/ethoses")
    public Result<List<Map<String, Object>>> listEthoses() {
        return Result.ok(cultureService.listEthoses());
    }

    /** 设置文化精神特质；请求体 { "ethos": "HARMONIOUS" }，ethos 为空表示清除 */
    @PutMapping("/{id}/ethos")
    public Result<Culture> saveEthos(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object raw = body == null ? null : body.get("ethos");
        return Result.ok(cultureService.saveEthos(id, raw == null ? null : String.valueOf(raw)));
    }

    /** 全局习俗库列表 */
    @GetMapping("/customs")
    public Result<List<CultureCustom>> listCustoms() {
        return Result.ok(cultureService.listCustoms());
    }

    /** 新增习俗库条目 */
    @PostMapping("/customs")
    public Result<CultureCustom> createCustom(@RequestBody CultureCustom custom) {
        return Result.ok(cultureService.createCustom(custom));
    }

    /** 更新习俗库条目 */
    @PutMapping("/customs/{customId}")
    public Result<CultureCustom> updateCustom(@PathVariable Long customId, @RequestBody CultureCustom custom) {
        return Result.ok(cultureService.updateCustom(customId, custom));
    }

    /** 删除习俗库条目（同时清理所有文化引用） */
    @DeleteMapping("/customs/{customId}")
    public Result<Void> deleteCustom(@PathVariable Long customId) {
        cultureService.deleteCustom(customId);
        return Result.ok();
    }

    /** 该文化解锁的训练操典与制造图纸（文化编辑页维护入口） */
    @GetMapping("/{id}/unlock-content")
    public Result<Map<String, Object>> listUnlockContent(@PathVariable Long id) {
        return Result.ok(unitLibraryService.listCultureContent(id));
    }

    /** 亚文化从主文化复制操典与图纸，复制件解锁需求指向该亚文化 */
    @PostMapping("/{id}/unlock-content/copy")
    public Result<Map<String, Object>> copyUnlockContent(@PathVariable Long id) {
        return Result.ok(unitLibraryService.copyCultureContentFromParent(id));
    }

    /** 重写引用阵营 */
    @PutMapping("/{id}/references")
    public Result<Culture> saveReferences(@PathVariable Long id, @RequestBody List<CultureReference> references) {
        return Result.ok(cultureService.saveReferences(id, references));
    }

    private Long toLong(Object value) {
        return value == null ? null : Long.valueOf(value.toString());
    }
}
