package com.xiqu.xiquplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.xiqu.xiquplatform.entity.Opera;
import com.xiqu.xiquplatform.entity.RecommendFeedback;
import com.xiqu.xiquplatform.entity.UserFavorite;
import com.xiqu.xiquplatform.entity.UserLike;
import com.xiqu.xiquplatform.mapper.OperaMapper;
import com.xiqu.xiquplatform.mapper.RecommendFeedbackMapper;
import com.xiqu.xiquplatform.mapper.UserFavoriteMapper;
import com.xiqu.xiquplatform.mapper.UserInterestMapper;
import com.xiqu.xiquplatform.mapper.UserLikeMapper;
import com.xiqu.xiquplatform.recommend.RecommendScorer;
import com.xiqu.xiquplatform.recommend.RecommendScorer.Candidate;
import com.xiqu.xiquplatform.recommend.RecommendScorer.Scored;
import com.xiqu.xiquplatform.recommend.RecommendScorer.Signals;
import com.xiqu.xiquplatform.service.AIService;
import com.xiqu.xiquplatform.service.RecommendService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 剧目推荐服务实现
 *
 * <p>推荐流程：</p>
 * <ol>
 *   <li>收集用户信号：兴趣标签、收藏、点赞、对推荐的「喜欢 / 不感兴趣」反馈</li>
 *   <li>由 {@link RecommendScorer} 综合兴趣、剧种偏好、协同过滤和热度打分，并给出每部剧的推荐理由</li>
 *   <li>在高分剧目中加权随机抽取 6 部，限制同剧种数量，「换一批」时排除上一批</li>
 *   <li>AI 总结性推荐理由改为单独接口异步获取，并按「兴趣 + 剧目组合」缓存，首页不再等待 AI</li>
 * </ol>
 */
@Service
public class RecommendServiceImpl implements RecommendService {

    private static final Logger log = LoggerFactory.getLogger(RecommendServiceImpl.class);

    private static final int RECOMMEND_COUNT = 6;
    /** 在得分最高的多少部剧目里抽取 */
    private static final int POOL_SIZE = 18;
    /** 同一剧种最多推荐几部 */
    private static final int MAX_PER_CATEGORY = 3;

    public static final String FEEDBACK_LIKE = "like";
    public static final String FEEDBACK_DISLIKE = "dislike";

    @Autowired
    private UserInterestMapper userInterestMapper;

    @Autowired
    private OperaMapper operaMapper;

    @Autowired
    private RecommendFeedbackMapper recommendFeedbackMapper;

    @Autowired
    private UserFavoriteMapper userFavoriteMapper;

    @Autowired
    private UserLikeMapper userLikeMapper;

    @Autowired
    private AIService aiService;

    /** AI 推荐理由缓存：同样的兴趣 + 同样的剧目组合，6 小时内直接复用，不重复调用 AI */
    private final Cache<String, String> reasonCache = Caffeine.newBuilder()
            .expireAfterWrite(6, TimeUnit.HOURS)
            .maximumSize(2000)
            .build();

    private final Random random = new Random();

    @Override
    public Map<String, Object> getAiRecommendations(Long userId, Set<Long> exclude) {
        List<String> interests = nullSafe(userInterestMapper.selectByUserId(userId));
        Set<Long> positive = loadPositive(userId);
        Set<Long> negative = loadNegative(userId);
        negative.removeAll(positive);

        Map<String, Object> result = new HashMap<>();
        if (interests.isEmpty() && positive.isEmpty()) {
            result.put("success", false);
            result.put("message", "请先选择兴趣标签");
            return result;
        }

        List<Opera> operas = operaMapper.selectList(new LambdaQueryWrapper<Opera>().eq(Opera::getStatus, 1));
        Map<Long, Opera> operaById = new HashMap<>();
        List<Candidate> candidates = new ArrayList<>();
        for (Opera o : operas) {
            operaById.put(o.getId(), o);
            candidates.add(new Candidate(o.getId(), o.getName(), o.getCategory(),
                    o.getViewCount() == null ? 0 : o.getViewCount()));
        }

        List<Scored> ranked = RecommendScorer.rank(candidates,
                new Signals(new HashSet<>(interests), positive, negative),
                loadOtherUsersItems(userId));
        List<Scored> picked = RecommendScorer.pick(ranked, RECOMMEND_COUNT, POOL_SIZE, MAX_PER_CATEGORY,
                exclude == null ? Set.of() : exclude, random);

        List<Opera> recommended = new ArrayList<>();
        Map<String, String> reasons = new LinkedHashMap<>();
        for (Scored s : picked) {
            recommended.add(operaById.get(s.opera().id()));
            reasons.put(String.valueOf(s.opera().id()), s.reason());
        }
        log.info("推荐 - userId={} 正反馈={} 负反馈={} 结果={}", userId, positive.size(), negative.size(),
                picked.stream().map(s -> s.opera().name() + String.format("(%.2f)", s.score()))
                        .collect(Collectors.joining(", ")));

        String cached = reasonCache.getIfPresent(reasonKey(interests, recommended));
        result.put("success", true);
        result.put("operas", recommended);
        result.put("reasons", reasons);
        result.put("reason", cached != null ? cached : templateReason(interests, recommended));
        // 前端看到 reasonPending=true 时，再调用 /api/recommend/reason 获取 AI 生成的理由
        result.put("reasonPending", cached == null);
        return result;
    }

