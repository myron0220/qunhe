package com.miniclaw;

import com.miniclaw.provider.*;
import com.miniclaw.tool.*;
import java.util.*;

/**
 * 核心协调器：维护对话上下文，执行 agent loop（LLM → tool calls → LLM → …）。
 */
public class MiniClaw {

    private static final int MAX_TOOL_ITERATIONS = 10;
    private static final String DEFAULT_SYSTEM = """
        You are MiniClaw, a helpful AI assistant with access to tools.
        Think step by step. When you need to use a tool, call it.
        After receiving tool results, synthesize them into a clear answer for the user.
        """;

    private LLMProvider provider;
    private final ToolRegistry toolRegistry;
    private final List<Message> history = new ArrayList<>();
    private String systemPrompt = DEFAULT_SYSTEM;
    private boolean verbose = false;

    public MiniClaw(LLMProvider provider, ToolRegistry toolRegistry) {
        this.provider = provider;
        this.toolRegistry = toolRegistry;
    }

    public MiniClaw(LLMProvider provider) {
        this(provider, new ToolRegistry());
    }

    public MiniClaw systemPrompt(String prompt) { this.systemPrompt = prompt; return this; }
    public MiniClaw verbose(boolean v) { this.verbose = v; return this; }

    /** Switch to a different provider mid-session; conversation history is preserved. */
    public MiniClaw switchProvider(LLMProvider newProvider) {
        this.provider = newProvider;
        return this;
    }

    public LLMProvider provider() { return provider; }

    /**
     * 发送用户消息，执行完整的 agent loop，返回最终回答。
     */
    public String chat(String userMessage) {
        history.add(Message.user(userMessage));

        for (int i = 0; i < MAX_TOOL_ITERATIONS; i++) {
            LLMResponse response = callLLM();

            if (!response.hasToolCalls()) {
                // 终止：模型返回纯文本
                String content = response.content();
                history.add(Message.assistant(content));
                logUsage(response.usage());
                return content;
            }

            // 执行所有工具调用
            if (verbose) {
                System.out.printf("[agent] iteration %d — %d tool call(s)%n", i + 1, response.toolCalls().size());
            }

            // 保存携带 tool call 信息的 assistant 消息（API 要求）
            history.add(Message.assistantWithToolCalls(response.toolCalls()));

            for (ToolCall tc : response.toolCalls()) {
                if (verbose) {
                    System.out.printf("[tool] %s(%s)%n", tc.toolName(), tc.arguments());
                }
                ToolResult result = toolRegistry.execute(tc.toolName(), tc.arguments());
                if (verbose) {
                    System.out.printf("[tool] → %s%n", result.toContent());
                }
                history.add(Message.toolResult(tc.id(), tc.toolName(), result.toContent()));
            }
        }

        return "Max tool iterations reached. Please try rephrasing your request.";
    }

    /**
     * 清空对话历史，开始新会话。
     */
    public MiniClaw reset() {
        history.clear();
        return this;
    }

    public List<Message> history() { return Collections.unmodifiableList(history); }

    private LLMResponse callLLM() {
        List<Message> messages = new ArrayList<>();
        messages.add(Message.system(systemPrompt));
        messages.addAll(history);

        LLMRequest req = LLMRequest.builder(provider.getDefaultModel())
            .messages(messages)
            .tools(toolRegistry.definitions())
            .build();

        return provider.complete(req);
    }

    private void logUsage(LLMResponse.Usage u) {
        if (verbose && u != null) {
            System.out.printf("[usage] in=%d out=%d%n", u.inputTokens(), u.outputTokens());
        }
    }
}
