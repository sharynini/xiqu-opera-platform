package com.xiqu.xiquplatform.service;

import com.xiqu.xiquplatform.dto.AiChatRequest.HistoryMessage;
import com.xiqu.xiquplatform.rag.AiAnswer;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

public interface AIService {

    /**
     * 同步问答：一次性返回完整回复（单轮、不检索知识库，供推荐理由生成等内部场景使用）
     */
    String chat(String userMessage);

    /**
     * 知识库问答（RAG + 多轮对话）：先从剧目知识库检索相关资料，再结合对话历史生成回答
     *
     * @param userMessage 当前问题
     * @param history     之前的对话记录
     * @return 回答正文与引用来源
     */
    AiAnswer chatWithKnowledge(String userMessage, List<HistoryMessage> history);

    /**
     * 知识库问答的流式版本：先推送一条 event=sources 的引用来源，再逐步推送回答片段
     *
     * @param userMessage 当前问题
     * @param history     之前的对话记录
     * @param emitter     SSE 发射器
     */
    void chatStreamWithKnowledge(String userMessage, List<HistoryMessage> history, SseEmitter emitter);
}
