package com.xiqu.xiquplatform.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xiqu.xiquplatform.dto.AiChatRequest.HistoryMessage;
import com.xiqu.xiquplatform.rag.AiAnswer;
import com.xiqu.xiquplatform.rag.KnowledgeChunk;
import com.xiqu.xiquplatform.rag.OperaKnowledgeBase;
import com.xiqu.xiquplatform.rag.RetrievedChunk;
import com.xiqu.xiquplatform.rag.SourceRef;
import com.xiqu.xiquplatform.service.AIService;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.entity.EntityBuilder;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DeepSeek AI 服务
 *
 * <p>知识库问答（RAG）流程：</p>
 * <ol>
 *   <li>用当前问题检索剧目知识库；检索不到时（常见于「她后来怎么样了」这类追问），
 *       拼接上一轮用户问题再检索一次</li>
 *   <li>把命中的片段编号后作为【参考资料】放进提示词，要求模型优先依据资料作答并用 [1][2] 标注出处</li>
 *   <li>附带最近几轮对话历史，实现多轮追问</li>
 *   <li>把引用来源返回前端，用户可点击跳转到对应剧目</li>
 * </ol>
 *
 * 安全约定：日志中不记录 API Key 与完整请求/响应内容
 */
@Service
public class AIServiceImpl implements AIService {

    private static final Logger log = LoggerFactory.getLogger(AIServiceImpl.class);

    private static final String SYSTEM_PROMPT =
            "你是一位专业的中国戏曲文化助手，精通京剧、昆曲、越剧、黄梅戏、豫剧、川剧等各剧种的历史、"
                    + "剧目、唱腔、行当与表演艺术知识。请用通俗亲切的语言回答用户关于戏曲的问题，"
                    + "回答控制在 300 字以内。若问题与戏曲文化无关，请礼貌地将话题引导回戏曲。";

    /** 知识库问答的额外规则 */
    private static final String RAG_RULES =
            "\n\n回答规则：\n"
                    + "1. 用户消息中会附带【参考资料】，来自本站剧目库。涉及具体剧目的剧情、人物、唱词时，必须优先依据参考资料回答，"
                    + "并在相关句子末尾用 [1]、[2] 这样的编号标注引用了哪条资料。\n"
                    + "2. 参考资料没有覆盖的内容，可以用你的戏曲常识补充，但要明确说明「以下为一般性介绍，本站剧目资料暂未收录」。\n"
                    + "3. 不要编造剧情、人物关系或唱词；不确定时如实说明。\n"
                    + "4. 结合对话历史理解用户的追问（如「他」「这出戏」「后来呢」指代的对象）。\n"
                    + "5. 回答控制在 400 字以内，不要在回答中重复罗列参考资料原文。";

    /** 每次最多检索的知识片段数 */
    private static final int TOP_K = 5;
    /** 最多携带的历史消息条数（约 3 轮对话） */
    private static final int MAX_HISTORY_MESSAGES = 6;
    /** 每条历史消息最多保留的字数 */
    private static final int MAX_HISTORY_CHARS = 600;

    @Value("${deepseek.api-url}")
    private String apiUrl;

    @Value("${deepseek.api-key}")
    private String apiKey;

    @Value("${deepseek.model:deepseek-chat}")
    private String model;

    @Autowired
    @Qualifier("aiHttpClient")
    private CloseableHttpClient httpClient;

    @Autowired
    private OperaKnowledgeBase knowledgeBase;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ======================== 单轮问答（内部使用） ========================

    @Override
    public String chat(String userMessage) {
        if (!isConfigured()) {
            return "AI 服务暂未配置，请联系管理员开通";
        }
        if (!StringUtils.hasText(userMessage)) {
            return "请输入您的问题";
        }
        try {
            log.info("AI 同步问答 - prompt=[{}] len={}", truncate(userMessage, 80), userMessage.length());
            ArrayNode messages = objectMapper.createArrayNode();
            messages.add(message("system", SYSTEM_PROMPT));
            messages.add(message("user", userMessage.trim()));
            return requestCompletion(messages);
        } catch (Exception e) {
            log.error("AI 服务调用失败: {}", e.getMessage());
            return "AI 服务暂时不可用，请稍后重试";
        }
    }

    // ======================== 知识库问答（RAG + 多轮） ========================

