package com.xiqu.xiquplatform.recommend;

import com.xiqu.xiquplatform.recommend.RecommendScorer.Candidate;
import com.xiqu.xiquplatform.recommend.RecommendScorer.Scored;
import com.xiqu.xiquplatform.recommend.RecommendScorer.Signals;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 推荐打分器单元测试（纯 Java，不启动 Spring，不连数据库）
 */
class RecommendScorerTest {

    private static final List<Candidate> OPERAS = List.of(
            new Candidate(1L, "霸王别姬", "京剧", 500),
            new Candidate(2L, "贵妃醉酒", "京剧", 300),
            new Candidate(3L, "锁麟囊", "京剧", 100),
            new Candidate(4L, "牡丹亭", "昆曲", 400),
            new Candidate(5L, "长生殿", "昆曲", 50),
            new Candidate(6L, "红楼梦", "越剧", 800),
            new Candidate(7L, "天仙配", "黄梅戏", 200)
    );

    private static Signals signals(Set<String> interests, Set<Long> positive, Set<Long> negative) {
        return new Signals(interests, positive, negative);
    }

    private static Map<Long, Scored> byId(List<Scored> ranked) {
        Map<Long, Scored> map = new HashMap<>();
        for (Scored s : ranked) map.put(s.opera().id(), s);
        return map;
    }

    @Test
    void interestCategoryRanksFirst() {
        List<Scored> ranked = RecommendScorer.rank(OPERAS, signals(Set.of("昆曲"), Set.of(), Set.of()), List.of());
        assertEquals("昆曲", ranked.get(0).opera().category());
        assertEquals("你关注的昆曲剧目", ranked.get(0).reason());
    }

    @Test
    void likedAndDislikedOperasAreNotRecommended() {
        List<Scored> ranked = RecommendScorer.rank(OPERAS, signals(Set.of("京剧"), Set.of(1L), Set.of(2L)), List.of());
        Map<Long, Scored> map = byId(ranked);
        assertFalse(map.containsKey(1L), "已喜欢的剧目不再推荐");
        assertFalse(map.containsKey(2L), "不感兴趣的剧目被排除");
    }

    @Test
    void collaborativeFilteringBoostsCoLikedOpera() {
        // 其他用户普遍同时喜欢《牡丹亭》和《天仙配》
        List<Set<Long>> others = List.of(Set.of(4L, 7L), Set.of(4L, 7L), Set.of(4L, 7L, 6L));
        List<Scored> ranked = RecommendScorer.rank(OPERAS, signals(Set.of(), Set.of(4L), Set.of()), others);
        Map<Long, Scored> map = byId(ranked);
        assertTrue(map.get(7L).score() > map.get(6L).score(), "共现更多的《天仙配》应高于更热门的《红楼梦》");
        assertEquals("喜欢《牡丹亭》的戏迷也喜欢", map.get(7L).reason());
    }

    @Test
    void dislikedCategoryIsPenalized() {
        Map<Long, Scored> neutral = byId(RecommendScorer.rank(OPERAS, signals(Set.of(), Set.of(), Set.of()), List.of()));
        Map<Long, Scored> disliked = byId(RecommendScorer.rank(OPERAS, signals(Set.of(), Set.of(), Set.of(1L)), List.of()));
        assertTrue(disliked.get(2L).score() < neutral.get(2L).score());
    }

    @Test
    void pickRespectsCountExcludeAndCategoryLimit() {
        List<Scored> ranked = RecommendScorer.rank(OPERAS, signals(Set.of("京剧"), Set.of(), Set.of()), List.of());
        List<Scored> picked = RecommendScorer.pick(ranked, 4, 10, 2, Set.of(6L), new Random(42));
        assertEquals(4, picked.size());
        assertTrue(picked.stream().noneMatch(s -> s.opera().id() == 6L));
        assertTrue(picked.stream().filter(s -> s.opera().category().equals("京剧")).count() <= 2);
    }
}
