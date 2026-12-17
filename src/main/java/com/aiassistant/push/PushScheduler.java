package com.aiassistant.push;

import com.aiassistant.agent.ModelClient;
import com.aiassistant.entity.SubscriptionEntity;
import com.aiassistant.tool.impl.WebSearchTool;
import com.aiassistant.tool.ToolResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.*;

@Component
@EnableScheduling
public class PushScheduler {
    private static final Logger log = LoggerFactory.getLogger(PushScheduler.class);
    private final SubscriptionService subscriptionService;
    private final WebSearchTool searchTool;
    private final ModelClient modelClient;
    private final ObjectMapper mapper;
    private final WebClient bochaClient;

    public PushScheduler(SubscriptionService subscriptionService,
                         WebSearchTool searchTool, ModelClient modelClient,
                         ObjectMapper mapper,
                         @Value("${search.bocha.api-key:}") String bochaApiKey) {
        this.subscriptionService = subscriptionService;
        this.searchTool = searchTool;
        this.modelClient = modelClient;
        this.mapper = mapper;
        this.bochaClient = WebClient.builder()
                .baseUrl("https://api.bochaai.com")
                .defaultHeader("Authorization", "Bearer " + bochaApiKey)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    // Daily push at 8:00 AM
    @Scheduled(cron = "0 0 8 * * *")
    public void pushUpdates() {
        doPushUpdates();
    }

    /** 手动触发推送（通过 Controller 调用，异步执行） */
    @Async
    public void pushUpdatesAsync() {
        doPushUpdates();
    }

    private void doPushUpdates() {
        List<SubscriptionEntity> subs = subscriptionService.listAllEnabled();
        if (subs.isEmpty()) return;

        log.info("Push scheduler running for {} subscriptions", subs.size());

        for (SubscriptionEntity sub : subs) {
            try {
                // 1. 搜索真实文章
                List<Map<String, String>> articles = fetchArticles(sub.getTopic());

                // 2. 生成 AI 摘要作为卡片预览
                String searchContent = formatArticlesForAI(articles);
                String summary = generateSummary(sub.getTopic(), searchContent);

                // 3. 保存摘要 + 文章列表
                String articlesJson = mapper.writeValueAsString(articles);
                subscriptionService.saveSummary(sub.getUserId(), sub.getTopic(), summary, articlesJson);
                log.info("Push generated for user={} topic={}, articles={}", sub.getUserId(), sub.getTopic(), articles.size());

            } catch (Exception e) {
                log.warn("Push failed for topic {}: {}", sub.getTopic(), e.getMessage());
            }
        }
    }

    /** 已知的高质量新闻来源域名关键词 */
    private static final List<String> NEWS_DOMAINS = List.of(
            "36kr", "ithome", "sina", "sohu", "163", "qq.com", "baidu", "zhihu",
            "bilibili", "csdn", "cnblogs", "jianshu", "juejin", "infoq", "oschina",
            "ifeng", "people", "xinhuanet", "chinanews", "thepaper", "jiemian",
            "techcrunch", "theverge", "arstechnica", "wired", "engadget", "techradar",
            "reuters", "bloomberg", "bbc", "cnn", "nytimes", "guardian",
            "geekpark", "pingwest", "leiphone", "zaobao", "fromgeek", "aijie"
    );

    /** 调用博查搜索 API 获取高质量新闻文章 */
    private List<Map<String, String>> fetchArticles(String topic) {
        try {
            // 搜索词加上日期限定
            String today = java.time.LocalDate.now().toString();
            String query = topic + " 最新新闻 " + today;

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("query", query);
            body.put("count", 20);  // 搜索更多，精选 5 条
            body.put("summary", true);
            body.put("freshness", "noLimit");

            String resp = bochaClient.post()
                    .uri("/v1/web-search")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(10))
                    .block();

            JsonNode root = mapper.readTree(resp);
            JsonNode data = root.get("data");
            if (data == null) return List.of();
            JsonNode webPages = data.get("webPages");
            if (webPages == null || !webPages.has("value")) return List.of();

            JsonNode results = webPages.get("value");

            // 收集所有候选文章并打分
            List<ScoredArticle> candidates = new ArrayList<>();
            for (JsonNode item : results) {
                String title = item.get("name").asText();
                String snippet = item.has("summary") && !item.get("summary").asText().isEmpty()
                        ? item.get("summary").asText()
                        : item.has("snippet") ? item.get("snippet").asText() : "";
                String url = item.has("url") ? item.get("url").asText() : "";

                if (title == null || title.isBlank()) continue;
                if (snippet == null || snippet.length() < 30) continue;
                if (isKeywordStuffing(snippet)) continue;

                int score = scoreArticle(title, snippet, url);
                if (score > 0) {
                    if (snippet.length() > 300) snippet = snippet.substring(0, 300) + "...";
                    candidates.add(new ScoredArticle(score, title, snippet, url));
                }
            }

            // 按分数降序排列
            candidates.sort((a, b) -> b.score - a.score);

            // 去重：同域名 + 相似标题的只保留一条
            List<Map<String, String>> articles = new ArrayList<>();
            java.util.Set<String> seenUrls = new java.util.HashSet<>();
            java.util.Set<String> seenTitles = new java.util.HashSet<>();
            for (ScoredArticle sa : candidates) {
                if (articles.size() >= 5) break;
                // URL 去重（去掉 m.xxx.com 和 xxx.com 的重复）
                String normalizedUrl = sa.url.replaceAll("https?://m\\.", "https://");
                if (!seenUrls.add(normalizedUrl)) continue;
                // 标题去重（前20字相同视为重复）
                String titleKey = sa.title.length() > 20 ? sa.title.substring(0, 20) : sa.title;
                if (!seenTitles.add(titleKey)) continue;

                Map<String, String> article = new LinkedHashMap<>();
                article.put("title", sa.title);
                article.put("snippet", sa.snippet);
                article.put("url", sa.url);
                articles.add(article);
            }
            return articles;
        } catch (Exception e) {
            log.warn("Bocha search failed for topic {}: {}", topic, e.getMessage());
            return List.of();
        }
    }

