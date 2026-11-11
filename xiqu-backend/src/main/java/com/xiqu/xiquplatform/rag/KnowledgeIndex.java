package com.xiqu.xiquplatform.rag;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 戏曲知识库的倒排检索索引（纯 Java 实现，不依赖 Spring，便于单元测试）
 *
 * <p>检索算法：BM25 + 实体加权。</p>
 * <ul>
 *   <li><b>分词</b>：中文按「字二元组（bigram）」切分，例如「霸王别姬」→ 霸王 / 王别 / 别姬。
 *       无需引入分词词典，对剧名、人名这类专有名词召回效果稳定。</li>
 *   <li><b>BM25</b>：经典的关键词相关度算法，综合考虑词频、逆文档频率（越少见的词权重越高）和片段长度。</li>
 *   <li><b>实体加权</b>：问题中直接出现剧名或剧中人物名时，给该剧目的所有片段额外加分，
 *       保证「《牡丹亭》讲了什么」这类问题一定优先命中《牡丹亭》。</li>
 * </ul>
 *
 * <p>选择关键词检索而不是向量检索的原因：DeepSeek 不提供 Embedding 接口，
 * 而剧目规模在百部量级时，BM25 的效果和可解释性都足够好，也不需要额外部署向量数据库。</p>
 */
public class KnowledgeIndex {

    /** BM25 参数：词频饱和度 */
    private static final double K1 = 1.2;
    /** BM25 参数：片段长度归一化强度 */
    private static final double B = 0.75;

    /** 问题中出现剧名时的加分 */
    static final double NAME_BOOST = 4.0;
    /** 问题中出现剧中人物名时的加分 */
    static final double CHARACTER_BOOST = 2.5;
    /** 问题中出现剧种名时的加分 */
    static final double CATEGORY_BOOST = 0.8;

    /** 同一部剧目最多返回的片段数，避免结果被一部剧占满 */
    private static final int MAX_CHUNKS_PER_OPERA = 3;

    /** 相对阈值：得分低于最高分的这个比例时视为弱相关，丢弃，减少无关资料干扰回答 */
    private static final double RELATIVE_CUTOFF = 0.5;

    /** 泛称不能代表某一部剧，不参与人物实体加权 */
    private static final Set<String> GENERIC_CHARACTER_NAMES = Set.of(
            "公主", "皇帝", "皇后", "太后", "丫鬟", "书生", "小姐", "员外", "夫人", "老夫人",
            "驸马", "元帅", "和尚", "店主", "太监", "丞相", "知县"
    );

    /**
     * 问句中常见但对检索没有帮助的词，检索前从问题里剔除（替换为空格以断开二元组）。
     * 按长度从长到短排列，保证「为什么」先于「什么」被处理。
     */
    private static final List<String> QUERY_STOP_PHRASES = List.of(
            "介绍一下", "讲一讲", "说一说", "告诉我", "有哪些", "为什么", "怎么样", "是不是",
            "今天", "明天", "昨天", "天气", "现在", "最近",
            "什么", "怎么", "哪些", "哪个", "哪部", "哪出", "请问", "介绍", "讲讲", "说说",
            "是谁", "一下", "可以", "知道", "关于", "一部", "这部", "那部", "这出", "里面", "其中",
            "吗", "呢", "吧", "啊", "的", "了", "是", "和", "与", "在", "有", "我", "你", "他", "她"
    );

    private final List<KnowledgeChunk> chunks;
    private final List<Map<String, Integer>> termFreqs = new ArrayList<>();
    private final int[] docLengths;
    private final Map<String, Integer> docFreq = new HashMap<>();
    private final double avgDocLength;
    /** 剧目 ID → 剧中人物名（用于实体加权） */
    private final Map<Long, List<String>> characterNames;

    /**
     * @param chunks         全部知识片段
     * @param characterNames 剧目 ID → 剧中人物名列表，可为空
     */
    public KnowledgeIndex(List<KnowledgeChunk> chunks, Map<Long, List<String>> characterNames) {
        this.chunks = List.copyOf(chunks);
        this.characterNames = cleanCharacterNames(characterNames);
        this.docLengths = new int[this.chunks.size()];

        long totalLength = 0;
        for (int i = 0; i < this.chunks.size(); i++) {
            KnowledgeChunk c = this.chunks.get(i);
            // 剧名也参与索引，提升「剧名 + 关键词」类问题的命中率
            List<String> tokens = tokenize(c.operaName() + " " + c.text());
            Map<String, Integer> tf = new HashMap<>();
            for (String t : tokens) {
                tf.merge(t, 1, Integer::sum);
            }
            termFreqs.add(tf);
            docLengths[i] = tokens.size();
            totalLength += tokens.size();
            for (String term : tf.keySet()) {
                docFreq.merge(term, 1, Integer::sum);
            }
        }
        this.avgDocLength = this.chunks.isEmpty() ? 1.0 : (double) totalLength / this.chunks.size();
    }

    public int size() {
        return chunks.size();
    }

