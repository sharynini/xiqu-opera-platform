package com.xiqu.xiquplatform.rag;

import java.util.ArrayList;
import java.util.List;

/**
 * 把一部剧目切分成多个知识片段（纯 Java，不依赖数据库实体，便于单元测试）
 *
 * <p>切分规则：</p>
 * <ol>
 *   <li>基本信息：剧名、剧种、年代、编剧、主要人物，回答「谁写的」「讲谁的」这类问题</li>
 *   <li>剧情：按段落切分（剧情介绍中每段以换行分隔），每段一个片段</li>
 *   <li>经典唱词：单独一个片段</li>
 * </ol>
 */
public final class ChunkBuilder {

    private ChunkBuilder() {
    }

    public static List<KnowledgeChunk> build(Long id, String name, String category, String era, String author,
                                             String synopsis, String classicLines, String mainCharacters) {
        List<KnowledgeChunk> chunks = new ArrayList<>();
        if (id == null || isBlank(name)) {
            return chunks;
        }

        StringBuilder info = new StringBuilder("《").append(name).append("》");
        if (!isBlank(category)) info.append("，剧种：").append(category);
        if (!isBlank(era)) info.append("，故事年代：").append(era);
        if (!isBlank(author)) info.append("，编剧/作者：").append(author);
        info.append("。");
        if (!isBlank(mainCharacters)) info.append("主要人物：").append(mainCharacters.trim()).append("。");
        chunks.add(new KnowledgeChunk(id, name, category, "基本信息", info.toString()));

        if (!isBlank(synopsis)) {
            int index = 0;
            for (String para : synopsis.split("\\r?\\n+")) {
                String p = para.trim();
                if (p.isEmpty()) continue;
                index++;
                chunks.add(new KnowledgeChunk(id, name, category, "剧情第" + index + "段", p));
            }
        }

        if (!isBlank(classicLines)) {
            String lines = String.join(" / ", classicLines.trim().split("\\r?\\n+"));
            chunks.add(new KnowledgeChunk(id, name, category, "经典唱词", lines));
        }
        return chunks;
    }

    /**
     * 从「项羽：西楚霸王；虞姬：项羽爱妃」格式中解析出人物名
     */
    public static List<String> parseCharacterNames(String mainCharacters) {
        List<String> names = new ArrayList<>();
        if (isBlank(mainCharacters)) {
            return names;
        }
        for (String part : mainCharacters.split("[；;\\n、]")) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            int colon = indexOfAny(p, '：', ':');
            String name = (colon > 0 ? p.substring(0, colon) : p).trim();
            // 只保留 2～6 个字的名字，过滤掉描述性文字
            if (name.length() >= 2 && name.length() <= 6) {
                names.add(name);
            }
        }
        return names;
    }

    private static int indexOfAny(String s, char a, char b) {
        int i = s.indexOf(a);
        int j = s.indexOf(b);
        if (i < 0) return j;
        if (j < 0) return i;
        return Math.min(i, j);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
