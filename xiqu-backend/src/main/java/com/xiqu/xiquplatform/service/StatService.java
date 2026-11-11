package com.xiqu.xiquplatform.service;

import java.util.List;
import java.util.Map;

/**
 * 数据统计服务
 */
public interface StatService {

    Map<String, Object> getOverview();

    List<Map<String, Object>> getCategoryStats();

    List<Map<String, Object>> getDynastyStats();

    List<Map<String, Object>> getUserGrowth();

    void recordAiChat();
}
