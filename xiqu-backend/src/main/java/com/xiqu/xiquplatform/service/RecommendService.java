package com.xiqu.xiquplatform.service;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 剧目推荐服务
 */
public interface RecommendService {

    /**
     * 个性化推荐剧目（兴趣 + 剧种偏好 + 协同过滤 + 热度），附带每部剧目的推荐理由
     *
     * @param userId  当前用户
     * @param exclude 需要排除的剧目（「换一批」时传入上一批的剧目 ID）
     */
    Map<String, Object> getAiRecommendations(Long userId, Set<Long> exclude);

    /**
     * 获取一组推荐剧目的 AI 总结推荐理由（带缓存）
     */
    Map<String, Object> getRecommendReason(Long userId, List<Long> operaIds);

    /**
     * 保存用户对推荐结果的反馈（like / dislike）
     */
    void saveFeedback(Long userId, Long operaId, String feedbackType, String aiResponse);
}
