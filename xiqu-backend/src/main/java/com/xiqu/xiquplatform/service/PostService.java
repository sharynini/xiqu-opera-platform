package com.xiqu.xiquplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiqu.xiquplatform.entity.Post;

import java.util.List;
import java.util.Map;

/**
 * 帖子服务接口
 */
public interface PostService extends IService<Post> {

    /**
     * 创建帖子
     *
     * @param userId  用户ID
     * @param title   标题
     * @param content 内容
     * @param category 分类
     * @return 创建的帖子
     */
    Post createPost(Long userId, String title, String content, String category);

    /**
     * 获取帖子列表（分页）
     *
     * @param page 页码
     * @param size 每页大小
     * @return 帖子列表和总数
     */
    Map<String, Object> getPostList(int page, int size, String sort);

    /**
     * 获取帖子详情
     *
     * @param postId 帖子ID
     * @return 帖子详情
     */
    Post getPostDetail(Long postId);

    /**
     * 添加评论
     *
     * @param userId  用户ID
     * @param postId  帖子ID
     * @param content 评论内容
     * @param parentId 父评论ID（可选）
     */
    void addComment(Long userId, Long postId, String content, Long parentId);

    /**
     * 获取帖子的评论列表
     *
     * @param postId 帖子ID
     * @return 评论列表
     */
    List<Map<String, Object>> getComments(Long postId);

    /**
     * 获取我的帖子列表
     */
    Map<String, Object> getMyPosts(Long userId, int page, int size);

    /**
     * 更新帖子（仅作者）
     */
    Post updatePost(Long userId, Long postId, String title, String content, String category);

    /**
     * 删除帖子（仅作者，软删除）
     */
    void deletePost(Long userId, Long postId);

    /**
     * 修改评论（仅评论作者）
     */
    void updateComment(Long userId, Long commentId, String content);

    /**
     * 删除评论（评论作者或帖子作者）
     */
    void deleteComment(Long userId, Long commentId);

    /**
     * 获取我在他人帖子下的评论
     */
    Map<String, Object> getMyComments(Long userId, int page, int size);

    /**
     * 帖子点赞/取消点赞（同一用户只能点赞一次，再点取消）
     *
     * @param userId 用户ID
     * @param postId 帖子ID
     * @return liked-当前是否已点赞, likeCount-最新点赞总数
     */
    Map<String, Object> togglePostLike(Long userId, Long postId);
}
