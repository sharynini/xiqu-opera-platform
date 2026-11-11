package com.xiqu.xiquplatform.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 图形验证码服务
 * <p>
 * 设计：
 * - 原生 Java Graphics2D 绘制，零外部依赖；
 * - 4 位随机字符（剔除易混淆的 O/0/1/l/I），120x40 像素，带干扰线；
 * - 存 Caffeine，TTL 5 分钟，一次性使用（校验后立即删除）；
 * - 接口：生成返回 {uuid, imageBase64}；校验接受 {uuid, input}。
 */
@Service
public class CaptchaService {

    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final int CODE_LENGTH = 4;
    private static final String ALLOWED_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";

    private final Random random = new Random();

    private final Cache<String, String> captchaCache = Caffeine.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .maximumSize(10_000)
            .build();

    /**
     * 生成验证码图片，返回 Base64（含前缀 data:image/png;base64,）
     * 同时返回 uuid 用于后续校验
     */
    public CaptchaResult generate() {
        String code = randomCode(CODE_LENGTH);
        String uuid = UUID.randomUUID().toString();
        captchaCache.put(uuid, code);
        String imageBase64 = "data:image/png;base64," + imageToBase64(draw(code));
        return new CaptchaResult(uuid, imageBase64);
    }

    /**
     * 校验验证码（不区分大小写，校验后立即删除）
     *
     * @return true=校验成功
     */
    public boolean verify(String uuid, String userInput) {
        if (uuid == null || userInput == null) {
            return false;
        }
        String expected = captchaCache.asMap().remove(uuid);
        if (expected == null) {
            return false;
        }
        return expected.equalsIgnoreCase(userInput.trim());
    }

    private String randomCode(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(ALLOWED_CHARS.charAt(random.nextInt(ALLOWED_CHARS.length())));
        }
        return sb.toString();
    }

    private BufferedImage draw(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            // 背景
            g.setColor(new Color(250, 250, 250));
            g.fillRect(0, 0, WIDTH, HEIGHT);

            // 干扰线
            for (int i = 0; i < 6; i++) {
                g.setColor(randomColor(200, 230));
                g.drawLine(random.nextInt(WIDTH), random.nextInt(HEIGHT),
                        random.nextInt(WIDTH), random.nextInt(HEIGHT));
            }

            // 字符
            g.setFont(new Font("Arial", Font.BOLD, 28));
            for (int i = 0; i < code.length(); i++) {
                g.setColor(randomColor(30, 130));
                // 每个字符有轻微 Y 偏移
                int x = 10 + i * 25;
                int y = 28 + random.nextInt(6) - 3;
                g.drawString(String.valueOf(code.charAt(i)), x, y);
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    private Color randomColor(int min, int max) {
        return new Color(
                min + random.nextInt(max - min),
                min + random.nextInt(max - min),
                min + random.nextInt(max - min));
    }

    private String imageToBase64(BufferedImage image) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (IOException e) {
            throw new RuntimeException("验证码图片生成失败", e);
        }
    }

    public static final class CaptchaResult {
        public final String uuid;
        public final String imageBase64;

        public CaptchaResult(String uuid, String imageBase64) {
            this.uuid = uuid;
            this.imageBase64 = imageBase64;
        }
    }
}
