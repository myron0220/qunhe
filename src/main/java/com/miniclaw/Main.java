package com.miniclaw;

import com.miniclaw.provider.*;
import com.miniclaw.task.*;
import com.miniclaw.tool.*;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws Exception {
        String providerName = System.getenv().getOrDefault("MINICLAW_PROVIDER", "ollama");
        String ollamaUrl    = System.getenv().getOrDefault("OLLAMA_BASE_URL", "http://localhost:11434");
        String ollamaModel  = System.getenv().getOrDefault("OLLAMA_MODEL", "qwen2.5:7b");

        System.out.println("╔═══════════════════════════════════════════╗");
        System.out.println("║       MiniClaw  ·  Interactive Chat       ║");
        System.out.println("╚═══════════════════════════════════════════╝");

        LLMProvider provider = buildProvider(providerName, ollamaUrl, ollamaModel);
        if (provider == null) return;

        ToolRegistry registry = new ToolRegistry().discoverFromServiceLoader();
        printStatus(provider, registry);

        MiniClaw agent = new MiniClaw(provider, registry).verbose(true);
        TaskManager taskManager = new TaskManager(provider, registry);
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("\nYou > ");
            System.out.flush();
            if (!sc.hasNextLine()) break;
            String input = sc.nextLine().trim();
            if (input.isEmpty()) continue;

            // ── commands ───────────────────────────────────────────────

            if (input.equalsIgnoreCase("/quit") || input.equalsIgnoreCase("/q")) {
                taskManager.close();
                System.out.println("Bye!");
                return;

            } else if (input.equalsIgnoreCase("/reset")) {
                agent.reset();
                System.out.println("[conversation reset]");

            } else if (input.equalsIgnoreCase("/tools")) {
                System.out.printf("  %-3d tools loaded:%n", registry.size());
                registry.definitions().forEach(d ->
                    System.out.printf("  ● %-22s %s%n", d.name(), d.description()));

            // ── /plugin: dynamic tool discovery ───────────────────────
            } else if (input.toLowerCase().startsWith("/plugin ")) {
                String className = input.substring(8).trim();
                loadPlugin(className, registry);

            } else if (input.equalsIgnoreCase("/plugin")) {
                System.out.println("Usage: /plugin <fully-qualified-class-name>");
                System.out.println("Example: /plugin com.miniclaw.tool.builtin.WeatherTool");

            // ── /model: switch provider ────────────────────────────────
            } else if (input.equalsIgnoreCase("/model")) {
                LLMProvider cur = agent.provider();
                System.out.printf("[current]  provider=%-10s model=%s%n", cur.getName(), cur.getDefaultModel());
                System.out.println("[switch]   /model ollama <model-name>");
                System.out.println("           /model openai <model-name>   (needs OPENAI_API_KEY)");
                System.out.println("           /model anthropic              (needs ANTHROPIC_API_KEY)");

            } else if (input.toLowerCase().startsWith("/model ")) {
                String[] parts = input.split("\\s+", 3);
                String newName  = parts.length > 1 ? parts[1] : "";
                String newModel = parts.length > 2 ? parts[2] : ollamaModel;
                LLMProvider np = buildProvider(newName, ollamaUrl, newModel);
                if (np != null) {
                    agent.switchProvider(np);
                    System.out.printf("[switched] provider=%s  model=%s  (history: %d messages)%n",
                        np.getName(), np.getDefaultModel(), agent.history().size());
                }

            // ── /task: async task submission ───────────────────────────
            } else if (input.toLowerCase().startsWith("/task ")) {
                String prompt = input.substring(6).trim();
                Task t = taskManager.submit(prompt);
                System.out.printf("[task submitted] id=%s  prompt='%s'%n",
                    t.id().substring(0, 8), prompt);
                System.out.println("  Use /tasks to check progress");

            } else if (input.equalsIgnoreCase("/tasks")) {
                var tasks = taskManager.list();
                if (tasks.isEmpty()) {
                    System.out.println("  No tasks yet. Use: /task <prompt>");
                } else {
                    System.out.printf("  %-8s  %-10s  %-6s  %s%n", "ID", "STATUS", "MS", "PROMPT");
                    System.out.println("  " + "─".repeat(65));
                    for (Task t : tasks) {
                        String dur = t.durationMs() >= 0 ? t.durationMs() + "ms" : "...";
                        String prompt = t.prompt().length() > 40
                            ? t.prompt().substring(0, 40) + "…" : t.prompt();
                        System.out.printf("  %-8s  %-10s  %-6s  %s%n",
                            t.id().substring(0, 8), t.status(), dur, prompt);
                        if (t.status() == TaskStatus.COMPLETED && t.result() != null) {
                            String result = t.result().length() > 80
                                ? t.result().substring(0, 80) + "…" : t.result();
                            System.out.printf("           └─ %s%n", result);
                        } else if (t.status() == TaskStatus.FAILED) {
                            System.out.printf("           └─ ERROR: %s%n", t.error());
                        }
                    }
                }

            } else {
                // Normal chat
                try {
                    System.out.println();
                    String response = agent.chat(input);
                    System.out.println("\nAssistant > " + response);
                } catch (Exception e) {
                    System.err.println("[error] " + e.getMessage());
                }
            }
        }
        taskManager.close();
    }

    /** Dynamically load a Tool class by name and register it — no restart needed. */
    private static void loadPlugin(String className, ToolRegistry registry) {
        try {
            Class<?> cls = Class.forName(className);
            if (!Tool.class.isAssignableFrom(cls)) {
                System.out.println("[plugin] ERROR: " + className + " does not implement Tool");
                return;
            }
            Tool tool = (Tool) cls.getDeclaredConstructor().newInstance();
            registry.register(tool);
            System.out.printf("[plugin] ✓ Loaded: %-22s — %s%n",
                tool.definition().name(), tool.definition().description());
            System.out.printf("[plugin]   Registry now has %d tools: %s%n",
                registry.size(), registry.toolNames());
        } catch (ClassNotFoundException e) {
            System.out.println("[plugin] ERROR: class not found — " + className);
        } catch (Exception e) {
            System.out.println("[plugin] ERROR: " + e.getMessage());
        }
    }

    private static LLMProvider buildProvider(String name, String ollamaUrl, String ollamaModel) {
        try {
            return switch (name.toLowerCase()) {
                case "anthropic" -> ProviderFactory.fromEnv("anthropic");
                case "openai"    -> ProviderFactory.fromEnv("openai");
                case "ollama"    -> new OllamaProvider(ProviderConfig.ollama(ollamaUrl, ollamaModel));
                default -> {
                    System.err.println("[error] Unknown provider '" + name + "'. Use: ollama / openai / anthropic");
                    yield null;
                }
            };
        } catch (Exception e) {
            System.err.println("[error] " + e.getMessage());
            return null;
        }
    }

    private static void printStatus(LLMProvider provider, ToolRegistry registry) {
        System.out.printf("  Provider : %s%n", provider.getName());
        System.out.printf("  Model    : %s%n", provider.getDefaultModel());
        System.out.printf("  Tools    : %s%n", registry.toolNames());
        System.out.println();
        System.out.println("  Commands:");
        System.out.println("    /tools                  list loaded tools");
        System.out.println("    /plugin <classname>     dynamically load a new tool");
        System.out.println("    /task <prompt>          submit background task");
        System.out.println("    /tasks                  show all task statuses");
        System.out.println("    /model [provider model] show or switch model");
        System.out.println("    /reset  /quit");
        System.out.println("─────────────────────────────────────────────");
    }
}
