package com.xiqu.xiquplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiqu.xiquplatform.entity.User;

import java.util.List;
import java.util.Map;

/**
 * 用户服务接口
 */
public interface UserService extends IService<User> {

    /**
     * 用户注册
     *
     * @param username 用户名
     * @param password 密码
     * @param email    邮箱
     * @return 用户信息
     */
    User register(String username, String password, String email);

    /**
     * 用户登录
     *
     * @param username 用户名
     * @param password 密码
     * @return 包含 accessToken、refreshToken 和用户信息的Map
     */
    Map<String, Object> login(String username, String password);

    /**
     * 使用 refresh token 换发新的 access token
     *
     * @param refreshToken 仅 type=refresh 的 JWT 可通过校验
     * @return 包含 accessToken 的 Map
     */
    Map<String, Object> refresh(String refreshToken);

    /**
     * 保存用户兴趣
     *
     * @param userId    用户ID
     * @param interests 兴趣列表
     */
    void saveInterests(Long userId, List<String> interests);

    /**
     * 获取用户兴趣
     *
     * @param userId 用户ID
     * @return 兴趣列表
     */
    List<String> getInterests(Long userId);

    /**
     * 获取用户资料
     */
    User getProfile(Long userId);

    /**
     * 修改用户名，返回新 token
     */
    Map<String, Object> updateUsername(Long userId, String newUsername);

    /**
     * 修改密码
     */
    void updatePassword(Long userId, String oldPassword, String newPassword);

    /**
     * 修改邮箱
     */
    User updateEmail(Long userId, String newEmail);

    /**
     * 注销账号
     */
    void deleteAccount(Long userId, String password);

    /**
     * 更新个人资料（昵称、简介、头像）
     */
    User updateProfile(Long userId, String nickname, String bio, String avatar);
}
