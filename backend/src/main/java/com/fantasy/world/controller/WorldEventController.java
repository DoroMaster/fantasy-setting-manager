package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.WorldEventRequest;
import com.fantasy.world.entity.WorldEvent;
import com.fantasy.world.service.WorldEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 通用事件 REST 接口。 */
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class WorldEventController {

    private final WorldEventService worldEventService;

    @GetMapping
    public Result<List<WorldEvent>> listEvents() {
        return Result.ok(worldEventService.listEvents());
    }

    @GetMapping("/{id}")
    public Result<WorldEvent> getEvent(@PathVariable Long id) {
        return Result.ok(worldEventService.getEvent(id));
    }

    @PostMapping
    public Result<WorldEvent> createEvent(@RequestBody WorldEventRequest request) {
        return Result.ok(worldEventService.createEvent(request));
    }

    @PutMapping("/{id}")
    public Result<WorldEvent> updateEvent(@PathVariable Long id, @RequestBody WorldEventRequest request) {
        return Result.ok(worldEventService.updateEvent(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteEvent(@PathVariable Long id) {
        worldEventService.deleteEvent(id);
        return Result.ok();
    }
}