    @Override
    public Map<String, Object> getRecommendReason(Long userId, List<Long> operaIds) {
        List<String> interests = nullSafe(userInterestMapper.selectByUserId(userId));
        List<Opera> operas = operaIds == null || operaIds.isEmpty()
                ? List.of()
                : operaMapper.selectBatchIds(operaIds);

        String key = reasonKey(interests, operas);
        String reason = reasonCache.getIfPresent(key);
        if (reason == null) {
            reason = generateAiReason(interests, operas);
            if (reason != null) {
                reasonCache.put(key, reason);
            } else {
                reason = templateReason(interests, operas);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("reason", reason);
        return result;
    }

    @Override
    public void saveFeedback(Long userId, Long operaId, String feedbackType, String aiResponse) {
        RecommendFeedback feedback = new RecommendFeedback();
        feedback.setUserId(userId);
        feedback.setOperaId(operaId);
        feedback.setFeedbackType(feedbackType);
        feedback.setAiResponse(aiResponse);
        feedback.setCreatedAt(LocalDateTime.now());
        recommendFeedbackMapper.insert(feedback);
    }

    // ======================== 用户信号 ========================

    /** 正向信号：收藏 + 点赞 + 推荐反馈「喜欢」 */
    private Set<Long> loadPositive(Long userId) {
        Set<Long> ids = new HashSet<>();
        for (UserFavorite f : userFavoriteMapper.selectList(
                new LambdaQueryWrapper<UserFavorite>().eq(UserFavorite::getUserId, userId))) {
            ids.add(f.getOperaId());
        }
        for (UserLike l : userLikeMapper.selectList(new LambdaQueryWrapper<UserLike>()
                .eq(UserLike::getUserId, userId).eq(UserLike::getTargetType, "opera"))) {
            ids.add(l.getTargetId());
        }
        for (RecommendFeedback f : recommendFeedbackMapper.selectList(new LambdaQueryWrapper<RecommendFeedback>()
                .eq(RecommendFeedback::getUserId, userId).eq(RecommendFeedback::getFeedbackType, FEEDBACK_LIKE))) {
            if (f.getOperaId() != null) ids.add(f.getOperaId());
        }
        return ids;
    }

    /** 负向信号：推荐反馈「不感兴趣」 */
    private Set<Long> loadNegative(Long userId) {
        Set<Long> ids = new HashSet<>();
        for (RecommendFeedback f : recommendFeedbackMapper.selectList(new LambdaQueryWrapper<RecommendFeedback>()
                .eq(RecommendFeedback::getUserId, userId).eq(RecommendFeedback::getFeedbackType, FEEDBACK_DISLIKE))) {
            if (f.getOperaId() != null) ids.add(f.getOperaId());
        }
        return ids;
    }

    /**
     * 其他用户各自喜欢的剧目（收藏 + 点赞），作为协同过滤的数据来源。
     * 当前数据量在千条级别，实时查询即可；用户量增大后应改为定时任务离线计算共现矩阵。
     */
    private Collection<Set<Long>> loadOtherUsersItems(Long userId) {
        Map<Long, Set<Long>> byUser = new HashMap<>();
        for (UserFavorite f : userFavoriteMapper.selectList(
                new LambdaQueryWrapper<UserFavorite>().ne(UserFavorite::getUserId, userId))) {
            byUser.computeIfAbsent(f.getUserId(), k -> new HashSet<>()).add(f.getOperaId());
        }
        for (UserLike l : userLikeMapper.selectList(new LambdaQueryWrapper<UserLike>()
                .ne(UserLike::getUserId, userId).eq(UserLike::getTargetType, "opera"))) {
            byUser.computeIfAbsent(l.getUserId(), k -> new HashSet<>()).add(l.getTargetId());
        }
        return byUser.values();
    }

    // ======================== 推荐理由 ========================

    private String reasonKey(List<String> interests, List<Opera> operas) {
        return new TreeSet<>(interests) + "|" + operas.stream()
                .map(o -> String.valueOf(o.getId())).sorted().collect(Collectors.joining(","));
    }

    private String templateReason(List<String> interests, List<Opera> operas) {
        String operaNames = operas.stream().map(Opera::getName).limit(3).collect(Collectors.joining("、"));
        if (interests.isEmpty()) {
            return "根据你收藏和喜欢的剧目，为你精选了 " + operaNames + " 等作品，希望你喜欢。";
        }
        return String.format("根据你感兴趣的 %s，结合你的收藏与喜好，为你精选了 %s 等剧目，希望你喜欢。",
                String.join("、", interests), operaNames);
    }

    /**
     * 调用 AI 生成推荐理由；AI 未配置或调用失败时返回 null（由调用方回退到模板，且不缓存失败结果）
     */
    private String generateAiReason(List<String> interests, List<Opera> operas) {
        if (operas.isEmpty()) {
            return null;
        }
        try {
            String prompt = String.format(
                    "用户感兴趣的剧种是：%s。为他推荐的剧目有：%s。请用一两句话说明推荐理由，语气亲切，不超过80字。",
                    interests.isEmpty() ? "暂未设置" : String.join("、", interests),
                    operas.stream().map(o -> o.getName() + "(" + o.getCategory() + ")").collect(Collectors.joining("、"))
            );
            String aiReason = aiService.chat(prompt);
            if (StringUtils.hasText(aiReason) && !aiReason.startsWith("AI 服务") && !aiReason.startsWith("API 错误")) {
                return aiReason.trim();
            }
        } catch (Exception e) {
            log.warn("AI 推荐理由生成失败: {}", e.getMessage());
        }
        return null;
    }

    private static List<String> nullSafe(List<String> list) {
        return list == null ? new ArrayList<>() : list;
    }
}
