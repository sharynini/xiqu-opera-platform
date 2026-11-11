package com.xiqu.xiquplatform.recommend;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 剧目推荐打分器（纯 Java 实现，不依赖 Spring 与数据库，便于单元测试）
 *
 * <p>综合四路信号给每部候选剧目打分，并为每部剧目生成一句可解释的推荐理由：</p>
 * <ol>
 *   <li><b>兴趣标签</b>：剧种在用户选择的兴趣里</li>
 *   <li><b>剧种偏好</b>：用户收藏、点赞、反馈「喜欢」过的剧目里，该剧种占多大比例</li>
 *   <li><b>协同过滤（Item-based CF）</b>：和用户喜欢的剧目经常被同一批用户一起喜欢的剧目
 *       （共现次数用余弦方式归一化，避免热门剧目霸榜）</li>
 *   <li><b>热度</b>：浏览量取对数后归一化，作为冷启动时的兜底</li>
 * </ol>
 * <p>用户反馈「不感兴趣」的剧目直接排除，并对其所在剧种轻微降权；已经收藏或点赞过的剧目不再重复推荐。</p>
 */
public final class RecommendScorer {

    static final double W_INTEREST = 3.0;
    static final double W_CATEGORY_AFFINITY = 2.0;
    static final double W_COLLABORATIVE = 2.5;
    static final double W_POPULARITY = 1.0;
    static final double W_DISLIKE_CATEGORY = 1.5;

    /** 协同过滤得分上限，防止单一信号压过其他信号 */
    private static final double CF_CAP = 1.0;
    /** 协同过滤得分超过该值时，推荐理由优先用「喜欢 X 的戏迷也喜欢」 */
    private static final double CF_REASON_THRESHOLD = 0.2;

    private RecommendScorer() {
    }

    /** 候选剧目 */
    public record Candidate(Long id, String name, String category, int viewCount) {
    }

    /**
     * 当前用户的偏好信号
     *
     * @param interests 兴趣剧种
     * @param positive  喜欢的剧目（收藏 + 点赞 + 反馈喜欢）
     * @param negative  不感兴趣的剧目（反馈不喜欢）
     */
    public record Signals(Set<String> interests, Set<Long> positive, Set<Long> negative) {
    }

    /** 打分结果 */
    public record Scored(Candidate opera, double score, String reason) {
    }

    /**
     * 给候选剧目打分并按得分从高到低排序
     *
     * @param candidates      全部上架剧目
     * @param signals         当前用户的偏好
     * @param otherUsersItems 其他用户各自喜欢的剧目集合（协同过滤数据来源）
     */
    public static List<Scored> rank(List<Candidate> candidates, Signals signals,
                                    Collection<Set<Long>> otherUsersItems) {
        Map<Long, Candidate> byId = new HashMap<>();
        for (Candidate c : candidates) {
            byId.put(c.id(), c);
        }

        // 用户喜欢 / 不喜欢的剧目的剧种分布
        Map<String, Integer> likedCategoryCount = new HashMap<>();
        for (Long id : signals.positive()) {
            Candidate c = byId.get(id);
            if (c != null) likedCategoryCount.merge(c.category(), 1, Integer::sum);
        }
        Map<String, Integer> dislikedCategoryCount = new HashMap<>();
        for (Long id : signals.negative()) {
            Candidate c = byId.get(id);
            if (c != null) dislikedCategoryCount.merge(c.category(), 1, Integer::sum);
        }
        int likedTotal = Math.max(1, likedCategoryCount.values().stream().mapToInt(Integer::intValue).sum());
        int dislikedTotal = Math.max(1, dislikedCategoryCount.values().stream().mapToInt(Integer::intValue).sum());

        // 协同过滤：统计每部剧被多少人喜欢、两两共现次数
        Map<Long, Integer> itemCount = new HashMap<>();
        Map<Long, Map<Long, Integer>> cooccur = new HashMap<>();
        for (Set<Long> items : otherUsersItems) {
            for (Long a : items) {
                itemCount.merge(a, 1, Integer::sum);
                if (!signals.positive().contains(a)) continue;
                // 只需要「用户喜欢的剧 → 其他剧」方向的共现
                for (Long b : items) {
                    if (!a.equals(b)) {
                        cooccur.computeIfAbsent(a, k -> new HashMap<>()).merge(b, 1, Integer::sum);
                    }
                }
            }
        }

        int maxView = 0;
        for (Candidate c : candidates) maxView = Math.max(maxView, c.viewCount());
        double logMaxView = Math.log1p(maxView);

        List<Scored> result = new ArrayList<>();
        for (Candidate c : candidates) {
            if (signals.negative().contains(c.id()) || signals.positive().contains(c.id())) {
                continue;
            }

            boolean interestHit = signals.interests().contains(c.category());
            double affinity = (double) likedCategoryCount.getOrDefault(c.category(), 0) / likedTotal;
            double dislikeShare = (double) dislikedCategoryCount.getOrDefault(c.category(), 0) / dislikedTotal;

            // 协同过滤得分，并记下贡献最大的那部「喜欢的剧」用于生成理由
            double cf = 0;
            Long bestSource = null;
            double bestSourceScore = 0;
            for (Long liked : signals.positive()) {
                int co = cooccur.getOrDefault(liked, Map.of()).getOrDefault(c.id(), 0);
                if (co == 0) continue;
                double sim = co / Math.sqrt((double) itemCount.getOrDefault(liked, 1) * itemCount.getOrDefault(c.id(), 1));
                cf += sim;
                if (sim > bestSourceScore) {
                    bestSourceScore = sim;
                    bestSource = liked;
                }
            }
            cf = Math.min(cf, CF_CAP);

            double popularity = logMaxView > 0 ? Math.log1p(c.viewCount()) / logMaxView : 0;

            double score = (interestHit ? W_INTEREST : 0)
                    + W_CATEGORY_AFFINITY * affinity
                    + W_COLLABORATIVE * cf
                    + W_POPULARITY * popularity
                    - W_DISLIKE_CATEGORY * dislikeShare;

            result.add(new Scored(c, score, buildReason(c, interestHit, affinity, cf, bestSource, byId,
                    signals.positive())));
        }

        result.sort(Comparator.comparingDouble(Scored::score).reversed());
        return result;
    }

