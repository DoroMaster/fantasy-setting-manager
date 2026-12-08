package com.fantasy.world.controller;

import com.fantasy.world.common.Era;
import com.fantasy.world.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 时代目录接口：下发五个时代的定义与门槛，供前端统一展示，避免前端硬编码。
 */
@RestController
@RequestMapping("/api/eras")
public class EraController {

    /** 五个时代（含名称、说明、门槛、顺序） */
    @GetMapping
    public Result<List<Map<String, Object>>> list() {
        return Result.ok(Era.options());
    }
}
