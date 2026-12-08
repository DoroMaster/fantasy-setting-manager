package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.entity.GlobalConfig;
import com.fantasy.world.entity.GlobalConfigHistory;
import com.fantasy.world.service.GlobalConfigService;
import lombok.RequiredArgsConstructor;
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

/** 全局配置接口。 */
@RestController
@RequestMapping("/api/global-configs")
@RequiredArgsConstructor
public class GlobalConfigController {

    private final GlobalConfigService service;

    @GetMapping
    public Result<List<GlobalConfig>> list() {
        return Result.ok(service.list());
    }

    @GetMapping("/effective")
    public Result<Map<String, Object>> effective() {
        return Result.ok(service.effective());
    }

    @GetMapping("/history")
    public Result<List<GlobalConfigHistory>> history(@RequestParam String code) {
        return Result.ok(service.history(code));
    }

    @GetMapping("/{code}")
    public Result<GlobalConfig> get(@PathVariable String code) {
        return Result.ok(service.get(code));
    }

    @PutMapping("/{code}")
    public Result<GlobalConfig> update(@PathVariable String code, @RequestBody Map<String, Object> body) {
        return Result.ok(service.update(code, body.get("value"), (String) body.get("reason")));
    }

    @PostMapping("/{code}/reset")
    public Result<GlobalConfig> reset(@PathVariable String code) {
        return Result.ok(service.reset(code));
    }
}
