package com.xiqu.xiquplatform.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 数据统计 Mapper
 */
@Mapper
public interface StatMapper {

    @Select("SELECT category AS name, COUNT(*) AS value FROM opera WHERE status = 1 GROUP BY category ORDER BY value DESC")
    List<Map<String, Object>> countByCategory();

    @Select("SELECT era AS name, COUNT(*) AS value FROM opera WHERE status = 1 AND era IS NOT NULL AND era != '' GROUP BY era ORDER BY value DESC")
    List<Map<String, Object>> countByEra();

    @Select("SELECT DATE(created_at) AS date, COUNT(*) AS count FROM user " +
            "WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) GROUP BY DATE(created_at) ORDER BY date")
    List<Map<String, Object>> userGrowthLast7Days();

    @Select("SELECT COUNT(*) FROM opera WHERE status = 1")
    long countOperas();

    @Select("SELECT COUNT(*) FROM user WHERE status = 1")
    long countUsers();

    @Select("SELECT COUNT(*) FROM post WHERE status = 1")
    long countPosts();

    @Select("SELECT COUNT(*) FROM comment WHERE status = 1")
    long countComments();

    @Select("SELECT COUNT(*) FROM ai_chat_log")
    long countAiChats();

    @Insert("INSERT INTO ai_chat_log (created_at) VALUES (NOW())")
    void recordAiChat();
}
