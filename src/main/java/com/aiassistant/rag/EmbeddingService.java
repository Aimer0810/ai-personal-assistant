package com.aiassistant.rag;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.*;

/**
 * 调用 OpenAI 兼容的 embedding API（默认阿里百炼 text-embedding-v3）。
 * 单文本与批量都支持。
 */
@Service
public class EmbeddingService {
    private static final Logger log = LoggerFactory.getLogger(EmbeddingService.class);
    private static final int BATCH_SIZE = 10; // 阿里百炼单次最多 10 条

    private final WebClient client;
    private final String model;
    private final int dimensions;
    private final boolean enabled;

    public EmbeddingService(@Value("${embedding.provider.base-url}") String baseUrl,
                            @Value("${embedding.provider.api-key:}") String apiKey,
                            @Value("${embedding.provider.model}") String model,
                            @Value("${embedding.provider.dimensions}") int dimensions) {
        this.model = model;
        this.dimensions = dimensions;
        this.enabled = apiKey != null && !apiKey.isBlank();
        WebClient.Builder builder = WebClient.builder().baseUrl(baseUrl);
        if (enabled) {
            builder.defaultHeader("Authorization", "Bearer " + apiKey);
        }
        this.client = builder.build();
        if (!enabled) {
            log.warn("EmbeddingService disabled - EMBEDDING_API_KEY/DASHSCOPE_API_KEY not configured");
        }
    }

    public boolean isEnabled() { return enabled; }
    public int getDimensions() { return dimensions; }
    public String getModel() { return model; }

    /** 单个文本 → 向量；失败抛异常 */
    public float[] embedOne(String text) {
        List<float[]> r = embedBatch(List.of(text));
        return r.get(0);
    }

    /** 批量文本 → 向量（自动分批） */
    public List<float[]> embedBatch(List<String> texts) {
        if (!enabled) throw new IllegalStateException("Embedding 未启用，请配置 EMBEDDING_API_KEY");
        List<float[]> all = new ArrayList<>(texts.size());
        for (int i = 0; i < texts.size(); i += BATCH_SIZE) {
            List<String> sub = texts.subList(i, Math.min(i + BATCH_SIZE, texts.size()));
            all.addAll(callApi(sub));
        }
        return all;
    }

    private List<float[]> callApi(List<String> texts) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("input", texts);
        body.put("dimensions", dimensions);
        body.put("encoding_format", "float");
        try {
            JsonNode resp = client.post()
                    .uri("/embeddings")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .timeout(Duration.ofSeconds(30))
                    .block();
            if (resp == null || !resp.has("data")) {
                throw new RuntimeException("Embedding 返回为空: " + resp);
            }
            List<float[]> out = new ArrayList<>(texts.size());
            // 按 index 排序确保顺序与输入一致
            List<JsonNode> sorted = new ArrayList<>();
            resp.get("data").forEach(sorted::add);
            sorted.sort(Comparator.comparingInt(n -> n.path("index").asInt()));
            for (JsonNode n : sorted) {
                JsonNode embArr = n.get("embedding");
                float[] vec = new float[embArr.size()];
                for (int j = 0; j < embArr.size(); j++) vec[j] = (float) embArr.get(j).asDouble();
                out.add(vec);
            }
            return out;
        } catch (Exception e) {
            log.error("Embedding API call failed: {}", e.getMessage());
            throw new RuntimeException("Embedding 调用失败: " + e.getMessage(), e);
        }
    }
}
