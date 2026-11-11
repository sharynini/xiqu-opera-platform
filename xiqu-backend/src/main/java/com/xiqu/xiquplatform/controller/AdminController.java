package com.xiqu.xiquplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiqu.xiquplatform.common.Result;
import com.xiqu.xiquplatform.entity.Opera;
import com.xiqu.xiquplatform.entity.Post;
import com.xiqu.xiquplatform.entity.User;
import com.xiqu.xiquplatform.exception.BusinessException;
import com.xiqu.xiquplatform.mapper.PostMapper;
import com.xiqu.xiquplatform.mapper.UserMapper;
import com.xiqu.xiquplatform.service.OperaService;
import com.xiqu.xiquplatform.service.StatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 管理后台接口
 * 访问权限由 AdminInterceptor 统一校验（仅 role=admin 可访问）
 */
@Tag(name = "管理后台", description = "数据概览、剧目/用户/帖子管理（仅管理员）")
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private OperaService operaService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PostMapper postMapper;

    @Autowired
    private StatService statService;

    // ===================== 概览 =====================

    @Operation(summary = "数据概览")
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(statService.getOverview());
    }

    // ===================== 运营监测统计 =====================

    @Operation(summary = "剧种分布统计")
    @GetMapping("/stat/category")
    public Result<Object> statCategory() {
        return Result.ok(statService.getCategoryStats());
    }

    @Operation(summary = "年代分布统计")
    @GetMapping("/stat/dynasty")
    public Result<Object> statDynasty() {
        return Result.ok(statService.getDynastyStats());
    }

    @Operation(summary = "用户增长趋势")
    @GetMapping("/stat/user-growth")
    public Result<Object> statUserGrowth() {
        return Result.ok(statService.getUserGrowth());
    }

    // ===================== 剧目管理 =====================

    /**
     * 剧目列表（含已下架）
     */
    @Operation(summary = "剧目分页列表（含下架）")
    @GetMapping("/opera/list")
    public Result<Map<String, Object>> operaList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {

        LambdaQueryWrapper<Opera> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Opera::getName, keyword).or().like(Opera::getCategory, keyword));
        }
        wrapper.orderByDesc(Opera::getId);

        Page<Opera> result = operaService.page(new Page<>(page, size), wrapper);

        Map<String, Object> data = new HashMap<>();
        data.put("list", result.getRecords());
        data.put("total", result.getTotal());
        data.put("page", result.getCurrent());
        data.put("size", result.getSize());
        return Result.ok(data);
    }

    /**
     * 新增或更新剧目
     */
    @Operation(summary = "新增或修改剧目")
    @PostMapping("/opera")
    public Result<Opera> saveOpera(@RequestBody Opera opera) {
        return Result.ok(operaService.saveByAdmin(opera));
    }

    /**
     * 上架/下架剧目
     */
    @Operation(summary = "上架 / 下架剧目")
    @PutMapping("/opera/{id}/status")
    public Result<Void> updateOperaStatus(@PathVariable Long id, @RequestParam Integer status) {
        Opera opera = operaService.getById(id);
        if (opera == null) {
            throw new BusinessException("剧目不存在");
        }
        opera.setStatus(status != null && status == 1 ? 1 : 0);
        opera.setUpdatedAt(LocalDateTime.now());
        operaService.saveByAdmin(opera);
        return Result.ok(null);
    }

    /**
     * 删除剧目
     */
    @Operation(summary = "删除剧目")
    @DeleteMapping("/opera/{id}")
    public Result<Void> deleteOpera(@PathVariable Long id) {
        operaService.deleteByAdmin(id);
        return Result.ok(null);
    }

    // ===================== 用户管理 =====================

    @Operation(summary = "用户分页列表")
    @GetMapping("/user/list")
    public Result<Map<String, Object>> userList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword).or().like(User::getEmail, keyword));
        }
        wrapper.orderByDesc(User::getId);

        Page<User> result = userMapper.selectPage(new Page<>(page, size), wrapper);

        Map<String, Object> data = new HashMap<>();
        data.put("list", result.getRecords());
        data.put("total", result.getTotal());
        data.put("page", result.getCurrent());
        data.put("size", result.getSize());
        return Result.ok(data);
    }

    /**
     * 禁用/启用用户
     */
    @Operation(summary = "启用 / 禁用用户")
    @PutMapping("/user/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestParam Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if ("admin".equals(user.getRole()) && status != null && status != 1) {
            throw new BusinessException("不能禁用管理员账号");
        }
        user.setStatus(status != null && status == 1 ? 1 : 0);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return Result.ok(null);
    }

    // ===================== 帖子管理 =====================

    @Operation(summary = "帖子分页列表")
    @GetMapping("/post/list")
    public Result<Map<String, Object>> postList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {

        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Post::getTitle, keyword).or().like(Post::getContent, keyword));
        }
        wrapper.orderByDesc(Post::getId);

        Page<Post> result = postMapper.selectPage(new Page<>(page, size), wrapper);

        // 补充作者信息
        for (Post post : result.getRecords()) {
            User author = userMapper.selectById(post.getUserId());
            post.setUsername(author != null ? author.getUsername() : ("用户" + post.getUserId()));
        }

        Map<String, Object> data = new HashMap<>();
        data.put("list", result.getRecords());
        data.put("total", result.getTotal());
        data.put("page", result.getCurrent());
        data.put("size", result.getSize());
        return Result.ok(data);
    }

    /**
     * 下架/上架帖子
     */
    @Operation(summary = "帖子审核 / 隐藏")
    @PutMapping("/post/{id}/status")
    public Result<Void> updatePostStatus(@PathVariable Long id, @RequestParam Integer status) {
        Post post = postMapper.selectById(id);
        if (post == null) {
            throw new BusinessException("帖子不存在");
        }
        post.setStatus(status != null && status == 1 ? 1 : 0);
        post.setUpdatedAt(LocalDateTime.now());
        postMapper.updateById(post);
        return Result.ok(null);
    }
}
