package com.labedit.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;

/**
 * AI图片理解服务。
 * 从 SystemConfigService 读取已启用的 AI_MODEL 配置，支持动态切换。
 */
@Service
public class AIService {

    private static final Logger log = LoggerFactory.getLogger(AIService.class);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(java.time.Duration.ofSeconds(10))
            .build();
    private final SystemConfigService systemConfigService;

    public AIService(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    /**
     * 分析图片内容，返回结构化文本。
     * 如果模型不支持图片识别，则只发送文本提示。
     */
    public String analyzeImage(byte[] imageBytes, String prompt) {
        JSONObject config = systemConfigService.getActiveConfig("AI_MODEL");
        if (config == null) {
            log.warn("AI服务未配置，返回模拟数据");
            return simulateAnalysis(prompt);
        }

        String apiKey = config.getString("apiKey");
        String apiUrl = config.getString("apiUrl");
        String model = config.getString("model");
        boolean vision = "true".equals(config.getString("vision"));

        if (apiKey == null || apiKey.isEmpty() || apiUrl == null || apiUrl.isEmpty()) {
            log.warn("AI服务配置不完整，返回模拟数据");
            return simulateAnalysis(prompt);
        }

        try {
            JSONObject requestBody = new JSONObject();
            requestBody.put("model", model != null ? model : "gpt-4o");

            JSONArray messages = new JSONArray();
            JSONObject userMessage = new JSONObject();
            userMessage.put("role", "user");

            if (vision && imageBytes != null && imageBytes.length > 0) {
                // 视觉模型：发送图片 + 文本
                String base64Image = Base64.getEncoder().encodeToString(imageBytes);
                String dataUrl = "data:image/jpeg;base64," + base64Image;

                JSONArray content = new JSONArray();
                JSONObject textPart = new JSONObject();
                textPart.put("type", "text");
                textPart.put("text", prompt);
                content.add(textPart);

                JSONObject imagePart = new JSONObject();
                imagePart.put("type", "image_url");
                JSONObject imageUrl = new JSONObject();
                imageUrl.put("url", dataUrl);
                imagePart.put("image_url", imageUrl);
                content.add(imagePart);

                userMessage.put("content", content);
            } else {
                userMessage.put("content", prompt);
            }
            messages.add(userMessage);
            requestBody.put("messages", messages);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody.toJSONString()))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info("AI API status={}, body={}", response.statusCode(), response.body());

            JSONObject json = JSON.parseObject(response.body());
            if (json == null) {
                throw new RuntimeException("AI返回数据解析失败，请检查API地址和Key是否正确");
            }

            if (json.containsKey("error")) {
                JSONObject error = json.getJSONObject("error");
                throw new RuntimeException("AI API错误: " + error.getString("message"));
            }

            return json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");

        } catch (Exception e) {
            log.error("AI分析图片失败", e);
            throw new RuntimeException("AI分析图片失败: " + e.getMessage());
        }
    }

    /**
     * 根据项目标签信息，让AI识别图片内容并映射到各标签。
     */
    public String analyzeAndMapTags(byte[] imageBytes, String tagNames) {
        String prompt = String.format(
                "请仔细分析这张图片，提取与以下标签相关的信息：" +
                "【%s】。请直接返回纯JSON对象，不要包含任何其他文字、解释或markdown代码块。" +
                "格式示例：{\"标签名1\":\"内容1\",\"标签名2\":\"内容2\"}", tagNames);
        String raw = analyzeImage(imageBytes, prompt);
        // 提取JSON：去除markdown代码块和前后空白
        return extractJson(raw);
    }

    /**
     * 从AI返回中提取纯JSON。处理常见的包装情况：
     * ```json {...} ```、``` {...} ```、或前后附带说明文字。
     */
    private String extractJson(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        // 去除markdown代码块
        if (trimmed.startsWith("```")) {
            int start = trimmed.indexOf("\n");
            if (start < 0) start = 3;
            else start = start + 1;
            int end = trimmed.lastIndexOf("```");
            if (end > start) trimmed = trimmed.substring(start, end).trim();
            else trimmed = trimmed.substring(start).trim();
        }
        // 如果以 [ 开头（JSON数组），保留整个数组
        if (trimmed.startsWith("[")) {
            int lastBracket = trimmed.lastIndexOf("]");
            if (lastBracket > 0) {
                trimmed = trimmed.substring(0, lastBracket + 1);
            }
            return trimmed;
        }
        // 如果不是以 { 开头，尝试找到第一个 { 和最后一个 }
        if (!trimmed.startsWith("{")) {
            int firstBrace = trimmed.indexOf("{");
            int lastBrace = trimmed.lastIndexOf("}");
            if (firstBrace >= 0 && lastBrace > firstBrace) {
                trimmed = trimmed.substring(firstBrace, lastBrace + 1);
            }
        }
        return trimmed;
    }

    /**
     * 分析文本内容，提取日期和标签值（用于批量导入）。
     * 如果AI未配置，使用正则表达式兜底。
     * @return JSON数组字符串，格式：[{"date":"2024-01-15","values":{"标签1":"值1","标签2":"值2"}},...]
     */
    public String analyzeImportText(String text, String tagNames) {
        JSONObject config = systemConfigService.getActiveConfig("AI_MODEL");
        if (config == null) {
            log.warn("AI服务未配置，使用正则兜底");
            return simulateImportAnalysis(text, tagNames);
        }

        String apiKey = config.getString("apiKey");
        String apiUrl = config.getString("apiUrl");
        String model = config.getString("model");

        if (apiKey == null || apiKey.isEmpty() || apiUrl == null || apiUrl.isEmpty()) {
            log.warn("AI服务配置不完整，使用正则兜底");
            return simulateImportAnalysis(text, tagNames);
        }

        int currentYear = java.time.LocalDate.now().getYear();
        String prompt = String.format(
            "你是一个数据提取助手。请分析以下文本，提取每条记录的日期和标签值。"
            + "项目标签为：【%s】。\n"
            + "请返回纯JSON数组（不要markdown代码块），格式如下：\n"
            + "[{\"date\":\"%d-01-15\",\"values\":{\"标签1\":\"值1\",\"标签2\":\"值2\"}}, ...]\n"
            + "规则：1. 日期格式统一为yyyy-MM-dd，如果文本中没有年份，默认使用%d年；"
            + "2. 只提取与上述项目标签相关的值，忽略其他内容；"
            + "3. 每条记录必须包含date字段，values中的键必须严格使用给定的标签名；"
            + "4. 如果某条记录无法识别日期，date填\"unknown\"。\n\n待分析文本：\n%s",
            tagNames, currentYear, currentYear, text);

        try {
            log.info(">>> AI请求开始, model={}, textLength={}", model, text.length());
            long t1 = System.currentTimeMillis();

            JSONObject requestBody = new JSONObject();
            requestBody.put("model", model != null ? model : "gpt-4o");
            requestBody.put("enable_thinking", false);
            requestBody.put("temperature", 0.1);
            requestBody.put("max_tokens", 4096);

            JSONArray messages = new JSONArray();
            JSONObject userMessage = new JSONObject();
            userMessage.put("role", "user");
            userMessage.put("content", prompt);
            messages.add(userMessage);
            requestBody.put("messages", messages);

            String reqJson = requestBody.toJSONString();
            log.info(">>> AI请求体(前200字符): {}", reqJson.length() > 200 ? reqJson.substring(0, 200) : reqJson);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .timeout(java.time.Duration.ofSeconds(120))
                    .POST(HttpRequest.BodyPublishers.ofString(reqJson))
                    .build();

            long t2 = System.currentTimeMillis();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            long t3 = System.currentTimeMillis();
            log.info(">>> AI HTTP耗时: {}ms, status={}", t3 - t2, response.statusCode());

            JSONObject json = JSON.parseObject(response.body());
            long t4 = System.currentTimeMillis();
            log.info(">>> JSON解析耗时: {}ms", t4 - t3);
            if (json == null) {
                throw new RuntimeException("AI返回数据解析失败");
            }
            if (json.containsKey("error")) {
                JSONObject error = json.getJSONObject("error");
                throw new RuntimeException("AI API错误: " + error.getString("message"));
            }

            String content = json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");
            String result = extractJson(content);
            long t5 = System.currentTimeMillis();
            log.info(">>> 总耗时: {}ms (HTTP:{}ms, JSON解析:{}ms, 其他:{}ms)",
                    t5 - t1, t3 - t2, t4 - t3, t5 - t4 + t2 - t1);
            return result;

        } catch (Exception e) {
            log.error("AI分析文本失败，回退到正则兜底", e);
            return simulateImportAnalysis(text, tagNames);
        }
    }

    private String simulateImportAnalysis(String text, String tagNames) {
        // 使用正则表达式兜底提取
        String[] tags = tagNames.split("[，,]");
        StringBuilder json = new StringBuilder("[");
        String[] lines = text.split("[\\r\\n]+");
        boolean first = true;

        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            // 尝试匹配日期：yyyy-MM-dd, yyyy/MM/dd, MM-dd, M月d日
            String date = null;
            java.util.regex.Matcher dateMatcher = java.util.regex.Pattern
                .compile("(\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}|\\d{1,2}[-/]\\d{1,2}|\\d{1,2}月\\d{1,2}日)")
                .matcher(line);
            if (dateMatcher.find()) {
                date = dateMatcher.group(1);
                // 统一为 yyyy-MM-dd
                date = date.replace("/", "-").replace("月", "-").replace("日", "");
                if (date.length() == 5) { // MM-dd
                    date = java.time.LocalDate.now().getYear() + "-" + date;
                }
            } else {
                date = "unknown";
            }

            StringBuilder values = new StringBuilder("{");
            boolean firstTag = true;
            for (String tag : tags) {
                String tagTrim = tag.trim();
                if (tagTrim.isEmpty()) continue;
                // 匹配: 标签名:值 或 标签名：值
                java.util.regex.Matcher tagMatcher = java.util.regex.Pattern
                    .compile(java.util.regex.Pattern.quote(tagTrim) + "[：:]\\s*(\\S+)")
                    .matcher(line);
                if (!firstTag) values.append(", ");
                if (tagMatcher.find()) {
                    values.append("\"").append(tagTrim).append("\":\"").append(tagMatcher.group(1)).append("\"");
                } else {
                    values.append("\"").append(tagTrim).append("\":\"\"");
                }
                firstTag = false;
            }
            values.append("}");

            if (!first) json.append(", ");
            json.append("{\"date\":\"").append(date).append("\",\"values\":").append(values).append("}");
            first = false;
        }
        json.append("]");
        return json.toString();
    }

    private String simulateAnalysis(String prompt) {
        if (prompt.contains("标签")) {
            StringBuilder sb = new StringBuilder("{");
            String tags = prompt.substring(prompt.indexOf("【") + 1, prompt.indexOf("】"));
            String[] tagArray = tags.split("[，,]");
            for (int i = 0; i < tagArray.length; i++) {
                if (i > 0) sb.append(", ");
                sb.append("\"").append(tagArray[i].trim()).append("\": \"").append("模拟识别内容").append("\"");
            }
            sb.append("}");
            return sb.toString();
        }
        return "模拟识别结果";
    }
}
