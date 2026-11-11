package com.xiqu.xiquplatform.rag;

/**
 * 知识片段：RAG 检索的最小单位。
 * 一部剧目会被切分为「基本信息」「剧情第 N 段」「经典唱词」等多个片段，
 * 切得越细，检索时越能精准命中与问题相关的那一段内容。
 *
 * @param operaId   所属剧目 ID（前端据此跳转到剧目详情页）
 * @param operaName 剧目名称
 * @param category  剧种
 * @param section   片段类型，如「基本信息」「剧情第2段」「经典唱词」
 * @param text      片段正文
 */
public record KnowledgeChunk(Long operaId, String operaName, String category, String section, String text) {
}
