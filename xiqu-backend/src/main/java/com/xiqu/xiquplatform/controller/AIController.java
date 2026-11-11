package com.xiqu.xiquplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiqu.xiquplatform.dto.AiChatRequest;
import com.xiqu.xiquplatform.rag.AiAnswer;
import com.xiqu.xiquplatform.service.AIService;
import com.xiqu.xiquplatform.service.StatService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Tag(name = "AI 问答", description = "基于 RAG 的戏曲知识问答，支持多轮对话与引用来源")
@RestController
@RequestMapping("/api/ai")
public class AIController {

    @Autowired
    private AIService aiService;

    @Autowired
    private StatService statService;

    /**
     * 流式请求线程池（AI 流式读取为阻塞 IO，需脱离请求线程执行）
     */
    private final ExecutorService streamExecutor = Executors.newCachedThreadPool();

    /**
     * 同步问答（一次性返回），同样走知识库检索与多轮对话
     */
    @Operation(summary = "知识库问答（一次性返回，含引用来源）")
    @PostMapping(value = "/chat", produces = "application/json;charset=UTF-8")
    public Map<String, Object> chat(@Valid @RequestBody AiChatRequest request) {
        AiAnswer answer = aiService.chatWithKnowledge(request.getMessage().trim(), request.getHistory());

        // 记录 AI 问答次数（需 ai_chat_log 表）
        try {
            statService.recordAiChat();
        } catch (Exception ignored) {
        }

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("reply", answer.reply());
        response.put("data", answer.reply());
        response.put("sources", answer.sources());
        return response;
    }

    /**
     * 流式问答（SSE 推送）：先推送 event=sources 的引用来源，再逐段推送回答
     */
    @Operation(summary = "知识库问答（SSE 流式输出，先推送 sources 事件）")
    @PostMapping(value = "/stream", produces = "text/event-stream;charset=UTF-8")
    public SseEmitter stream(@Valid @RequestBody AiChatRequest request) {
        SseEmitter emitter = new SseEmitter(120_000L);
        streamExecutor.execute(() -> aiService.chatStreamWithKnowledge(request.getMessage().trim(), request.getHistory(), emitter));

        try {
            statService.recordAiChat();
        } catch (Exception ignored) {
        }

        return emitter;
    }
}
