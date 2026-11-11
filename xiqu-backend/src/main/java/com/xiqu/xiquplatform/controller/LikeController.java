package com.xiqu.xiquplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiqu.xiquplatform.common.Result;
import com.xiqu.xiquplatform.entity.Opera;
import com.xiqu.xiquplatform.entity.Post;
import com.xiqu.xiquplatform.entity.UserLike;
import com.xiqu.xiquplatform.exception.BusinessException;
import com.xiqu.xiquplatform.mapper.OperaMapper;
import com.xiqu.xiquplatform.mapper.PostMapper;
import com.xiqu.xiquplatform.mapper.UserLikeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 通用点赞控制器（需登录）
 * 同一用户对同一目标只能点赞一次，再次点击即取消点赞。
 * 支持目标类型：opera-剧目 post-帖子 line-经典台词（extraId 为台词序号）
 */
@Tag(name = "点赞", description = "剧目、帖子、经典唱词点赞")
@RestController
@RequestMapping("/api/like")
public class LikeController {

    @Autowired
    private UserLikeMapper likeMapper;

    @Autowired
    private OperaMapper operaMapper;

    @Autowired
    private PostMapper postMapper;

    /**
     * 点赞/取消点赞切换
     */
    @Operation(summary = "点赞 / 取消点赞")
    @PostMapping("/toggle")
    @Transactional
    public Result<Map<String, Object>> toggle(
            @RequestAttribute("userId") Long userId,
            @RequestParam String targetType,
            @RequestParam Long targetId,
            @RequestParam(defaultValue = "0") Integer extraId) {

        validateTarget(targetType, targetId);

        LambdaQueryWrapper<UserLike> wrapper = buildWrapper(userId, targetType, targetId, extraId);
        UserLike existing = likeMapper.selectOne(wrapper);
        boolean liked;

        if (existing != null) {
            likeMapper.deleteById(existing.getId());
            liked = false;
        } else {
            UserLike like = new UserLike();
            like.setUserId(userId);
            like.setTargetType(targetType);
            like.setTargetId(targetId);
            like.setExtraId(extraId);
            like.setCreatedAt(LocalDateTime.now());
            likeMapper.insert(like);
            liked = true;
        }

        long likeCount = syncLikeCount(targetType, targetId, extraId);

        Map<String, Object> data = new HashMap<>();
        data.put("liked", liked);
        data.put("likeCount", likeCount);
        return Result.ok(data);
    }

    /**
     * 查询点赞状态（含台词分组统计）
     */
    @Operation(summary = "查询点赞状态")
    @GetMapping("/status")
    public Result<Map<String, Object>> status(
            @RequestAttribute("userId") Long userId,
            @RequestParam String targetType,
            @RequestParam Long targetId) {

        LambdaQueryWrapper<UserLike> allWrapper = new LambdaQueryWrapper<>();
        allWrapper.eq(UserLike::getTargetType, targetType)
                  .eq(UserLike::getTargetId, targetId);
        List<UserLike> all = likeMapper.selectList(allWrapper);

        Map<String, Object> data = new HashMap<>();
        if ("line".equals(targetType)) {
            // 台词：按 extraId 分组统计点赞数，并给出当前用户已赞的序号集合
            Map<Integer, Long> counts = all.stream()
                    .collect(Collectors.groupingBy(UserLike::getExtraId, Collectors.counting()));
            List<Integer> likedExtras = all.stream()
                    .filter(l -> l.getUserId().equals(userId))
                    .map(UserLike::getExtraId)
                    .collect(Collectors.toList());
            data.put("counts", counts);
            data.put("likedExtras", likedExtras);
        } else {
            data.put("likeCount", all.size());
            data.put("liked", all.stream().anyMatch(l -> l.getUserId().equals(userId)));
        }
        return Result.ok(data);
    }

    /**
     * 未登录场景下查询目标点赞总数（公开数据，不含个人状态）
     */
    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "查询点赞数（无需登录）")
    @GetMapping("/count")
    public Result<Map<String, Object>> count(
            @RequestParam String targetType,
            @RequestParam Long targetId) {

        LambdaQueryWrapper<UserLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserLike::getTargetType, targetType)
               .eq(UserLike::getTargetId, targetId);
        List<UserLike> all = likeMapper.selectList(wrapper);

        Map<String, Object> data = new HashMap<>();
        if ("line".equals(targetType)) {
            Map<Integer, Long> counts = all.stream()
                    .collect(Collectors.groupingBy(UserLike::getExtraId, Collectors.counting()));
            data.put("counts", counts);
        } else {
            data.put("likeCount", all.size());
        }
        return Result.ok(data);
    }

    private LambdaQueryWrapper<UserLike> buildWrapper(Long userId, String targetType, Long targetId, Integer extraId) {
        LambdaQueryWrapper<UserLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserLike::getUserId, userId)
               .eq(UserLike::getTargetType, targetType)
               .eq(UserLike::getTargetId, targetId)
               .eq(UserLike::getExtraId, extraId == null ? 0 : extraId);
        return wrapper;
    }

    private void validateTarget(String targetType, Long targetId) {
        switch (targetType) {
            case "opera" -> {
                Opera opera = operaMapper.selectById(targetId);
                if (opera == null || opera.getStatus() == null || opera.getStatus() != 1) {
                    throw new BusinessException("剧目不存在");
                }
            }
            case "post" -> {
                Post post = postMapper.selectById(targetId);
                if (post == null || post.getStatus() == null || post.getStatus() != 1) {
                    throw new BusinessException("帖子不存在");
                }
            }
            case "line" -> {
                Opera opera = operaMapper.selectById(targetId);
                if (opera == null || opera.getStatus() == null || opera.getStatus() != 1) {
                    throw new BusinessException("剧目不存在");
                }
            }
            default -> throw new BusinessException("不支持的点赞类型");
        }
    }

    /**
     * 回写冗余点赞总数并返回最新值
     */
    private long syncLikeCount(String targetType, Long targetId, Integer extraId) {
        LambdaQueryWrapper<UserLike> countWrapper = new LambdaQueryWrapper<>();
        countWrapper.eq(UserLike::getTargetType, targetType)
                    .eq(UserLike::getTargetId, targetId);

        if ("line".equals(targetType)) {
            // 台词点赞数实时统计，不回写
            countWrapper.eq(UserLike::getExtraId, extraId);
            return likeMapper.selectCount(countWrapper);
        }

        long total = likeMapper.selectCount(countWrapper);
        if ("opera".equals(targetType)) {
            Opera opera = operaMapper.selectById(targetId);
            opera.setLikeCount((int) total);
            opera.setUpdatedAt(LocalDateTime.now());
            operaMapper.updateById(opera);
        } else if ("post".equals(targetType)) {
            Post post = postMapper.selectById(targetId);
            post.setLikeCount((int) total);
            post.setUpdatedAt(LocalDateTime.now());
            postMapper.updateById(post);
        }
        return total;
    }
}
