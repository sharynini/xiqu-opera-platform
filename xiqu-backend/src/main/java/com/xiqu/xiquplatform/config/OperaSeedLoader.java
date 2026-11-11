package com.xiqu.xiquplatform.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiqu.xiquplatform.entity.Opera;
import com.xiqu.xiquplatform.mapper.OperaMapper;
import com.xiqu.xiquplatform.rag.OperaKnowledgeBase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 剧目种子数据导入
 *
 * <p>启动时读取 classpath:seed/operas.json，把数据库中还没有的剧目（按剧名判断）批量导入。
 * 已存在的剧目一律跳过，不会覆盖管理员在后台做过的修改。</p>
 *
 * <p>以后扩充剧目只需往 JSON 文件里追加条目，重启后端即可，不用手写 SQL。
 * 可通过环境变量 XIQU_SEED_OPERAS=false 关闭。</p>
 */
@Component
public class OperaSeedLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OperaSeedLoader.class);

    private static final String SEED_FILE = "seed/operas.json";

    @Value("${xiqu.seed.operas-enabled:true}")
    private boolean enabled;

    @Autowired
    private OperaMapper operaMapper;

    @Autowired
    private OperaKnowledgeBase knowledgeBase;

    /**
     * JSON 中的一条剧目
     */
    public static class OperaSeed {
        public String name;
        public String category;
        public String era;
        public String author;
        public String synopsis;
        public String classicLines;
        public String mainCharacters;
        public Integer duration;
        public String source;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        ClassPathResource resource = new ClassPathResource(SEED_FILE);
        if (!resource.exists()) {
            log.info("未找到剧目种子文件 {}，跳过导入", SEED_FILE);
            return;
        }

        try (InputStream in = resource.getInputStream()) {
            ObjectMapper mapper = new ObjectMapper()
                    .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            List<OperaSeed> seeds = mapper.readValue(in, new TypeReference<List<OperaSeed>>() {
            });

            // 一次查出已有剧名，避免逐条查询
            Set<String> existingNames = new HashSet<>();
            for (Opera o : operaMapper.selectList(new LambdaQueryWrapper<Opera>().select(Opera::getName))) {
                existingNames.add(o.getName());
            }

            int inserted = 0;
            int invalid = 0;
            LocalDateTime now = LocalDateTime.now();
            for (OperaSeed seed : seeds) {
                if (!StringUtils.hasText(seed.name) || !StringUtils.hasText(seed.category)) {
                    invalid++;
                    continue;
                }
                String name = seed.name.trim();
                if (existingNames.contains(name)) {
                    continue;
                }
                operaMapper.insert(toEntity(seed, name, now));
                existingNames.add(name);
                inserted++;
            }

            if (inserted > 0) {
                knowledgeBase.invalidate();
            }
            log.info("剧目种子数据导入完成：文件共 {} 部，新增 {} 部，跳过已存在 {} 部，无效 {} 条",
                    seeds.size(), inserted, seeds.size() - inserted - invalid, invalid);
        } catch (Exception e) {
            // 种子数据导入失败不影响系统启动
            log.error("剧目种子数据导入失败: {}", e.getMessage());
        }
    }

    private Opera toEntity(OperaSeed seed, String name, LocalDateTime now) {
        Opera opera = new Opera();
        opera.setName(name);
        opera.setCategory(seed.category.trim());
        opera.setEra(seed.era);
        opera.setAuthor(seed.author);
        opera.setSynopsis(seed.synopsis);
        opera.setClassicLines(StringUtils.hasText(seed.classicLines) ? seed.classicLines : null);
        opera.setMainCharacters(seed.mainCharacters);
        opera.setDuration(seed.duration);
        opera.setSource(seed.source);
        opera.setStatus(1);
        opera.setViewCount(0);
        opera.setLikeCount(0);
        opera.setCreatedAt(now);
        opera.setUpdatedAt(now);
        return opera;
    }
}
