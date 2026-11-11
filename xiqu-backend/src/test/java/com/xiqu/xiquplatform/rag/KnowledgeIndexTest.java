package com.xiqu.xiquplatform.rag;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RAG 检索索引单元测试（纯 Java，不启动 Spring，不连数据库）
 */
class KnowledgeIndexTest {

    private static KnowledgeIndex index;

    @BeforeAll
    static void buildIndex() {
        List<KnowledgeChunk> chunks = new ArrayList<>();
        Map<Long, List<String>> names = new HashMap<>();

        add(chunks, names, 1L, "霸王别姬", "京剧", "项羽：西楚霸王；虞姬：项羽爱妃",
                "秦朝末年，楚汉相争，项羽被困垓下。\n深夜四面楚歌，楚兵思乡逃散。\n虞姬不愿拖累项羽突围，拔剑自刎。",
                "力拔山兮气盖世，时不利兮骓不逝。");
        add(chunks, names, 2L, "白蛇传", "川剧", "白素贞：白蛇；许仙：书生；法海：和尚",
                "白素贞与许仙在西湖断桥借伞结缘。\n端午节许仙劝白素贞饮下雄黄酒，她现出原形。\n法海将白素贞镇压在雷峰塔下。",
                null);
        add(chunks, names, 3L, "打金枝", "晋剧", "郭暧：驸马；升平公主：公主",
                "郭子仪寿诞，公主不肯拜寿。\n郭暧受到取笑，回宫动手打了公主。",
                null);
        add(chunks, names, 4L, "女驸马", "黄梅戏", "冯素珍：女驸马；公主：皇家公主",
                "冯素珍女扮男装进京赶考，高中状元，被招为驸马。",
                "为救李郎离家园，谁料皇榜中状元。");

        index = new KnowledgeIndex(chunks, names);
    }

    private static void add(List<KnowledgeChunk> chunks, Map<Long, List<String>> names, Long id, String name,
                            String category, String characters, String synopsis, String lines) {
        chunks.addAll(ChunkBuilder.build(id, name, category, "", "", synopsis, lines, characters));
        names.put(id, ChunkBuilder.parseCharacterNames(characters));
    }

    @Test
    void chunkBuilderSplitsSynopsisIntoParagraphs() {
        List<KnowledgeChunk> chunks = ChunkBuilder.build(9L, "测试剧", "京剧", "宋代", "某人",
                "第一段。\n第二段。\n\n第三段。", "唱词一\n唱词二", "甲：主角");
        assertEquals(5, chunks.size(), "基本信息 + 3 段剧情 + 经典唱词");
        assertEquals("剧情第3段", chunks.get(3).section());
        assertTrue(chunks.get(4).text().contains("唱词一 / 唱词二"));
    }

    @Test
    void parseCharacterNamesKeepsNamesOnly() {
        assertEquals(List.of("项羽", "虞姬"), ChunkBuilder.parseCharacterNames("项羽：西楚霸王；虞姬：项羽爱妃"));
    }

    @Test
    void operaNameInQueryRanksThatOperaFirst() {
        List<RetrievedChunk> hits = index.search("霸王别姬中虞姬为什么自刎？", 5, 4.0);
        assertFalse(hits.isEmpty());
        assertEquals("霸王别姬", hits.get(0).chunk().operaName());
    }

    @Test
    void plotKeywordFindsTheRightParagraph() {
        List<RetrievedChunk> hits = index.search("雄黄酒", 5, 4.0);
        assertFalse(hits.isEmpty());
        assertEquals("白蛇传", hits.get(0).chunk().operaName());
        assertEquals("剧情第2段", hits.get(0).chunk().section());
    }

    @Test
    void genericCharacterNameDoesNotPullInOtherOperas() {
        // 「公主」是泛称，不应把《女驸马》也拉进来；「郭暧」才是《打金枝》的专属人物
        List<RetrievedChunk> hits = index.search("郭暧为什么打公主", 5, 4.0);
        assertFalse(hits.isEmpty());
        assertTrue(hits.stream().allMatch(h -> h.chunk().operaName().equals("打金枝")));
    }

    @Test
    void unrelatedQueryReturnsNothing() {
        assertTrue(index.search("今天天气怎么样", 5, 4.0).isEmpty());
        assertTrue(index.search("", 5, 4.0).isEmpty());
    }

    @Test
    void stopPhrasesAreRemovedFromQuery() {
        assertFalse(KnowledgeIndex.removeStopPhrases("为什么要这样").contains("什么"));
    }
}