    /**
     * 从排好序的结果中挑出最终推荐：在前 poolSize 名里按得分加权随机抽取，
     * 让「换一批」每次结果不同但仍以高分剧目为主；同时限制每个剧种的数量，保证多样性。
     *
     * @param exclude 本次需要排除的剧目（如上一批已展示过的）
     */
    public static List<Scored> pick(List<Scored> ranked, int count, int poolSize, int maxPerCategory,
                                    Set<Long> exclude, Random random) {
        List<Scored> pool = new ArrayList<>();
        for (Scored s : ranked) {
            if (exclude.contains(s.opera().id())) continue;
            pool.add(s);
            if (pool.size() >= poolSize) break;
        }
        // 排除后候选不足时，允许重新推荐上一批的剧目
        if (pool.size() < count) {
            for (Scored s : ranked) {
                if (pool.size() >= poolSize) break;
                if (!pool.contains(s)) pool.add(s);
            }
        }

        double minScore = pool.stream().mapToDouble(Scored::score).min().orElse(0);
        List<Scored> picked = new ArrayList<>();
        Map<String, Integer> perCategory = new HashMap<>();
        Set<Scored> used = new HashSet<>();

        while (picked.size() < count && used.size() < pool.size()) {
            // 权重 = 得分平移到正数后再平方，高分剧目被选中的概率明显更高
            double total = 0;
            for (Scored s : pool) {
                if (!used.contains(s)) total += weight(s, minScore);
            }
            double r = random.nextDouble() * total;
            Scored chosen = null;
            for (Scored s : pool) {
                if (used.contains(s)) continue;
                r -= weight(s, minScore);
                if (r <= 0) {
                    chosen = s;
                    break;
                }
            }
            if (chosen == null) {
                for (Scored s : pool) {
                    if (!used.contains(s)) {
                        chosen = s;
                        break;
                    }
                }
            }
            used.add(chosen);
            int n = perCategory.getOrDefault(chosen.opera().category(), 0);
            if (n >= maxPerCategory) continue;
            perCategory.put(chosen.opera().category(), n + 1);
            picked.add(chosen);
        }

        // 剧种限制导致数量不足时，用剩余高分剧目补齐
        if (picked.size() < count) {
            for (Scored s : pool) {
                if (picked.size() >= count) break;
                if (!picked.contains(s)) picked.add(s);
            }
        }
        picked.sort(Comparator.comparingDouble(Scored::score).reversed());
        return picked;
    }

    private static double weight(Scored s, double minScore) {
        double shifted = s.score() - minScore + 0.5;
        return shifted * shifted;
    }

    private static String buildReason(Candidate c, boolean interestHit, double affinity, double cf, Long bestSource,
                                      Map<Long, Candidate> byId, Set<Long> positive) {
        if (cf >= CF_REASON_THRESHOLD && bestSource != null && byId.containsKey(bestSource)) {
            return "喜欢《" + byId.get(bestSource).name() + "》的戏迷也喜欢";
        }
        if (affinity > 0) {
            for (Long id : positive) {
                Candidate liked = byId.get(id);
                if (liked != null && liked.category().equals(c.category())) {
                    return "和你喜欢的《" + liked.name() + "》同属" + c.category();
                }
            }
        }
        if (interestHit) {
            return "你关注的" + c.category() + "剧目";
        }
        return "近期热门剧目";
    }
}
