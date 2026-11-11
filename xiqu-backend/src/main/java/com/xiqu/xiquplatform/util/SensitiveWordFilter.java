package com.xiqu.xiquplatform.util;

import com.xiqu.xiquplatform.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * 敏感词过滤器
 * 启动时从 classpath:sensitive-words.txt 加载词库，内容发布前校验。
 * 说明：基础词库仅作兜底，生产环境建议接入专业内容安全服务。
 */
@Component
public class SensitiveWordFilter {

    private static final Logger log = LoggerFactory.getLogger(SensitiveWordFilter.class);

    private final Set<String> words = new HashSet<>();

    @PostConstruct
    public void init() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("sensitive-words.txt").getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    words.add(line);
                }
            }
            log.info("敏感词库加载完成，共 {} 个词", words.size());
        } catch (Exception e) {
            log.error("敏感词库加载失败，将使用空词库: {}", e.getMessage());
        }
    }

    /**
     * 检查文本是否命中敏感词
     *
     * @param text 待检查文本
     * @return 命中的第一个敏感词，未命中返回 null
     */
    public String findHit(String text) {
        if (!StringUtils.hasText(text) || words.isEmpty()) {
            return null;
        }
        for (String word : words) {
            if (text.contains(word)) {
                return word;
            }
        }
        return null;
    }

    /**
     * 校验文本，命中敏感词时抛出异常（message 可直接展示给用户）
     */
    public void validate(String text) {
        String hit = findHit(text);
        if (hit != null) {
            throw new BusinessException("内容包含违规信息，请修改后重试");
        }
    }
}
