package com.xiqu.xiquplatform.rag;

/**
 * 检索结果：命中的知识片段及其相关度得分
 *
 * @param chunk 知识片段
 * @param score 相关度得分（BM25 + 实体加权，越高越相关）
 */
public record RetrievedChunk(KnowledgeChunk chunk, double score) {
}
