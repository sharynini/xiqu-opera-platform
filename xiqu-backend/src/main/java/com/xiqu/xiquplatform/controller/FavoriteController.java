package com.xiqu.xiquplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiqu.xiquplatform.common.Result;
import com.xiqu.xiquplatform.entity.Opera;
import com.xiqu.xiquplatform.entity.UserFavorite;
import com.xiqu.xiquplatform.mapper.OperaMapper;
import com.xiqu.xiquplatform.mapper.UserFavoriteMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 剧目收藏控制器（需登录）
 */
@Tag(name = "剧目收藏")
@RestController
@RequestMapping("/api/favorite")
public class FavoriteController {

    @Autowired
    private UserFavoriteMapper favoriteMapper;

    @Autowired
    private OperaMapper operaMapper;

    /**
     * 切换收藏状态
     */
    @Operation(summary = "收藏 / 取消收藏剧目")
    @PostMapping("/toggle")
    public Result<Map<String, Object>> toggle(
            @RequestAttribute("userId") Long userId,
            @RequestParam Long operaId) {

        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId)
               .eq(UserFavorite::getOperaId, operaId);

        UserFavorite existing = favoriteMapper.selectOne(wrapper);
        boolean favorited;

        if (existing != null) {
            favoriteMapper.deleteById(existing.getId());
            favorited = false;
        } else {
            UserFavorite favorite = new UserFavorite();
            favorite.setUserId(userId);
            favorite.setOperaId(operaId);
            favorite.setCreatedAt(LocalDateTime.now());
            favoriteMapper.insert(favorite);
            favorited = true;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("favorited", favorited);
        return Result.ok(data);
    }

    /**
     * 查询是否已收藏
     */
    @Operation(summary = "查询是否已收藏")
    @GetMapping("/check")
    public Result<Map<String, Object>> check(
            @RequestAttribute("userId") Long userId,
            @RequestParam Long operaId) {

        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId)
               .eq(UserFavorite::getOperaId, operaId);

        Map<String, Object> data = new HashMap<>();
        data.put("favorited", favoriteMapper.selectCount(wrapper) > 0);
        return Result.ok(data);
    }

    /**
     * 我的收藏列表
     */
    @Operation(summary = "我的收藏列表")
    @GetMapping("/list")
    public Result<Map<String, Object>> list(@RequestAttribute("userId") Long userId) {
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId)
               .orderByDesc(UserFavorite::getCreatedAt);

        List<UserFavorite> favorites = favoriteMapper.selectList(wrapper);

        List<Map<String, Object>> list = new ArrayList<>();
        for (UserFavorite favorite : favorites) {
            Opera opera = operaMapper.selectById(favorite.getOperaId());
            if (opera == null) {
                continue;
            }
            Map<String, Object> item = new HashMap<>();
            item.put("id", opera.getId());
            item.put("name", opera.getName());
            item.put("category", opera.getCategory());
            item.put("era", opera.getEra());
            item.put("author", opera.getAuthor());
            item.put("imageUrl", opera.getImageUrl());
            item.put("synopsis", opera.getSynopsis());
            item.put("duration", opera.getDuration());
            item.put("viewCount", opera.getViewCount());
            item.put("favoritedAt", favorite.getCreatedAt());
            list.add(item);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("list", list);
        data.put("total", list.size());
        return Result.ok(data);
    }
}
