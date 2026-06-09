package com.miniclaw.provider;

import java.util.List;

public record LLMResponse(
    String content,
    List<ToolCall> toolCalls,
    String finishReason,
    Usage usage
) {
    public record Usage(int inputTokens, int outputTokens) {}

    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }

    public static LLMResponse text(String content, Usage usage) {
        return new LLMResponse(content, List.of(), "stop", usage);
    }

    public static LLMResponse withToolCalls(List<ToolCall> calls, Usage usage) {
        return new LLMResponse("", calls, "tool_calls", usage);
    }
}
