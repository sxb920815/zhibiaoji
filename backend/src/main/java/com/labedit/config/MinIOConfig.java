package com.labedit.config;

import com.alibaba.fastjson2.JSONObject;
import com.labedit.service.SystemConfigService;
import io.minio.MinioClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * MinIO 配置管理器。
 * 从 SystemConfigService 读取已启用的 MINIO 配置，动态构建客户端。
 */
@Component
public class MinIOConfig {

    private static final Logger log = LoggerFactory.getLogger(MinIOConfig.class);

    private final SystemConfigService systemConfigService;

    private volatile MinioClient cachedClient;
    private volatile String cachedEndpoint;
    private volatile String cachedBucket;

    public MinIOConfig(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    public MinioClient getClient() {
        if (cachedClient == null) {
            synchronized (this) {
                if (cachedClient == null) {
                    loadConfig();
                }
            }
        }
        return cachedClient;
    }

    public String getEndpoint() {
        if (cachedEndpoint == null) {
            loadConfig();
        }
        return cachedEndpoint;
    }

    public String getBucket() {
        if (cachedBucket == null) {
            loadConfig();
        }
        return cachedBucket;
    }

    public void refresh() {
        synchronized (this) {
            cachedClient = null;
            cachedEndpoint = null;
            cachedBucket = null;
        }
    }

    private void loadConfig() {
        JSONObject config = systemConfigService.getActiveConfig("MINIO");
        if (config == null) {
            log.error("未找到已启用的 MINIO 配置");
            throw new RuntimeException("请先在后台配置并启用 MinIO");
        }

        String endpoint = config.getString("endpoint");
        String accessKey = config.getString("accessKey");
        String secretKey = config.getString("secretKey");
        String bucket = config.getString("bucket");

        this.cachedEndpoint = endpoint;
        this.cachedBucket = bucket;
        this.cachedClient = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();

        log.info("MinIO 客户端已初始化: endpoint={}, bucket={}", endpoint, bucket);
    }
}
