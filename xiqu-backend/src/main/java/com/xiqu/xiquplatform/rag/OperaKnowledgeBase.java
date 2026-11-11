package com.xiqu.xiquplatform.rag;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiqu.xiquplatform.entity.Opera;
import com.xiqu.xiquplatform.mapper.OperaMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 戏曲知识库：从剧目表构建 RAG 检索索引
 *
 * <ul>
 *   <li>只收录已上架（status = 1）的剧目</li>
 *   <li>索引常驻内存，首次检索时构建；管理员增删改剧目后立即失效重建，另外每 10 分钟兜底刷新一次</li>
 * </ul>
 */
@Component
public class OperaKnowledgeBase {

    private static final Logger log = LoggerFactory.getLogger(OperaKnowledgeBase.class);

    /** 低于该得分的片段视为与问题无关 */
    public static final double MIN_SCORE = 4.0;

    private static final long REFRESH_INTERVAL_MS = TimeUnit.MINUTES.toMillis(10);

    @Autowired
    private OperaMapper operaMapper;

    private volatile KnowledgeIndex index;
    private volatile long builtAt;

    /**
     * 检索与问题最相关的知识片段
     */
    public List<RetrievedChunk> search(String query, int topK) {
        try {
            return getIndex().search(query, topK, MIN_SCORE);
        } catch (Exception e) {
            // 知识库异常不能影响问答主流程，退化为无参考资料的普通问答
            log.error("知识库检索失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * 剧目数据变更后调用，下次检索时重建索引
     */
    public void invalidate() {
        index = null;
    }

    private KnowledgeIndex getIndex() {
        KnowledgeIndex current = index;
        if (current != null && System.currentTimeMillis() - builtAt < REFRESH_INTERVAL_MS) {
            return current;
        }
        synchronized (this) {
            if (index == null || System.currentTimeMillis() - builtAt >= REFRESH_INTERVAL_MS) {
                index = build();
                builtAt = System.currentTimeMillis();
            }
            return index;
        }
    }

    private KnowledgeIndex build() {
        List<Opera> operas = operaMapper.selectList(
                new LambdaQueryWrapper<Opera>().eq(Opera::getStatus, 1));

        List<KnowledgeChunk> chunks = new ArrayList<>();
        Map<Long, List<String>> characterNames = new HashMap<>();
        for (Opera o : operas) {
            chunks.addAll(ChunkBuilder.build(o.getId(), o.getName(), o.getCategory(), o.getEra(), o.getAuthor(),
                    o.getSynopsis(), o.getClassicLines(), o.getMainCharacters()));
            characterNames.put(o.getId(), ChunkBuilder.parseCharacterNames(o.getMainCharacters()));
        }
        log.info("戏曲知识库索引构建完成：{} 部剧目，{} 个知识片段", operas.size(), chunks.size());
        return new KnowledgeIndex(chunks, characterNames);
    }
}
