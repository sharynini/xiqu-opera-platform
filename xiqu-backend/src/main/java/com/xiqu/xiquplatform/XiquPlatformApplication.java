package com.xiqu.xiquplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

/**
 * 戏曲文化交流平台启动类
 * <p>
 * 排除 Security 的 UserDetailsServiceAutoConfiguration，
 * 避免启动时打印 "Using generated security password" 开发账号提示。
 * 项目使用自定义 JWT 拦截器做鉴权，Spring Security 仅保留密码加密和安全响应头能力。
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class XiquPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(XiquPlatformApplication.class, args);
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}