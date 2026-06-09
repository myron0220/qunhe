package com.miniclaw.provider;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 测试用 Provider：按脚本返回响应，用于 Hello World 演示（无需真实 LLM）。
 */
public class MockProvider implements LLMProvider {

    private final List<LLMResponse> script;
    private final AtomicInteger cursor = new AtomicInteger(0);

    public MockProvider(List<LLMResponse> script) {
        this.script = script;
    }

    /** 快捷构建：先调一次工具，再给最终回答 */
    public static MockProvider calculatorDemo() {
        LLMResponse.Usage u = new LLMResponse.Usage(10, 20);
        return new MockProvider(List.of(
            LLMResponse.withToolCalls(List.of(
                new ToolCall("call-1", "calculator", Map.of("expression", "(17 + 25) * 3 - 8"))
            ), u),
            LLMResponse.text("(17 + 25) * 3 - 8 = 118. The calculator confirmed the result is 118.0.", u)
        ));
    }

    @Override
    public String getName() { return "mock"; }

    @Override
    public String getDefaultModel() { return "mock-model"; }

    @Override
    public LLMResponse complete(LLMRequest request) {
        int idx = cursor.getAndIncrement();
        if (idx >= script.size()) {
            return LLMResponse.text("(end of mock script)", new LLMResponse.Usage(0, 0));
        }
        return script.get(idx);
    }
}
