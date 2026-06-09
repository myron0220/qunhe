package com.miniclaw;

import com.miniclaw.provider.MockProvider;
import com.miniclaw.task.*;
import com.miniclaw.tool.ToolRegistry;
import com.miniclaw.tool.builtin.*;

public class HelloWorld {

    public static void main(String[] args) throws Exception {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║         MiniClaw AI Framework            ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.println();

        // 1. Tool Registry — ServiceLoader 动态发现
        System.out.println("► [1/3] Tool Registry");
        ToolRegistry registry = new ToolRegistry().discoverFromServiceLoader();
        System.out.printf("    Loaded %d tools: %s%n%n", registry.size(), registry.toolNames());

        // 2. Agent Loop — MockProvider 演示（无需真实 LLM）
        System.out.println("► [2/3] Agent Loop (mock LLM)");
        System.out.println("    User: \"What is (17 + 25) * 3 - 8 ?\"");

        MiniClaw agent = new MiniClaw(MockProvider.calculatorDemo(), registry).verbose(true);
        String answer = agent.chat("What is (17 + 25) * 3 - 8 ?");
        System.out.println("    Answer: " + answer);
        System.out.println();

        // 3. TaskManager — 异步任务
        System.out.println("► [3/3] Async Task Manager");
        try (TaskManager tm = new TaskManager(MockProvider.calculatorDemo(), registry)) {
            Task t = tm.submit("Calculate (17 + 25) * 3 - 8");
            System.out.println("    Submitted: " + t);

            String result = tm.await(t, 10_000);
            System.out.printf("    Status: %s | Duration: %dms%n", t.status(), t.durationMs());
            System.out.println("    Result: " + result);
        }

        System.out.println();
        System.out.println("✓ Hello World complete!");
        System.out.println();
        System.out.println("  To use a real LLM, set env vars and run Main:");
        System.out.println("    ANTHROPIC_API_KEY=sk-ant-...  MINICLAW_PROVIDER=anthropic");
        System.out.println("    OPENAI_API_KEY=sk-...         MINICLAW_PROVIDER=openai");
        System.out.println("    MINICLAW_PROVIDER=ollama      (needs Ollama running locally)");
    }
}
