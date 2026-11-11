package com.xiqu.xiquplatform.rag;

import java.util.List;

/**
 * 知识库问答的完整结果
 *
 * @param reply   AI 回答正文
 * @param sources 回答引用的资料来源（可能为空）
 */
public record AiAnswer(String reply, List<SourceRef> sources) {
}
