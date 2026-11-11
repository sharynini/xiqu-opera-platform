package com.xiqu.xiquplatform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 登录请求
 */
public class LoginRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(max = 20, message = "用户名长度不能超过 20 个字符")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(max = 32, message = "密码长度不能超过 32 个字符")
    private String password;

    /** 验证码 uuid（先调 /captcha 获取） */
    @NotBlank(message = "请先获取验证码")
    private String captchaToken;

    /** 用户输入的验证码 */
    @NotBlank(message = "请输入验证码")
    @Size(min = 4, max = 4, message = "验证码为 4 位字符")
    private String captchaCode;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getCaptchaToken() { return captchaToken; }
    public void setCaptchaToken(String captchaToken) { this.captchaToken = captchaToken; }
    public String getCaptchaCode() { return captchaCode; }
    public void setCaptchaCode(String captchaCode) { this.captchaCode = captchaCode; }
}
