package com.aiassistant.controller;

import com.aiassistant.agent.AgentContextHolder;
import com.aiassistant.dto.ToolDefinition;
import com.aiassistant.security.CurrentUser;
import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolRegistry;
import com.aiassistant.tool.ToolResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 直接调用单个工具的 REST 接口（不走 agent loop）。
 * 供"工具页面"使用：搜索 / 计算 / 天气 等。
 */
@RestController
@RequestMapping("/api/tools")
public class ToolController {
    private final ToolRegistry registry;
    private final CurrentUser currentUser;

    public ToolController(ToolRegistry registry, CurrentUser currentUser) {
        this.registry = registry;
        this.currentUser = currentUser;
    }

    /** 列出所有可用工具定义 */
    @GetMapping
    public List<ToolDefinition> listTools() {
        return registry.getAll().stream()
                .map(tool -> new ToolDefinition(tool.name(), tool.description(), tool.parameters()))
                .toList();
    }

    /** 调用指定工具 */
    @PostMapping("/{name}/invoke")
    public ResponseEntity<?> invoke(@PathVariable String name, @RequestBody(required = false) Map<String, Object> args) {
        Tool tool;
        try { tool = registry.get(name); }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "未知工具: " + name));
        }
        try {
            // 注入用户上下文（knowledge_search 等需要）
            AgentContextHolder.setUserId(currentUser.requireId());
            ToolResult result = tool.execute(args == null ? Map.of() : args);
            return ResponseEntity.ok(Map.of(
                    "success", result.success(),
                    "content", result.content() == null ? "" : result.content(),
                    "displayText", result.displayText() == null ? "" : result.displayText()
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        } finally {
            AgentContextHolder.clear();
        }
    }
}
