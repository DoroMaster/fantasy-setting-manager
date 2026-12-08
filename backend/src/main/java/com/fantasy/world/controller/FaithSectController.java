package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.FaithSect;
import com.fantasy.world.entity.FaithSectRelation;
import com.fantasy.world.entity.ValueAxis;
import com.fantasy.world.service.FaithSectRelationService;
import com.fantasy.world.service.FaithSectService;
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
import java.util.Objects;

/** 信仰派系 REST 接口：派系基础设定、派系组织与价值观 */
@RestController
@RequestMapping("/api/faith-sects")
@RequiredArgsConstructor
public class FaithSectController {

    private final FaithSectService faithSectService;
    private final FaithSectRelationService faithSectRelationService;

    /** 全部派系（含所属信仰名称与派系组织数量） */
    @GetMapping
    public Result<List<FaithSect>> list() {
        return Result.ok(faithSectService.listAll());
    }

    /** 某信仰下的派系 */
    @GetMapping("/by-faith/{faithId}")
    public Result<List<FaithSect>> byFaith(@PathVariable Long faithId) {
        return Result.ok(faithSectService.listByFaith(faithId));
    }

    /** 派系详情（含派系组织、价值观选择与可用轴） */
    @GetMapping("/{id}")
    public Result<FaithSect> get(@PathVariable Long id) {
        return Result.ok(faithSectService.getById(id));
    }

    /** 在指定信仰下创建派系；sourceSectId 为空时复制其第一个派系 */
    @PostMapping("/faiths/{faithId}")
    public Result<FaithSect> create(@PathVariable Long faithId,
                                    @RequestParam(required = false) Long sourceSectId) {
        return Result.ok(faithSectService.create(faithId, sourceSectId));
    }

    /** 更新派系基础设定 */
    @PutMapping("/{id}")
    public Result<FaithSect> update(@PathVariable Long id, @RequestBody FaithSect sect) {
        return Result.ok(faithSectService.update(id, sect));
    }

    /** 删除派系并清理引用 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        faithSectService.delete(id);
        return Result.ok();
    }

    /** 设置 / 取消正统派系；body: { orthodox: true/false } */
    @PutMapping("/{id}/orthodox")
    public Result<FaithSect> setOrthodox(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object value = body == null ? null : body.get("orthodox");
        boolean orthodox = Boolean.TRUE.equals(value)
                || "true".equalsIgnoreCase(String.valueOf(value));
        return Result.ok(faithSectService.setOrthodox(id, orthodox));
    }

    /** 重写派系引用的派系组织（ID 列表） */
    @PutMapping("/{id}/doctrines")
    public Result<FaithSect> saveDoctrines(@PathVariable Long id, @RequestBody List<Long> doctrineIds) {
        return Result.ok(faithSectService.saveDoctrines(id, doctrineIds));
    }

    /** 重写派系认可的经典（可从全局经典库任意选择，整体替换） */
    @PutMapping("/{id}/classics")
    public Result<FaithSect> saveClassics(@PathVariable Long id, @RequestBody List<Long> classicIds) {
        return Result.ok(faithSectService.saveClassics(id, classicIds));
    }

    /** 将派系认可经典重置为所属信仰当前的经典清单 */
    @PostMapping("/{id}/classics/reset")
    public Result<FaithSect> resetClassics(@PathVariable Long id) {
        return Result.ok(faithSectService.resetClassics(id));
    }

    /** 重写派系美德与罪恶；body: { virtueTraitIds: [], viceTraitIds: [] } */
    @PutMapping("/{id}/traits")
    public Result<FaithSect> saveTraits(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return Result.ok(faithSectService.saveTraits(id,
                toLongList(body == null ? null : body.get("virtueTraitIds")),
                toLongList(body == null ? null : body.get("viceTraitIds"))));
    }

    /** 派系可用轴（通用 + 所属信仰特有） */
    @GetMapping("/{id}/axes")
    public Result<List<ValueAxis>> axes(@PathVariable Long id) {
        return Result.ok(faithSectService.listAvailableAxes(id));
    }

    /** 设置派系在一条轴上的选择 */
    @PutMapping("/{id}/values")
    public Result<FaithSect> setValue(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long axisId = toLong(body.get("axisId"));
        Long optionId = toLong(body.get("optionId"));
        return Result.ok(faithSectService.setValue(id, axisId, optionId));
    }

    /** 派系关系列表（含分歧度明细、外交态度与异端标记） */
    @GetMapping("/{id}/relations")
    public Result<List<FaithSectRelation>> relations(@PathVariable Long id) {
        return Result.ok(faithSectRelationService.listForSect(id));
    }

    /** 新建或更新与目标派系的关系；body: { targetSectId, attitude, note } */
    @PutMapping("/{id}/relations")
    public Result<FaithSectRelation> saveRelation(@PathVariable Long id,
                                                  @RequestBody Map<String, Object> body) {
        Long targetSectId = toLong(body.get("targetSectId"));
        Object attitude = body.get("attitude");
        Object note = body.get("note");
        return Result.ok(faithSectRelationService.save(id, targetSectId,
                attitude == null ? null : attitude.toString(),
                note == null ? null : note.toString()));
    }

    /** 删除与目标派系的关系 */
    @DeleteMapping("/{id}/relations/{targetSectId}")
    public Result<Void> deleteRelation(@PathVariable Long id, @PathVariable Long targetSectId) {
        faithSectRelationService.delete(id, targetSectId);
        return Result.ok();
    }

    /** 全量重算分歧度（经典库或价值观库整体调整后可手动触发） */
    @PostMapping("/relations/recalculate")
    public Result<Void> recalculateRelations() {
        faithSectRelationService.recalculateAll();
        return Result.ok();
    }

    private Long toLong(Object value) {
        return value == null ? null : Long.valueOf(value.toString());
    }

    private List<Long> toLongList(Object value) {
        if (!(value instanceof List<?> list)) return new java.util.ArrayList<>();
        return list.stream().filter(Objects::nonNull).map(v -> Long.valueOf(v.toString()))
                .collect(java.util.stream.Collectors.toList());
    }
}
