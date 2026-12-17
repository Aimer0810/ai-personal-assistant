package com.aiassistant.tool.impl;

import com.aiassistant.agent.AgentContextHolder;
import com.aiassistant.rag.KnowledgeChunkStore;
import com.aiassistant.rag.KnowledgeService;
import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolResult;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class KnowledgeSearchTool implements Tool {
    private final KnowledgeService knowledgeService;

    public KnowledgeSearchTool(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @Override
    public String name() { return "knowledge_search"; }

    @Override
    public String description() {
        return "在用户上传的个人知识库（笔记/PDF/Markdown）中检索相关内容。"
             + "当用户询问与自己上传文档相关的问题、或需要查询专属资料时使用。"
             + "返回若干最相关的文档片段，包含文件名与匹配度。";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Map.of(
                "query", Map.of(
                        "type", "string",
                        "description", "要在知识库中检索的问题或关键词，用自然语言"
                ),
                "top_k", Map.of(
                        "type", "integer",
                        "description", "返回片段数量，默认 5，最大 10"
                )
        ));
        schema.put("required", List.of("query"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        Long userId = AgentContextHolder.getUserId();
        if (userId == null) {
            return ToolResult.fail("无用户上下文", "知识库检索需要登录用户");
        }
        Object q = args.get("query");
        if (!(q instanceof String) || ((String) q).isBlank()) {
            return ToolResult.fail("query 不能为空", "请提供检索关键词");
        }
        int k = 5;
        Object kArg = args.get("top_k");
        if (kArg instanceof Number n) k = Math.max(1, Math.min(10, n.intValue()));

        try {
            List<KnowledgeChunkStore.Hit> hits = knowledgeService.retrieve(userId, (String) q, k);
            if (hits.isEmpty()) {
                return ToolResult.ok("（知识库中未找到相关内容）", "知识库无匹配结果");
            }
            StringBuilder sb = new StringBuilder();
            sb.append("从你的知识库中找到 ").append(hits.size()).append(" 段相关内容：\n\n");
            for (int i = 0; i < hits.size(); i++) {
                KnowledgeChunkStore.Hit h = hits.get(i);
                sb.append("【片段 ").append(i + 1)
                  .append(" · ").append(h.filename())
                  .append(" · 匹配度 ").append(String.format("%.2f", h.score()))
                  .append("】\n")
                  .append(h.content().trim()).append("\n\n");
            }
            String preview = "已从知识库检索 " + hits.size() + " 个片段";
            return ToolResult.ok(sb.toString().trim(), preview);
        } catch (Exception e) {
            return ToolResult.fail("知识库检索失败: " + e.getMessage(), "检索出错");
        }
    }
}
