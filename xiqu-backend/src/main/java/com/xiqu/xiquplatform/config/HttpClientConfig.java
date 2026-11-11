package com.xiqu.xiquplatform.config;

import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.core5.util.Timeout;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 服务专用 HttpClient
 * 全局共享连接池，配置连接/读取超时，避免每次请求新建客户端导致的资源浪费与线程悬挂
 */
@Configuration
public class HttpClientConfig {

    @Value("${deepseek.connect-timeout-seconds:10}")
    private int connectTimeoutSeconds;

    @Value("${deepseek.read-timeout-seconds:60}")
    private int readTimeoutSeconds;

    @Bean(name = "aiHttpClient", destroyMethod = "close")
    public CloseableHttpClient aiHttpClient() {
        PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager();
        connectionManager.setMaxTotal(50);
        connectionManager.setDefaultMaxPerRoute(20);

        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(Timeout.ofSeconds(connectTimeoutSeconds))
                .setResponseTimeout(Timeout.ofSeconds(readTimeoutSeconds))
                .build();

        return HttpClients.custom()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                .build();
    }
}
