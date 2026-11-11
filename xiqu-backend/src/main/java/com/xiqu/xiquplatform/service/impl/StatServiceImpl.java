package com.xiqu.xiquplatform.service.impl;

import com.xiqu.xiquplatform.mapper.StatMapper;
import com.xiqu.xiquplatform.service.StatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据统计服务实现
 */
@Service
public class StatServiceImpl implements StatService {

    private static final Logger log = LoggerFactory.getLogger(StatServiceImpl.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Autowired
    private StatMapper statMapper;

    @Override
    public Map<String, Object> getOverview() {
        Map<String, Object> overview = new HashMap<>();
        overview.put("totalOperas", statMapper.countOperas());
        overview.put("totalUsers", statMapper.countUsers());
        overview.put("totalPosts", statMapper.countPosts());
        overview.put("totalComments", statMapper.countComments());
        try {
            overview.put("totalAiChats", statMapper.countAiChats());
        } catch (Exception e) {
            log.warn("ai_chat_log 表可能未创建，AI 问答次数返回 0");
            overview.put("totalAiChats", 0L);
        }
        return overview;
    }

    @Override
    public List<Map<String, Object>> getCategoryStats() {
        return statMapper.countByCategory();
    }

    @Override
    public List<Map<String, Object>> getDynastyStats() {
        return statMapper.countByEra();
    }

    @Override
    public List<Map<String, Object>> getUserGrowth() {
        List<Map<String, Object>> raw = statMapper.userGrowthLast7Days();
        Map<String, Long> countMap = new LinkedHashMap<>();
        for (Map<String, Object> row : raw) {
            Object dateObj = row.get("date");
            Object countObj = row.get("count");
            if (dateObj != null && countObj instanceof Number) {
                countMap.put(String.valueOf(dateObj), ((Number) countObj).longValue());
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            String key = day.format(DATE_FMT);
            Map<String, Object> item = new HashMap<>();
            item.put("date", key);
            item.put("count", countMap.getOrDefault(key, 0L));
            result.add(item);
        }
        return result;
    }

    @Override
    public void recordAiChat() {
        try {
            statMapper.recordAiChat();
        } catch (Exception e) {
            log.warn("记录 AI 问答失败，请执行项目根目录 ai_chat_log.sql: {}", e.getMessage());
        }
    }
}
