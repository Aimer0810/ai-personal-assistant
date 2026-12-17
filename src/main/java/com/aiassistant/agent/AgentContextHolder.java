package com.aiassistant.agent;

/**
 * Agent 工具执行期间的轻量上下文。
 * ReActLoop 在每次 Tool.execute 前 set，执行完后 clear。
 * Tool 内部通过 AgentContextHolder.getUserId() 取当前用户。
 */
public final class AgentContextHolder {
    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();

    public static void setUserId(Long userId) {
        if (userId == null) USER_ID.remove();
        else USER_ID.set(userId);
    }

    public static Long getUserId() {
        return USER_ID.get();
    }

    public static void clear() {
        USER_ID.remove();
    }

    private AgentContextHolder() {}
}
