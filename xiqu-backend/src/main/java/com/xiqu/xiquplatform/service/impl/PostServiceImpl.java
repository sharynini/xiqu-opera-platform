package com.xiqu.xiquplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiqu.xiquplatform.entity.Comment;
import com.xiqu.xiquplatform.entity.Post;
import com.xiqu.xiquplatform.entity.User;
import com.xiqu.xiquplatform.entity.UserLike;
import com.xiqu.xiquplatform.mapper.CommentMapper;
import com.xiqu.xiquplatform.mapper.PostMapper;
import com.xiqu.xiquplatform.mapper.UserLikeMapper;
import com.xiqu.xiquplatform.mapper.UserMapper;
import com.xiqu.xiquplatform.service.PostService;
import com.xiqu.xiquplatform.util.SensitiveWordFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 帖子服务实现类
 */
@Service
public class PostServiceImpl extends ServiceImpl<PostMapper, Post> implements PostService {

    @Autowired
    private PostMapper postMapper;

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserLikeMapper userLikeMapper;

    @Autowired
    private SensitiveWordFilter sensitiveWordFilter;

    @Override
    @Transactional
    public Post createPost(Long userId, String title, String content, String category) {
        sensitiveWordFilter.validate(title);
        sensitiveWordFilter.validate(content);

        Post post = new Post();
        post.setUserId(userId);
        post.setTitle(title);
        post.setContent(content);
        post.setCategory(category);
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setStatus(1);
        post.setCreatedAt(LocalDateTime.now());
        post.setUpdatedAt(LocalDateTime.now());

        postMapper.insert(post);
        return post;
    }

    @Override
    public Map<String, Object> getPostList(int page, int size, String sort) {
        Page<Post> postPage = new Page<>(page, size);
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Post::getStatus, 1);

        if ("hot".equals(sort)) {
            wrapper.orderByDesc(Post::getLikeCount)
                   .orderByDesc(Post::getViewCount);
        } else {
            wrapper.orderByDesc(Post::getCreatedAt);
        }

        Page<Post> resultPage = postMapper.selectPage(postPage, wrapper);

        List<Post> posts = resultPage.getRecords();
        for (Post post : posts) {
            fillPostUserInfo(post);

            LambdaQueryWrapper<Comment> commentWrapper = new LambdaQueryWrapper<>();
            commentWrapper.eq(Comment::getPostId, post.getId())
                          .eq(Comment::getStatus, 1);
            long commentCount = commentMapper.selectCount(commentWrapper);
            post.setCommentCount((int) commentCount);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("list", posts);
        result.put("posts", posts);
        result.put("total", resultPage.getTotal());
        result.put("page", page);
        result.put("size", size);

        return result;
    }

    @Override
    @Transactional
    public Post getPostDetail(Long postId) {
        Post post = postMapper.selectById(postId);
        if (post != null) {
            post.setViewCount(post.getViewCount() == null ? 1 : post.getViewCount() + 1);
            postMapper.updateById(post);
            fillPostUserInfo(post);
        }
        return post;
    }

    private void fillPostUserInfo(Post post) {
        if (post == null || post.getUserId() == null) {
            return;
        }
        User user = userMapper.selectById(post.getUserId());
        if (user != null) {
            post.setUsername(user.getUsername());
            post.setNickname(user.getNickname() != null ? user.getNickname() : user.getUsername());
        } else {
            post.setUsername("用户" + post.getUserId());
            post.setNickname("用户" + post.getUserId());
        }
    }

    @Override
    @Transactional
    public void addComment(Long userId, Long postId, String content, Long parentId) {
        sensitiveWordFilter.validate(content);

        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setPostId(postId);
        comment.setContent(content);
        comment.setParentId(parentId);
        comment.setStatus(1);
        comment.setCreatedAt(LocalDateTime.now());
        comment.setUpdatedAt(LocalDateTime.now());

        commentMapper.insert(comment);
    }

    @Override
    public List<Map<String, Object>> getComments(Long postId) {
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getPostId, postId)
               .eq(Comment::getStatus, 1)
               .orderByAsc(Comment::getCreatedAt);

        List<Comment> comments = commentMapper.selectList(wrapper);

        // 转换为包含用户信息的 Map
        List<Map<String, Object>> result = new ArrayList<>();
        for (Comment comment : comments) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", comment.getId());
            map.put("postId", comment.getPostId());
            map.put("userId", comment.getUserId());
            map.put("content", comment.getContent());
            map.put("parentId", comment.getParentId());
            map.put("createdAt", comment.getCreatedAt());

            User user = userMapper.selectById(comment.getUserId());
            if (user != null) {
                map.put("username", user.getUsername());
                map.put("nickname", user.getNickname() != null ? user.getNickname() : user.getUsername());
            } else {
                map.put("username", "用户" + comment.getUserId());
                map.put("nickname", "用户" + comment.getUserId());
            }

