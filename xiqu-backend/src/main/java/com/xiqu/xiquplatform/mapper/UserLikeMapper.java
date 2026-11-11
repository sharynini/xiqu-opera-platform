package com.xiqu.xiquplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiqu.xiquplatform.entity.UserLike;
import org.apache.ibatis.annotations.Mapper;

/**
 * 通用点赞 Mapper
 */
@Mapper
public interface UserLikeMapper extends BaseMapper<UserLike> {
}
