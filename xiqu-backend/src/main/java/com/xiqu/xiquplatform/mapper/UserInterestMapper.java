package com.xiqu.xiquplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiqu.xiquplatform.entity.UserInterest;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户兴趣 Mapper
 */
@Mapper
public interface UserInterestMapper extends BaseMapper<UserInterest> {

    /**
     * 根据用户ID查询兴趣列表
     *
     * @param userId 用户ID
     * @return 兴趣列表
     */
    @Select("SELECT interest FROM user_interest WHERE user_id = #{userId}")
    List<String> selectByUserId(Long userId);

    /**
     * 根据用户ID删除所有兴趣
     *
     * @param userId 用户ID
     */
    @Delete("DELETE FROM user_interest WHERE user_id = #{userId}")
    void deleteByUserId(Long userId);
}