    /**
     * 检索与问题最相关的知识片段
     *
     * @param query    用户问题
     * @param topK     最多返回的片段数
     * @param minScore 最低得分，低于此分数视为不相关
     * @return 按得分从高到低排列的结果
     */
    public List<RetrievedChunk> search(String query, int topK, double minScore) {
        if (query == null || query.isBlank() || chunks.isEmpty() || topK <= 0) {
            return Collections.emptyList();
        }
        String normalizedQuery = query.toLowerCase();
        Set<String> queryTerms = new LinkedHashSet<>(tokenize(removeStopPhrases(normalizedQuery)));

        // 识别问题中直接提到的剧目与剧种
        Set<Long> mentionedByName = new HashSet<>();
        Set<Long> mentionedByCharacter = new HashSet<>();
        for (KnowledgeChunk c : chunks) {
            if (normalizedQuery.contains(c.operaName().toLowerCase())) {
                mentionedByName.add(c.operaId());
            }
        }
        for (Map.Entry<Long, List<String>> e : characterNames.entrySet()) {
            for (String name : e.getValue()) {
                if (name.length() >= 2 && normalizedQuery.contains(name.toLowerCase())) {
                    mentionedByCharacter.add(e.getKey());
                    break;
                }
            }
        }

        int n = chunks.size();
        List<RetrievedChunk> scored = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            KnowledgeChunk c = chunks.get(i);
            double score = bm25(i, queryTerms, n);

            if (mentionedByName.contains(c.operaId())) {
                score += NAME_BOOST;
            } else if (mentionedByCharacter.contains(c.operaId())) {
                score += CHARACTER_BOOST;
            }
            if (score > 0 && c.category() != null && normalizedQuery.contains(c.category().toLowerCase())) {
                score += CATEGORY_BOOST;
            }
            if (score >= minScore) {
                scored.add(new RetrievedChunk(c, score));
            }
        }

        scored.sort(Comparator.comparingDouble(RetrievedChunk::score).reversed());
        if (!scored.isEmpty()) {
            double cutoff = scored.get(0).score() * RELATIVE_CUTOFF;
            scored.removeIf(r -> r.score() < cutoff);
        }

        // 限制每部剧目的片段数，让结果覆盖更多剧目
        List<RetrievedChunk> result = new ArrayList<>();
        Map<Long, Integer> perOpera = new HashMap<>();
        for (RetrievedChunk r : scored) {
            int count = perOpera.getOrDefault(r.chunk().operaId(), 0);
            if (count >= MAX_CHUNKS_PER_OPERA) {
                continue;
            }
            perOpera.put(r.chunk().operaId(), count + 1);
            result.add(r);
            if (result.size() >= topK) {
                break;
            }
        }
        return result;
    }

    /**
     * 清洗人物名：去掉「公主」这类泛称，以及同时出现在多部剧里的名字（如杨玉环），
     * 这类名字无法指向唯一剧目，交给 BM25 正常打分即可
     */
    private static Map<Long, List<String>> cleanCharacterNames(Map<Long, List<String>> raw) {
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> occurrence = new HashMap<>();
        for (List<String> names : raw.values()) {
            for (String name : new HashSet<>(names)) {
                occurrence.merge(name, 1, Integer::sum);
            }
        }
        Map<Long, List<String>> cleaned = new HashMap<>();
        for (Map.Entry<Long, List<String>> e : raw.entrySet()) {
            List<String> kept = new ArrayList<>();
            for (String name : e.getValue()) {
                if (!GENERIC_CHARACTER_NAMES.contains(name) && occurrence.getOrDefault(name, 0) == 1) {
                    kept.add(name);
                }
            }
            cleaned.put(e.getKey(), kept);
        }
        return cleaned;
    }

    private double bm25(int docIndex, Set<String> queryTerms, int n) {
        Map<String, Integer> tf = termFreqs.get(docIndex);
        double lengthNorm = K1 * (1 - B + B * docLengths[docIndex] / avgDocLength);
        double score = 0;
        for (String term : queryTerms) {
            Integer f = tf.get(term);
            if (f == null) {
                continue;
            }
            int df = docFreq.getOrDefault(term, 0);
            double idf = Math.log(1 + (n - df + 0.5) / (df + 0.5));
            score += idf * (f * (K1 + 1)) / (f + lengthNorm);
        }
        return score;
    }

    /**
     * 从问题中剔除疑问词、虚词，避免「什么」「哪些」这类词干扰检索
     */
    static String removeStopPhrases(String query) {
        String q = query;
        for (String stop : QUERY_STOP_PHRASES) {
            q = q.replace(stop, " ");
        }
        return q;
    }

    /**
     * 分词：中文连续片段切成字二元组（单个汉字保留为一元），英文/数字按整词保留
     */
    static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null) {
            return tokens;
        }
        String s = text.toLowerCase();
        StringBuilder cjk = new StringBuilder();
        StringBuilder word = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (isCjk(ch)) {
                flushWord(word, tokens);
                cjk.append(ch);
            } else if (Character.isLetterOrDigit(ch)) {
                flushCjk(cjk, tokens);
                word.append(ch);
            } else {
                flushCjk(cjk, tokens);
                flushWord(word, tokens);
            }
        }
        flushCjk(cjk, tokens);
        flushWord(word, tokens);
        return tokens;
    }

    private static boolean isCjk(char ch) {
        return ch >= '一' && ch <= '鿿';
    }

    private static void flushCjk(StringBuilder cjk, List<String> tokens) {
        if (cjk.length() == 1) {
            tokens.add(cjk.toString());
        } else {
            for (int i = 0; i + 1 < cjk.length(); i++) {
                tokens.add(cjk.substring(i, i + 2));
            }
        }
        cjk.setLength(0);
    }

    private static void flushWord(StringBuilder word, List<String> tokens) {
        if (word.length() > 0) {
            tokens.add(word.toString());
            word.setLength(0);
        }
    }
}
