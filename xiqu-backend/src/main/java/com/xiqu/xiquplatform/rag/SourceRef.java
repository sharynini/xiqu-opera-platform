package com.xiqu.xiquplatform.rag;

/**
 * 回答引用的资料来源（返回给前端展示，可点击跳转剧目详情）
 *
 * @param index     引用编号，与回答中的 [1][2] 标注对应
 * @param operaId   剧目 ID
 * @param operaName 剧目名称
 * @param section   片段类型
 */
public record SourceRef(int index, Long operaId, String operaName, String section) {
}