            result.add(map);
        }

        return result;
    }

    @Override
    public Map<String, Object> getMyPosts(Long userId, int page, int size) {
        Page<Post> postPage = new Page<>(page, size);
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Post::getUserId, userId)
               .eq(Post::getStatus, 1)
               .orderByDesc(Post::getCreatedAt);

        Page<Post> resultPage = postMapper.selectPage(postPage, wrapper);
        List<Post> posts = resultPage.getRecords();
        for (Post post : posts) {
            fillPostUserInfo(post);
            LambdaQueryWrapper<Comment> commentWrapper = new LambdaQueryWrapper<>();
            commentWrapper.eq(Comment::getPostId, post.getId())
                          .eq(Comment::getStatus, 1);
            long commentCount = commentMapper.selectCount(commentWrapper);
            post.setCommentCount((int) commentCount);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("list", posts);
        result.put("total", resultPage.getTotal());
        result.put("page", page);
        result.put("size", size);
        return result;
    }

    @Override
    @Transactional
    public Post updatePost(Long userId, Long postId, String title, String content, String category) {
        Post post = postMapper.selectById(postId);
        if (post == null || post.getStatus() != 1) {
            throw new RuntimeException("帖子不存在");
        }
        if (!post.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改此帖子");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new RuntimeException("标题不能为空");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new RuntimeException("内容不能为空");
        }
        sensitiveWordFilter.validate(title);
        sensitiveWordFilter.validate(content);

        post.setTitle(title.trim());
        post.setContent(content.trim());
        if (category != null && !category.trim().isEmpty()) {
            post.setCategory(category.trim());
        }
        post.setUpdatedAt(LocalDateTime.now());
        postMapper.updateById(post);
        fillPostUserInfo(post);
        return post;
    }

    @Override
    @Transactional
    public void deletePost(Long userId, Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw new RuntimeException("帖子不存在");
        }
        if (!post.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除此帖子");
        }
        post.setStatus(0);
        post.setUpdatedAt(LocalDateTime.now());
        postMapper.updateById(post);
    }

    @Override
    @Transactional
    public void updateComment(Long userId, Long commentId, String content) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || comment.getStatus() != 1) {
            throw new RuntimeException("评论不存在");
        }
        if (!comment.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改此评论");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new RuntimeException("评论内容不能为空");
        }
        sensitiveWordFilter.validate(content);

        comment.setContent(content.trim());
        comment.setUpdatedAt(LocalDateTime.now());
        commentMapper.updateById(comment);
    }

    @Override
    @Transactional
    public void deleteComment(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || comment.getStatus() != 1) {
            throw new RuntimeException("评论不存在");
        }

        boolean isCommentOwner = comment.getUserId().equals(userId);
        boolean isPostOwner = false;
        Post post = postMapper.selectById(comment.getPostId());
        if (post != null && post.getUserId().equals(userId)) {
            isPostOwner = true;
        }

        if (!isCommentOwner && !isPostOwner) {
            throw new RuntimeException("无权删除此评论");
        }

        comment.setStatus(0);
        comment.setUpdatedAt(LocalDateTime.now());
        commentMapper.updateById(comment);
    }

    @Override
    public Map<String, Object> getMyComments(Long userId, int page, int size) {
        Page<Comment> commentPage = new Page<>(page, size);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getUserId, userId)
               .eq(Comment::getStatus, 1)
               .orderByDesc(Comment::getCreatedAt);

        Page<Comment> resultPage = commentMapper.selectPage(commentPage, wrapper);
        List<Map<String, Object>> list = new ArrayList<>();

        for (Comment comment : resultPage.getRecords()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", comment.getId());
            map.put("postId", comment.getPostId());
            map.put("userId", comment.getUserId());
            map.put("content", comment.getContent());
            map.put("createdAt", comment.getCreatedAt());
            map.put("updatedAt", comment.getUpdatedAt());

            Post post = postMapper.selectById(comment.getPostId());
            if (post != null && post.getStatus() == 1) {
                map.put("postTitle", post.getTitle());
                map.put("postOwnerId", post.getUserId());
                map.put("isMyPost", post.getUserId().equals(userId));
            } else {
                map.put("postTitle", "帖子已删除");
                map.put("isMyPost", false);
            }

            User user = userMapper.selectById(comment.getUserId());
            if (user != null) {
                map.put("username", user.getUsername());
            }

            list.add(map);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", resultPage.getTotal());
        result.put("page", page);
        result.put("size", size);
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> togglePostLike(Long userId, Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null || post.getStatus() != 1) {
            throw new RuntimeException("帖子不存在");
        }

        LambdaQueryWrapper<UserLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserLike::getUserId, userId)
               .eq(UserLike::getTargetType, "post")
               .eq(UserLike::getTargetId, postId)
               .eq(UserLike::getExtraId, 0);

        UserLike existing = userLikeMapper.selectOne(wrapper);
        boolean liked;
        if (existing != null) {
            userLikeMapper.deleteById(existing.getId());
            liked = false;
        } else {
            UserLike like = new UserLike();
            like.setUserId(userId);
            like.setTargetType("post");
            like.setTargetId(postId);
            like.setExtraId(0);
            like.setCreatedAt(LocalDateTime.now());
            userLikeMapper.insert(like);
            liked = true;
        }

        LambdaQueryWrapper<UserLike> countWrapper = new LambdaQueryWrapper<>();
        countWrapper.eq(UserLike::getTargetType, "post")
                    .eq(UserLike::getTargetId, postId);
        long count = userLikeMapper.selectCount(countWrapper);

        post.setLikeCount((int) count);
        post.setUpdatedAt(LocalDateTime.now());
        postMapper.updateById(post);

        Map<String, Object> result = new HashMap<>();
        result.put("liked", liked);
        result.put("likeCount", count);
        return result;
    }
}