    /** 给文章打质量分（越高越好，0 = 过滤掉） */
    private int scoreArticle(String title, String snippet, String url) {
        int score = 50;  // 基础分

        // 1. 标题或 URL 包含今天的日期 → 大幅加分
        String today = java.time.LocalDate.now().toString();
        String yesterday = java.time.LocalDate.now().minusDays(1).toString();
        if (title.contains(today) || title.contains(yesterday)) score += 30;
        String currentYear = String.valueOf(java.time.Year.now().getValue());
        if (title.matches(".*" + currentYear + "[年/-].*")) score += 10;

        // 2. URL 来自已知新闻源 → 加分
        String urlLower = url.toLowerCase();
        for (String domain : NEWS_DOMAINS) {
            if (urlLower.contains(domain)) { score += 20; break; }
        }

        // 3. 标题包含 "新闻""资讯""报道""发布" 等新闻特征词 → 加分
        if (title.matches(".*(新闻|资讯|报道|发布|推出|宣布|曝光|揭秘|解读|汇总).*")) score += 10;

        // 4. 摘要有实质内容（长度适中）→ 加分
        if (snippet.length() > 80 && snippet.length() < 300) score += 10;

        // 5. 标题过短或像列表页 → 减分
        if (title.length() < 10) score -= 20;
        if (title.matches(".*(列表|大全|合集|导航|目录|sitemap).*")) score -= 30;

        // 6. 标题全是英文而主题是中文 → 减分
        boolean titleIsEnglish = title.matches(".*[a-zA-Z]{5,}.*") && !title.matches(".*[\\u4e00-\\u9fa5].*");
        if (titleIsEnglish) score -= 15;

        // 7. snippet 太短 → 减分
        if (snippet.length() < 50) score -= 10;

        return Math.max(score, 0);
    }

    private record ScoredArticle(int score, String title, String snippet, String url) {}

    private String formatArticlesForAI(List<Map<String, String>> articles) {
        if (articles.isEmpty()) return "搜索未返回结果";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < articles.size(); i++) {
            Map<String, String> a = articles.get(i);
            sb.append(i + 1).append(". ").append(a.get("title")).append("\n");
            String snippet = a.get("snippet");
            if (snippet != null && !snippet.isEmpty()) sb.append(snippet).append("\n");
            sb.append("\n");
        }
        String text = sb.toString();
        return text.length() > 1500 ? text.substring(0, 1500) : text;
    }

    /** 检测关键词堆砌：同一短语重复出现多次，或内容过于简短重复 */
    private boolean isKeywordStuffing(String text) {
        if (text == null || text.length() < 30) return true;
        // 将文本按标点和换行分割成句子
        String[] parts = text.split("[,，。.\\n;；]");
        if (parts.length < 2) return false;
        java.util.Set<String> unique = new java.util.LinkedHashSet<>();
        int duplicates = 0;
        for (String p : parts) {
            String trimmed = p.trim();
            if (trimmed.length() < 4) continue;
            if (!unique.add(trimmed)) duplicates++;
        }
        // 如果重复句子超过 40%，认为是关键词堆砌
        int total = unique.size() + duplicates;
        return total > 3 && duplicates > total * 0.4;
    }

    private String generateSummary(String topic, String searchContent) {
        try {
            List<Map<String, Object>> messages = new ArrayList<>();
            Map<String, Object> sysMsg = new LinkedHashMap<>();
            sysMsg.put("role", "system");
            sysMsg.put("content", "你是一个信息摘要助手。根据搜索结果，用2-3句话生成简洁的摘要（50字以内），重点突出最新和最相关的信息。");
            messages.add(sysMsg);

            Map<String, Object> userMsg = new LinkedHashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", "主题：" + topic + "\n\n搜索结果：\n" + searchContent + "\n\n请生成摘要：");
            messages.add(userMsg);

            ModelClient.RawResponse aiResp = modelClient.chat(messages, Collections.emptyList()).block();
            return aiResp != null && aiResp.content != null ? aiResp.content.trim() : "暂无法生成摘要";
        } catch (Exception e) {
            return "暂无法生成摘要";
        }
    }
}
