package com.xiqu.xiquplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiqu.xiquplatform.entity.Opera;
import com.xiqu.xiquplatform.service.OperaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 剧目控制器
 */
@Tag(name = "剧目", description = "剧目列表、搜索、详情（公开接口，无需登录）")
@RestController
@RequestMapping("/api/opera")
public class OperaController {

    @Autowired
    private OperaService operaService;

    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "剧目分页列表（支持剧种筛选、关键词搜索）")
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getOperaList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "12") Integer size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword) {

        Page<Opera> pageResult = operaService.getOperaPage(page, size, category, keyword);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("list", pageResult.getRecords());
        result.put("operas", pageResult.getRecords());
        result.put("total", pageResult.getTotal());
        result.put("page", pageResult.getCurrent());
        result.put("size", pageResult.getSize());
        result.put("pages", pageResult.getPages());

        return ResponseEntity.ok(result);
    }

    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "热门剧目")
    @GetMapping("/hot")
    public ResponseEntity<Map<String, Object>> getHotOperas(
            @RequestParam(defaultValue = "4") Integer limit) {

        List<Opera> operas = operaService.getHotOperas(limit);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("list", operas);
        result.put("operas", operas);

        return ResponseEntity.ok(result);
    }

    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "搜索剧目")
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchOperas(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "12") Integer size) {

        Page<Opera> pageResult = operaService.getOperaPage(page, size, null, keyword);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("list", pageResult.getRecords());
        result.put("total", pageResult.getTotal());

        return ResponseEntity.ok(result);
    }

    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "按剧种查询剧目")
    @GetMapping("/category/{category}")
    public ResponseEntity<Map<String, Object>> getOperasByCategory(@PathVariable String category) {
        List<Opera> operas = operaService.getOperasByCategory(category);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("list", operas);
        result.put("total", operas.size());

        return ResponseEntity.ok(result);
    }

    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "推荐剧目（通用）")
    @GetMapping("/recommend")
    public ResponseEntity<Map<String, Object>> recommendByCategory(
            @RequestParam String category,
            @RequestParam(required = false) Long excludeId,
            @RequestParam(defaultValue = "6") Integer limit) {

        List<Opera> operas = operaService.getRecommendByCategory(category, excludeId, limit);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("list", operas);
        return ResponseEntity.ok(result);
    }

    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "相关剧目")
    @GetMapping("/{id}/related")
    public ResponseEntity<Map<String, Object>> getRelatedOperas(
            @PathVariable Long id,
            @RequestParam(defaultValue = "4") Integer limit) {

        List<Opera> operas = operaService.getRelatedOperas(id, limit);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("list", operas);

        return ResponseEntity.ok(result);
    }

    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "剧目详情（浏览量 +1）")
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getOperaDetail(@PathVariable Long id) {
        Opera opera = operaService.getOperaDetail(id);

        Map<String, Object> result = new HashMap<>();
        if (opera != null) {
            result.put("success", true);
            result.put("data", opera);
        } else {
            result.put("success", false);
            result.put("message", "剧目不存在");
        }

        return ResponseEntity.ok(result);
    }
}
