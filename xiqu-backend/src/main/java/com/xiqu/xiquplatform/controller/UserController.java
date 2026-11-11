package com.xiqu.xiquplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiqu.xiquplatform.dto.LoginRequest;
import com.xiqu.xiquplatform.dto.RegisterRequest;
import com.xiqu.xiquplatform.dto.UserProfileDTO;
import com.xiqu.xiquplatform.entity.User;
import com.xiqu.xiquplatform.service.CaptchaService;
import com.xiqu.xiquplatform.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户控制器
 * 处理用户注册、登录、兴趣管理等请求
 */
@Tag(name = "用户", description = "注册登录、令牌刷新、资料与兴趣设置")
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private CaptchaService captchaService;

    /**
     * 获取图形验证码（登录/注册前调用）
     */
    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "获取图形验证码")
    @GetMapping("/captcha")
    public ResponseEntity<Map<String, Object>> captcha() {
        CaptchaService.CaptchaResult result = captchaService.generate();
        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("uuid", result.uuid);
        resp.put("image", result.imageBase64);
        return ResponseEntity.ok(resp);
    }

    /**
     * 用户注册接口
     */
    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "注册")
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        if (!captchaService.verify(request.getCaptchaToken(), request.getCaptchaCode())) {
            return ResponseEntity.badRequest().body(createErrorResponse("验证码错误或已过期"));
        }
        User user = userService.register(
                request.getUsername().trim(),
                request.getPassword(),
                request.getEmail().trim());
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "注册成功，请登录");
        result.put("userInfo", UserProfileDTO.from(user));
        return ResponseEntity.ok(result);
    }

    /**
     * 用户登录接口
     */
    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "登录（返回 accessToken 与 refreshToken）")
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        if (!captchaService.verify(request.getCaptchaToken(), request.getCaptchaCode())) {
            return ResponseEntity.badRequest().body(createErrorResponse("验证码错误或已过期"));
        }
        Map<String, Object> result = userService.login(request.getUsername().trim(), request.getPassword());
        result.put("success", true);
        result.put("message", "登录成功");
        return ResponseEntity.ok(result);
    }

    /**
     * 使用 refresh token 换发新的 access token
     */
    @SecurityRequirements  // 公开接口，无需登录
    @Operation(summary = "刷新访问令牌")
    @PostMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refresh(@RequestBody Map<String, String> requestBody) {
        String refreshToken = requestBody.get("refreshToken");
        if (refreshToken == null || refreshToken.isEmpty()) {
            return ResponseEntity.badRequest().body(createErrorResponse("缺少 refreshToken"));
        }
        Map<String, Object> result = userService.refresh(refreshToken);
        result.put("success", true);
        return ResponseEntity.ok(result);
    }

    /**
     * 保存用户兴趣
     *
     * @param requestBody 包含 interests 数组
     * @return 操作结果
     */
    @Operation(summary = "保存兴趣剧种")
    @PostMapping("/interests")
    public ResponseEntity<Map<String, Object>> saveInterests(
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, List<String>> requestBody) {

        List<String> interests = requestBody.get("interests");

        if (interests == null || interests.isEmpty()) {
            return ResponseEntity.badRequest().body(createErrorResponse("请选择至少一个兴趣标签"));
        }

        try {
            userService.saveInterests(userId, interests);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "兴趣保存成功");
            result.put("interests", interests);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * 获取用户兴趣
     *
     * @param userId 用户ID（从Token中获取）
     * @return 兴趣列表
     */
    @Operation(summary = "获取兴趣剧种")
    @GetMapping("/interests")
    public ResponseEntity<Map<String, Object>> getInterests(@RequestAttribute("userId") Long userId) {
        try {
            List<String> interests = userService.getInterests(userId);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("interests", interests);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * 获取当前用户资料
     */
    @Operation(summary = "获取个人资料")
    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile(@RequestAttribute("userId") Long userId) {
        try {
            User user = userService.getProfile(userId);
            List<String> interests = userService.getInterests(userId);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("userInfo", UserProfileDTO.from(user));
            result.put("interests", interests);
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * 更新个人资料（昵称、简介）
     */
    @Operation(summary = "修改个人资料")
    @PutMapping("/profile")
    public ResponseEntity<Map<String, Object>> updateProfile(
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, String> requestBody) {
        try {
            User user = userService.updateProfile(
                    userId,
                    requestBody.get("nickname"),
                    requestBody.get("bio"),
                    null
            );
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "资料更新成功");
            result.put("userInfo", UserProfileDTO.from(user));
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * 上传/更新头像（Base64 或 URL）
     */
    @Operation(summary = "上传头像（Base64）")
    @PostMapping("/avatar")
    public ResponseEntity<Map<String, Object>> updateAvatar(
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, String> requestBody) {
        try {
            User user = userService.updateProfile(userId, null, null, requestBody.get("avatar"));
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "头像更新成功");
            result.put("userInfo", UserProfileDTO.from(user));
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * 修改用户名
     */
    @Operation(summary = "修改用户名")
    @PutMapping("/username")
    public ResponseEntity<Map<String, Object>> updateUsername(
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, String> requestBody) {
        try {
            Map<String, Object> result = userService.updateUsername(userId, requestBody.get("username"));
            result.put("success", true);
            result.put("message", "用户名修改成功");
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * 修改密码
     */
    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public ResponseEntity<Map<String, Object>> updatePassword(
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, String> requestBody) {
        try {
            userService.updatePassword(userId, requestBody.get("oldPassword"), requestBody.get("newPassword"));
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "密码修改成功");
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * 修改邮箱
     */
    @Operation(summary = "修改邮箱")
    @PutMapping("/email")
    public ResponseEntity<Map<String, Object>> updateEmail(
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, String> requestBody) {
        try {
            User user = userService.updateEmail(userId, requestBody.get("email"));
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "邮箱修改成功");
            result.put("userInfo", UserProfileDTO.from(user));
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * 注销账号
     */
    @Operation(summary = "注销账号")
    @DeleteMapping("/account")
    public ResponseEntity<Map<String, Object>> deleteAccount(
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, String> requestBody) {
        try {
            userService.deleteAccount(userId, requestBody.get("password"));
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "账号已注销");
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * 创建错误响应
     */
    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("message", message);
        return error;
    }
}
