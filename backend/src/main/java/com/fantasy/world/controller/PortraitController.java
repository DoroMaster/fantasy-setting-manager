package com.fantasy.world.controller;

import com.fantasy.world.common.Result;
import com.fantasy.world.dto.CharacterPortraitRequest;
import com.fantasy.world.dto.PortraitResolveDTO;
import com.fantasy.world.entity.CharacterPortrait;
import com.fantasy.world.entity.PortraitPart;
import com.fantasy.world.entity.PortraitTemplate;
import com.fantasy.world.entity.PortraitUniversalPart;
import com.fantasy.world.service.PortraitService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** 角色形象模块 REST 接口：模板/部件管理、素材上传、角色组合。 */
@RestController
@RequestMapping("/api/portrait")
@RequiredArgsConstructor
public class PortraitController {

    private static final Pattern FILENAME = Pattern.compile("^[0-9a-f]{32}\\.png$");

    private final PortraitService portraitService;

    @Value("${portrait.upload-dir:./uploads/portrait}")
    private String uploadDir;

    @GetMapping("/templates")
    public Result<List<PortraitTemplate>> listTemplates() {
        return Result.ok(portraitService.listTemplates());
    }

    @GetMapping("/templates/{id}")
    public Result<PortraitTemplate> getTemplate(@PathVariable Long id) {
        return Result.ok(portraitService.getTemplate(id));
    }

    @PostMapping("/templates")
    public Result<PortraitTemplate> createTemplate(@RequestBody PortraitTemplate template) {
        return Result.ok(portraitService.createTemplate(template));
    }

    @PutMapping("/templates/{id}")
    public Result<PortraitTemplate> updateTemplate(@PathVariable Long id, @RequestBody PortraitTemplate template) {
        return Result.ok(portraitService.updateTemplate(id, template));
    }

    @DeleteMapping("/templates/{id}")
    public Result<Void> deleteTemplate(@PathVariable Long id) {
        portraitService.deleteTemplate(id);
        return Result.ok();
    }

    @GetMapping("/templates/{id}/parts")
    public Result<List<PortraitPart>> listParts(@PathVariable Long id) {
        return Result.ok(portraitService.listParts(id));
    }

    @PostMapping("/templates/{id}/parts")
    public Result<PortraitPart> createPart(@PathVariable Long id, @RequestBody PortraitPart part) {
        return Result.ok(portraitService.createPart(id, part));
    }

    @PutMapping("/parts/{id}")
    public Result<PortraitPart> updatePart(@PathVariable Long id, @RequestBody PortraitPart part) {
        return Result.ok(portraitService.updatePart(id, part));
    }

    @DeleteMapping("/parts/{id}")
    public Result<Void> deletePart(@PathVariable Long id) {
        portraitService.deletePart(id);
        return Result.ok();
    }

    /** 通用部件库（跨模板共享），不传 library 则返回全部 */
    @GetMapping("/universal")
    public Result<List<PortraitUniversalPart>> listUniversalParts(@RequestParam(required = false) String library) {
        return Result.ok(portraitService.listUniversalParts(library));
    }

    @PostMapping("/universal")
    public Result<PortraitUniversalPart> createUniversalPart(@RequestBody PortraitUniversalPart part) {
        return Result.ok(portraitService.createUniversalPart(part));
    }

    @PutMapping("/universal/{id}")
    public Result<PortraitUniversalPart> updateUniversalPart(@PathVariable Long id,
                                                             @RequestBody PortraitUniversalPart part) {
        return Result.ok(portraitService.updateUniversalPart(id, part));
    }

    @DeleteMapping("/universal/{id}")
    public Result<Void> deleteUniversalPart(@PathVariable Long id) {
        portraitService.deleteUniversalPart(id);
        return Result.ok();
    }

    /** 角色编辑页一次拉取：种族绑定模板（含亚种继承）+ 按性别过滤后的部件 */
    @GetMapping("/resolve")
    public Result<PortraitResolveDTO> resolve(@RequestParam(required = false) Long raceId,
                                              @RequestParam(required = false) String gender) {
        return Result.ok(portraitService.resolve(raceId, gender));
    }

    @GetMapping("/characters/{characterId}")
    public Result<CharacterPortrait> getCharacterPortrait(@PathVariable Long characterId) {
        return Result.ok(portraitService.getCharacterPortrait(characterId));
    }

    @PutMapping("/characters/{characterId}")
    public Result<CharacterPortrait> saveCharacterPortrait(@PathVariable Long characterId,
                                                           @RequestBody CharacterPortraitRequest request) {
        return Result.ok(portraitService.saveCharacterPortrait(characterId, request));
    }

    /** PNG 素材上传，返回相对 URL（前端经 /api 代理访问） */
    @PostMapping("/files")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(portraitService.upload(file));
    }

    @GetMapping("/files/{filename}")
    public ResponseEntity<byte[]> file(@PathVariable String filename) throws IOException {
        if (!FILENAME.matcher(filename).matches()) return ResponseEntity.notFound().build();
        Path path = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(filename);
        if (!Files.exists(path) || !Files.isRegularFile(path)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CACHE_CONTROL, CacheControl.maxAge(30, TimeUnit.DAYS).getHeaderValue())
                .body(Files.readAllBytes(path));
    }
}
