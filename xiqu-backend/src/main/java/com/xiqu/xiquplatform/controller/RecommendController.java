package com.xiqu.xiquplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiqu.xiquplatform.service.RecommendService;
import com.xiqu.xiquplatform.service.impl.RecommendServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 剧目推荐控制器
 */
@Tag(name = "个性化推荐", description = "混合推荐、AI 推荐理由与推荐反馈")
@RestController
@RequestMapping("/api/recommend")
public class RecommendController {

    /** 一次最多接收的剧目 ID 数，防止参数过长 */
    private static final int MAX_IDS = 30;

    @Autowired
    private RecommendService recommendService;

    /**
     * 个性化推荐
     *
     * @param exclude 可选，逗号分隔的剧目 ID，「换一批」时传入上一批结果
     */
    @Operation(summary = "个性化推荐 6 部剧目（含每部推荐理由）")
    @GetMapping("/ai")
    public ResponseEntity<Map<String, Object>> getAiRecommendations(
            @RequestAttribute("userId") Long userId,
            @RequestParam(value = "exclude", required = false) String exclude) {
        Set<Long> excludeIds = new LinkedHashSet<>(parseIds(exclude));
        return ResponseEntity.ok(recommendService.getAiRecommendations(userId, excludeIds));
    }

    /**
     * 获取一组推荐剧目的 AI 推荐理由（首页先展示模板理由，再异步调用本接口替换）
     *
     * @param ids 逗号分隔的剧目 ID
     */
    @Operation(summary = "获取 AI 推荐理由（带缓存）")
    @GetMapping("/reason")
    public ResponseEntity<Map<String, Object>> getRecommendReason(
            @RequestAttribute("userId") Long userId,
            @RequestParam("ids") String ids) {
        return ResponseEntity.ok(recommendService.getRecommendReason(userId, parseIds(ids)));
    }

    /**
     * 保存推荐反馈：feedbackType 为 like（喜欢）或 dislike（不感兴趣），会影响后续推荐
     */
    @Operation(summary = "提交推荐反馈（like / dislike）")
    @PostMapping("/feedback")
    public ResponseEntity<Map<String, Object>> saveFeedback(
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, Object> request) {

        Object operaIdObj = request.get("operaId");
        Long operaId;
        try {
            operaId = operaIdObj == null ? null : Long.valueOf(operaIdObj.toString());
        } catch (NumberFormatException e) {
            operaId = null;
        }
        String feedbackType = (String) request.get("feedbackType");
        String aiResponse = (String) request.get("aiResponse");

        boolean validType = RecommendServiceImpl.FEEDBACK_LIKE.equals(feedbackType)
                || RecommendServiceImpl.FEEDBACK_DISLIKE.equals(feedbackType);
        if (operaId == null || !validType) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "参数不完整");
            return ResponseEntity.badRequest().body(error);
        }
        if (aiResponse != null && aiResponse.length() > 1000) {
            aiResponse = aiResponse.substring(0, 1000);
        }

        recommendService.saveFeedback(userId, operaId, feedbackType, aiResponse);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", RecommendServiceImpl.FEEDBACK_LIKE.equals(feedbackType)
                ? "感谢反馈，我们会继续推荐类似剧目" : "已记录，以后会少推荐这类剧目");
        return ResponseEntity.ok(result);
    }

    private static List<Long> parseIds(String raw) {
        List<Long> ids = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return ids;
        }
        for (String part : raw.split(",")) {
            if (ids.size() >= MAX_IDS) break;
            try {
                ids.add(Long.parseLong(part.trim()));
            } catch (NumberFormatException ignored) {
                // 忽略非法 ID
            }
        }
        return ids;
    }
}
