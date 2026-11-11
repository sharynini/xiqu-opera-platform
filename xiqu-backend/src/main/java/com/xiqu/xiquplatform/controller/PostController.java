package com.xiqu.xiquplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiqu.xiquplatform.dto.CommentRequest;
import com.xiqu.xiquplatform.dto.PostCreateRequest;
import com.xiqu.xiquplatform.service.PostService;
import com.xiqu.xiquplatform.entity.Post;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 帖子控制器
 * 处理社区帖子相关请求
 */
@Tag(name = "社区", description = "帖子与评论")
@RestController
@RequestMapping("/api/post")
public class PostController {

    @Autowired
    private PostService postService;

    /**
     * 创建帖子
     */
    @Operation(summary = "发布帖子")
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createPost(
            @RequestAttribute("userId") Long userId,
            @Valid @RequestBody PostCreateRequest request) {

        postService.createPost(
                userId,
                request.getTitle().trim(),
                request.getContent().trim(),
                request.getCategory() != null ? request.getCategory().trim() : null);
        return ResponseEntity.ok(Map.of(
            "success", true,
            "message", "发布成功"
        ));
    }

    /**
     * 获取帖子列表
     */
    @Operation(summary = "帖子列表")
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getPostList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {

        try {
            Map<String, Object> result = postService.getPostList(page, size, sort);
            result.put("success", true);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "获取列表失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 获取我的帖子列表
     */
    @Operation(summary = "我的帖子")
    @GetMapping("/my")
    public ResponseEntity<Map<String, Object>> getMyPosts(
            @RequestAttribute("userId") Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Map<String, Object> result = postService.getMyPosts(userId, page, size);
            result.put("success", true);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "获取我的帖子失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 获取我的评论列表
     */
    @Operation(summary = "我的评论")
    @GetMapping("/my-comments")
    public ResponseEntity<Map<String, Object>> getMyComments(
            @RequestAttribute("userId") Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Map<String, Object> result = postService.getMyComments(userId, page, size);
            result.put("success", true);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "获取我的评论失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 帖子点赞/取消点赞（切换）
     */
    @Operation(summary = "点赞帖子")
    @PostMapping("/{id}/like")
    public ResponseEntity<Map<String, Object>> likePost(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long id) {
        try {
            Map<String, Object> likeResult = postService.togglePostLike(userId, id);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", Boolean.TRUE.equals(likeResult.get("liked")) ? "点赞成功" : "已取消点赞");
            result.put("liked", likeResult.get("liked"));
            result.put("likeCount", likeResult.get("likeCount"));
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    /**
     * 获取帖子详情
     */
    @Operation(summary = "帖子详情")
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getPostDetail(
            @PathVariable Long id,
            @RequestAttribute(value = "userId", required = false) Long userId) {
        try {
            var post = postService.getPostDetail(id);
            if (post == null || post.getStatus() != 1) {
                return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "帖子不存在"
                ));
            }
            List<Map<String, Object>> comments = postService.getComments(id);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("post", post);
            result.put("comments", comments);
            if (userId != null) {
                result.put("isPostOwner", post.getUserId().equals(userId));
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "获取详情失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 更新帖子
     */
    @Operation(summary = "修改帖子")
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updatePost(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long id,
            @Valid @RequestBody PostCreateRequest request) {
        Post post = postService.updatePost(
            userId, id,
            request.getTitle().trim(),
            request.getContent().trim(),
            request.getCategory() != null ? request.getCategory().trim() : null
        );
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "修改成功");
        result.put("post", post);
        return ResponseEntity.ok(result);
    }

    /**
     * 删除帖子
     */
    @Operation(summary = "删除帖子")
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deletePost(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long id) {
        try {
            postService.deletePost(userId, id);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "删除成功"
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * 获取帖子评论
     */
    @Operation(summary = "帖子评论列表")
    @GetMapping("/comments/{postId}")
    public ResponseEntity<Map<String, Object>> getComments(@PathVariable Long postId) {
        try {
            List<Map<String, Object>> comments = postService.getComments(postId);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "comments", comments
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "获取评论失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 发表评论
     */
    @Operation(summary = "发表评论")
    @PostMapping("/comment")
    public ResponseEntity<Map<String, Object>> addComment(
            @RequestAttribute("userId") Long userId,
            @Valid @RequestBody CommentRequest request) {

        postService.addComment(userId, request.getPostId(), request.getContent().trim(), request.getParentId());
        return ResponseEntity.ok(Map.of(
            "success", true,
            "message", "评论成功"
        ));
    }

    /**
     * 修改评论
     */
    @Operation(summary = "修改评论")
    @PutMapping("/comment/{commentId}")
    public ResponseEntity<Map<String, Object>> updateComment(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long commentId,
            @RequestBody Map<String, String> request) {
        try {
            postService.updateComment(userId, commentId, request.get("content"));
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "修改成功"
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * 删除评论
     */
    @Operation(summary = "删除评论")
    @DeleteMapping("/comment/{commentId}")
    public ResponseEntity<Map<String, Object>> deleteComment(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long commentId) {
        try {
            postService.deleteComment(userId, commentId);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "删除成功"
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
}
