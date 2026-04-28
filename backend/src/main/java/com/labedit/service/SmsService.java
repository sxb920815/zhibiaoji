package com.labedit.service;

import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 短信服务 — 通过 Spug 推送助手发送验证码。
 * 从 SystemConfigService 读取已启用的 SMS 配置（url + name）。
 */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final SystemConfigService systemConfigService;

    /** phone -> {code, expireAt} */
    private final ConcurrentHashMap<String, CodeEntry> codeStore = new ConcurrentHashMap<>();

    public SmsService(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    public void sendCode(String phone) {
        JSONObject config = systemConfigService.getActiveConfig("SMS");
        if (config == null) {
            throw new RuntimeException("短信服务未配置");
        }

        String url = config.getString("url");
        String name = config.getString("name");

        if (url == null || url.isEmpty() || name == null || name.isEmpty()) {
            throw new RuntimeException("短信服务配置不完整");
        }

        // 生成6位验证码
        String code = String.format("%06d", (int) (Math.random() * 1000000));

        JSONObject body = new JSONObject();
        body.put("name", name);
        body.put("code", code);
        body.put("to", phone);
        body.put("number", "5");//5分钟有效期

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toJSONString()))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info("短信发送 phone={} resp={}", phone, response.body());

            // 存储验证码，5分钟有效
            codeStore.put(phone, new CodeEntry(code, Instant.now().plusSeconds(300)));

            // 清理过期条目
            codeStore.values().removeIf(e -> e.expireAt.isBefore(Instant.now()));

        } catch (Exception e) {
            log.error("短信发送失败 phone={}", phone, e);
            throw new RuntimeException("短信发送失败: " + e.getMessage());
        }
    }

    /**
     * 校验验证码：先检查后台配置的固定账号白名单，再检查短信验证码。
     */
    public boolean verifyCode(String phone, String code) {
        if (checkWhitelist(phone, code)) {
            return true;
        }
        CodeEntry entry = codeStore.get(phone);
        if (entry == null) return false;
        if (entry.expireAt.isBefore(Instant.now())) {
            codeStore.remove(phone);
            return false;
        }
        if (entry.code.equals(code)) {
            codeStore.remove(phone);
            return true;
        }
        return false;
    }

    /**
     * 检查是否为后台配置的固定登录账号。
     */
    private boolean checkWhitelist(String phone, String code) {
        JSONObject config = systemConfigService.getActiveConfig("LOGIN_WHITELIST");
        if (config == null) return false;
        String whitePhone = config.getString("phone");
        String whiteCode = config.getString("code");
        return phone.equals(whitePhone) && code.equals(whiteCode);
    }

    private static class CodeEntry {
        final String code;
        final Instant expireAt;

        CodeEntry(String code, Instant expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }
}
