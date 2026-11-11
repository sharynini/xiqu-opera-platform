package com.xiqu.xiquplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiqu.xiquplatform.dto.UserProfileDTO;
import com.xiqu.xiquplatform.entity.User;
import com.xiqu.xiquplatform.entity.UserInterest;
import com.xiqu.xiquplatform.entity.Comment;
import com.xiqu.xiquplatform.entity.Post;
import com.xiqu.xiquplatform.mapper.UserInterestMapper;
import com.xiqu.xiquplatform.mapper.UserMapper;
import com.xiqu.xiquplatform.mapper.CommentMapper;
import com.xiqu.xiquplatform.mapper.PostMapper;
import com.xiqu.xiquplatform.service.UserService;
import com.xiqu.xiquplatform.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户服务实现类
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserInterestMapper userInterestMapper;

    @Autowired
    private PostMapper postMapper;

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private com.xiqu.xiquplatform.service.LoginLockService loginLockService;

    @Override
    public User register(String username, String password, String email) {
        // 检查用户名是否已存在
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        if (userMapper.selectOne(wrapper) != null) {
            throw new RuntimeException("用户名已存在");
        }

        // 检查邮箱是否已存在
        wrapper.clear();
        wrapper.eq(User::getEmail, email);
        if (userMapper.selectOne(wrapper) != null) {
            throw new RuntimeException("邮箱已被注册");
        }

        // 创建用户
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setEmail(email);
        user.setNickname(username);
        user.setStatus(1);
        user.setRole("user");
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        userMapper.insert(user);
        return user;
    }

    @Override
    public Map<String, Object> login(String username, String password) {
        // 账号锁定前置检查（用户名大小写不敏感）
        if (loginLockService.isLocked(username)) {
            long remainMin = loginLockService.lockRemainingSeconds(username) / 60;
            throw new RuntimeException("账号已被锁定，请 " + Math.max(1, remainMin) + " 分钟后重试");
        }

        // 根据用户名查询用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);

        if (user == null) {
            // 用户不存在：仍计为失败，防止枚举
            loginLockService.recordFailure(username);
            throw new RuntimeException("用户名或密码错误");
        }

        // 验证密码
        if (!passwordEncoder.matches(password, user.getPassword())) {
            loginLockService.recordFailure(username);
            throw new RuntimeException("用户名或密码错误");
        }

        // 检查用户状态
        if (user.getStatus() != 1) {
            throw new RuntimeException("账号已被禁用");
        }

        // 登录成功：清锁 + 发双 Token
        loginLockService.recordSuccess(username);

        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), user.getUsername(), user.getRole());
        List<String> interests = getInterests(user.getId());

        Map<String, Object> result = new HashMap<>();
        result.put("accessToken", accessToken);
        result.put("refreshToken", refreshToken);
        // 兼容历史前端的 token 字段（逐步迁移到双 Token）
        result.put("token", accessToken);
        UserProfileDTO profile = UserProfileDTO.from(user);
        result.put("userInfo", profile);
        result.put("user", profile);
        result.put("interests", interests);
        result.put("hasInterests", !interests.isEmpty());

        return result;
    }

    @Override
    public Map<String, Object> refresh(String refreshToken) {
        if (!jwtUtil.isRefreshToken(refreshToken)) {
            throw new RuntimeException("Token 类型无效");
        }
        Long userId;
        try {
            userId = jwtUtil.getUserIdFromToken(refreshToken);
        } catch (Exception e) {
            throw new RuntimeException("Refresh Token 无效或已过期");
        }

        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            throw new RuntimeException("用户不存在或已注销");
        }

        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        // refresh token 本身不续期（无状态 JWT 不做黑名单，原 token 自然过期）
        Map<String, Object> result = new HashMap<>();
        result.put("accessToken", accessToken);
        return result;
    }

    @Override
    @Transactional
    public void saveInterests(Long userId, List<String> interests) {
        // 先删除用户原有的兴趣
        userInterestMapper.deleteByUserId(userId);

        // 批量插入新兴趣
        for (String interest : interests) {
            UserInterest userInterest = new UserInterest();
            userInterest.setUserId(userId);
            userInterest.setInterest(interest);
            userInterest.setCreatedAt(LocalDateTime.now());
            userInterestMapper.insert(userInterest);
        }
    }

    @Override
    public List<String> getInterests(Long userId) {
        return userInterestMapper.selectByUserId(userId);
    }

    @Override
    public User getProfile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            throw new RuntimeException("用户不存在或已注销");
        }
        return user;
    }

    @Override
    @Transactional
    public Map<String, Object> updateUsername(Long userId, String newUsername) {
        if (newUsername == null || newUsername.trim().isEmpty()) {
            throw new RuntimeException("用户名不能为空");
        }
        newUsername = newUsername.trim();
        if (newUsername.length() < 2 || newUsername.length() > 20) {
            throw new RuntimeException("用户名长度需在 2-20 个字符");
        }

        User user = getProfile(userId);

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, newUsername).ne(User::getId, userId);
        if (userMapper.selectOne(wrapper) != null) {
            throw new RuntimeException("用户名已被占用");
        }

        user.setUsername(newUsername);
        user.setNickname(newUsername);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userInfo", UserProfileDTO.from(user));
        return result;
    }

    @Override
    @Transactional
    public void updatePassword(Long userId, String oldPassword, String newPassword) {
        if (oldPassword == null || oldPassword.isEmpty()) {
            throw new RuntimeException("请输入原密码");
        }
        if (newPassword == null || newPassword.length() < 8 || !newPassword.matches("^(?=.*[a-zA-Z])(?=.*\\d).{8,32}$")) {
            throw new RuntimeException("新密码需同时包含字母和数字，长度 8-32 位");
        }

        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            throw new RuntimeException("用户不存在或已注销");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("原密码错误");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    @Transactional
    public User updateEmail(Long userId, String newEmail) {
        if (newEmail == null || newEmail.trim().isEmpty()) {
            throw new RuntimeException("邮箱不能为空");
        }
        newEmail = newEmail.trim();
        if (!newEmail.matches("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$")) {
            throw new RuntimeException("邮箱格式不正确");
        }

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getEmail, newEmail).ne(User::getId, userId);
        if (userMapper.selectOne(wrapper) != null) {
            throw new RuntimeException("邮箱已被注册");
        }

        User user = getProfile(userId);
        user.setEmail(newEmail);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return user;
    }

    @Override
    @Transactional
    public void deleteAccount(Long userId, String password) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("密码错误，无法注销账号");
        }

        user.setStatus(0);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);

        userInterestMapper.deleteByUserId(userId);

        LambdaQueryWrapper<Post> postWrapper = new LambdaQueryWrapper<>();
        postWrapper.eq(Post::getUserId, userId);
        List<Post> posts = postMapper.selectList(postWrapper);
        for (Post post : posts) {
            post.setStatus(0);
            post.setUpdatedAt(LocalDateTime.now());
            postMapper.updateById(post);
        }

        LambdaQueryWrapper<Comment> commentWrapper = new LambdaQueryWrapper<>();
        commentWrapper.eq(Comment::getUserId, userId);
        List<Comment> comments = commentMapper.selectList(commentWrapper);
        for (Comment comment : comments) {
            comment.setStatus(0);
            comment.setUpdatedAt(LocalDateTime.now());
            commentMapper.updateById(comment);
        }
    }

    @Override
    @Transactional
    public User updateProfile(Long userId, String nickname, String bio, String avatar) {
        User user = getProfile(userId);
        // 昵称始终与用户名保持一致，忽略前端传入的昵称
        user.setNickname(user.getUsername());
        if (bio != null) {
            user.setBio(bio.trim());
        }
        if (avatar != null && !avatar.trim().isEmpty()) {
            // 头像不限制大小，数据库 avatar 字段为 MEDIUMTEXT
            user.setAvatar(avatar.trim());
        }
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return user;
    }
}
