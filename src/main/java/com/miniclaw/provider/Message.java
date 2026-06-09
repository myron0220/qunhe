package com.miniclaw.provider;

import java.util.List;

public record Message(
    Role role,
    String content,
    String toolCallId,
    String name,
    List<ToolCall> toolCalls   // non-null only for assistant messages that made tool calls
) {
    public enum Role { system, user, assistant, tool }

    public static Message system(String content) {
        return new Message(Role.system, content, null, null, null);
    }

    public static Message user(String content) {
        return new Message(Role.user, content, null, null, null);
    }

    public static Message assistant(String content) {
        return new Message(Role.assistant, content, null, null, null);
    }

    public static Message assistantWithToolCalls(List<ToolCall> calls) {
        return new Message(Role.assistant, null, null, null, List.copyOf(calls));
    }

    public static Message toolResult(String toolCallId, String toolName, String content) {
        return new Message(Role.tool, content, toolCallId, toolName, null);
    }

    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
}