    @Override
    public AiAnswer chatWithKnowledge(String userMessage, List<HistoryMessage> history) {
        if (!isConfigured()) {
            return new AiAnswer("AI 服务暂未配置，请联系管理员开通", Collections.emptyList());
        }
        List<HistoryMessage> safeHistory = sanitizeHistory(history);
        List<RetrievedChunk> hits = retrieve(userMessage, safeHistory);
        try {
            String reply = requestCompletion(buildRagMessages(userMessage, safeHistory, hits));
            return new AiAnswer(reply, toSources(hits));
        } catch (Exception e) {
            log.error("AI 知识库问答失败: {}", e.getMessage());
            return new AiAnswer("AI 服务暂时不可用，请稍后重试", Collections.emptyList());
        }
    }

    @Override
    public void chatStreamWithKnowledge(String userMessage, List<HistoryMessage> history, SseEmitter emitter) {
        if (!isConfigured()) {
            sendAndComplete(emitter, "AI 服务暂未配置，请联系管理员开通");
            return;
        }

        try {
            List<HistoryMessage> safeHistory = sanitizeHistory(history);
            List<RetrievedChunk> hits = retrieve(userMessage, safeHistory);

            // 先推送引用来源，前端收到后挂在本条回答下方
            List<SourceRef> sources = toSources(hits);
            if (!sources.isEmpty()) {
                emitter.send(SseEmitter.event().name("sources").data(objectMapper.writeValueAsString(sources)));
            }

            HttpPost httpPost = buildRequest(buildRagMessages(userMessage, safeHistory, hits), true);
            try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                if (response.getCode() != 200) {
                    log.error("DeepSeek 流式接口返回非 200 状态: {}", response.getCode());
                    sendAndComplete(emitter, "AI 服务暂时不可用，请稍后重试");
                    return;
                }

                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                        response.getEntity().getContent(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.startsWith("data:")) {
                            continue;
                        }
                        String data = line.substring(5).trim();
                        if ("[DONE]".equals(data)) {
                            break;
                        }
                        String content = extractDeltaContent(data);
                        if (content != null && !content.isEmpty()) {
                            emitter.send(SseEmitter.event().data(content));
                        }
                    }
                }
                emitter.complete();
            }
        } catch (Exception e) {
            log.error("AI 流式调用失败: {}", e.getMessage());
            try {
                emitter.send(SseEmitter.event().data("\n[服务中断，请重试]"));
                emitter.complete();
            } catch (Exception ignored) {
                emitter.completeWithError(e);
            }
        }
    }

    /**
     * 检索知识库；当前问题检索不到时，拼接上一轮用户问题再检索一次（处理指代型追问）
     */
    private List<RetrievedChunk> retrieve(String userMessage, List<HistoryMessage> history) {
        List<RetrievedChunk> hits = knowledgeBase.search(userMessage, TOP_K);
        if (hits.isEmpty()) {
            String lastUserQuestion = null;
            for (int i = history.size() - 1; i >= 0; i--) {
                if ("user".equals(history.get(i).getRole())) {
                    lastUserQuestion = history.get(i).getContent();
                    break;
                }
            }
            if (lastUserQuestion != null) {
                hits = knowledgeBase.search(lastUserQuestion + " " + userMessage, TOP_K);
            }
        }
        log.info("RAG 检索 - query=[{}] hits={}", truncate(userMessage, 40),
                hits.stream()
                        .map(h -> h.chunk().operaName() + "·" + h.chunk().section() + String.format("(%.1f)", h.score()))
                        .collect(Collectors.joining(", ")));
        return hits;
    }

    /**
     * 组装发送给模型的消息：system 规则 + 对话历史 + 附带参考资料的当前问题
     */
    private ArrayNode buildRagMessages(String userMessage, List<HistoryMessage> history, List<RetrievedChunk> hits) {
        ArrayNode messages = objectMapper.createArrayNode();
        messages.add(message("system", SYSTEM_PROMPT + RAG_RULES));
        for (HistoryMessage h : history) {
            messages.add(message(h.getRole(), h.getContent()));
        }

        StringBuilder content = new StringBuilder("【参考资料】\n");
        if (hits.isEmpty()) {
            content.append("本站剧目资料中没有检索到与该问题相关的内容。\n");
        } else {
            for (int i = 0; i < hits.size(); i++) {
                KnowledgeChunk c = hits.get(i).chunk();
                content.append('[').append(i + 1).append("]《").append(c.operaName()).append("》· ")
                        .append(c.section()).append("：").append(c.text()).append('\n');
            }
        }
        content.append("\n【用户问题】\n").append(userMessage.trim());
        messages.add(message("user", content.toString()));
        return messages;
    }

    /**
     * 清洗对话历史：只保留 user/assistant 角色、去掉空消息和错误提示，取最近几条并截断
     */
    private List<HistoryMessage> sanitizeHistory(List<HistoryMessage> history) {
        if (history == null || history.isEmpty()) {
            return Collections.emptyList();
        }
        List<HistoryMessage> cleaned = new ArrayList<>();
        for (HistoryMessage h : history) {
            if (h == null || !StringUtils.hasText(h.getContent())) {
                continue;
            }
            if (!"user".equals(h.getRole()) && !"assistant".equals(h.getRole())) {
                continue;
            }
            String text = h.getContent().replace("[服务中断，请重试]", "").trim();
            if (text.isEmpty()) {
                continue;
            }
            HistoryMessage copy = new HistoryMessage();
            copy.setRole(h.getRole());
            copy.setContent(text.length() > MAX_HISTORY_CHARS ? text.substring(0, MAX_HISTORY_CHARS) + "…" : text);
            cleaned.add(copy);
        }
        int from = Math.max(0, cleaned.size() - MAX_HISTORY_MESSAGES);
        return new ArrayList<>(cleaned.subList(from, cleaned.size()));
    }

    private List<SourceRef> toSources(List<RetrievedChunk> hits) {
        List<SourceRef> sources = new ArrayList<>();
        for (int i = 0; i < hits.size(); i++) {
            KnowledgeChunk c = hits.get(i).chunk();
            sources.add(new SourceRef(i + 1, c.operaId(), c.operaName(), c.section()));
        }
        return sources;
    }

    // ======================== DeepSeek 接口调用 ========================

    /**
     * 非流式调用，返回完整回答
     */
    private String requestCompletion(ArrayNode messages) throws Exception {
        HttpPost httpPost = buildRequest(messages, false);
        try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
            int statusCode = response.getCode();
            String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);

            if (statusCode != 200) {
                log.warn("DeepSeek API 返回非 200 状态: {}", statusCode);
                return "AI 服务暂时不可用，请稍后重试";
            }

            JsonNode jsonNode = objectMapper.readTree(responseBody);
            if (jsonNode.has("choices") && !jsonNode.path("choices").isEmpty()) {
                String reply = jsonNode.path("choices").get(0).path("message").path("content").asText();
                log.info("AI 问答 - reply=[{}] len={}", truncate(reply, 80), reply.length());
                return reply;
            }
            log.warn("DeepSeek API 响应格式异常");
            return "AI 服务响应异常，请稍后重试";
        }
    }

    /**
     * 构建 DeepSeek Chat Completions 请求
     */
    private HttpPost buildRequest(ArrayNode messages, boolean stream) throws Exception {
        HttpPost httpPost = new HttpPost(apiUrl + "/v1/chat/completions");
        httpPost.setHeader("Content-Type", "application/json; charset=UTF-8");
        httpPost.setHeader("Authorization", "Bearer " + apiKey);
        httpPost.setHeader("Accept", "application/json");

        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("model", model);
        // 知识库问答需要忠于资料，温度调低一些，减少自由发挥
        requestBody.put("temperature", 0.5);
        if (stream) {
            requestBody.put("stream", true);
        }
        requestBody.set("messages", messages);

        httpPost.setEntity(EntityBuilder.create()
                .setText(objectMapper.writeValueAsString(requestBody))
                .setContentType(ContentType.APPLICATION_JSON)
                .build());
        return httpPost;
    }

    private ObjectNode message(String role, String content) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("role", role);
        node.put("content", content);
        return node;
    }

    /**
     * 从 SSE 数据帧中提取增量文本
     */
    private String extractDeltaContent(String data) {
        try {
            JsonNode node = objectMapper.readTree(data);
            JsonNode choices = node.path("choices");
            if (choices.isEmpty()) {
                return null;
            }
            return choices.get(0).path("delta").path("content").asText(null);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isConfigured() {
        return StringUtils.hasText(apiKey) && !apiKey.startsWith("你的");
    }

    private void sendAndComplete(SseEmitter emitter, String message) {
        try {
            emitter.send(SseEmitter.event().data(message));
            emitter.complete();
        } catch (Exception e) {
            emitter.completeWithError(e);
        }
    }

    /**
     * 日志脱敏用：截断到指定长度，避免长 prompt/response 刷屏日志
     */
    private static String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen) + "...";
    }
}
