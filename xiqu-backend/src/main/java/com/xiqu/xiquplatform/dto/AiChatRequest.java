package com.xiqu.xiquplatform.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * AI 问答请求
 */
public class AiChatRequest {

    @NotBlank(message = "问题不能为空")
    @Size(max = 2000, message = "问题长度不能超过 2000 个字符")
    private String message;

    /**
     * 之前的对话记录（按时间顺序），用于支持多轮追问。
     * 服务端只会取最近几轮，并对每条内容截断，防止请求过大。
     */
    @Valid
    @Size(max = 20, message = "对话历史过长，请开启新对话")
    private List<HistoryMessage> history = new ArrayList<>();

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<HistoryMessage> getHistory() {
        return history;
    }

    public void setHistory(List<HistoryMessage> history) {
        this.history = history == null ? new ArrayList<>() : history;
    }

    /**
     * 一条历史消息
     */
    public static class HistoryMessage {

        /** user 或 assistant，其他值会被服务端忽略 */
        private String role;

        @Size(max = 4000, message = "单条历史消息过长")
        private String content;

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}
