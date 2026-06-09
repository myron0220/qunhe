package com.miniclaw.provider;

/**
 * 便捷工厂方法，从环境变量或直接参数创建 Provider。
 */
public class ProviderFactory {

    public static LLMProvider fromEnv(String providerName) {
        return switch (providerName.toLowerCase()) {
            case "openai" -> {
                String key = requireEnv("OPENAI_API_KEY");
                String baseUrl = System.getenv().getOrDefault("OPENAI_BASE_URL", "https://api.openai.com/v1");
                String model   = System.getenv().getOrDefault("OPENAI_MODEL", "gpt-4o-mini");
                yield new OpenAIProvider(new ProviderConfig(key, baseUrl, model));
            }
            case "anthropic" -> {
                String key   = requireEnv("ANTHROPIC_API_KEY");
                String model = System.getenv().getOrDefault("ANTHROPIC_MODEL", "claude-haiku-4-5-20251001");
                yield new AnthropicProvider(ProviderConfig.anthropic(key));
            }
            case "ollama" -> {
                String baseUrl = System.getenv().getOrDefault("OLLAMA_BASE_URL", "http://localhost:11434");
                String model   = System.getenv().getOrDefault("OLLAMA_MODEL", "llama3.2");
                yield new OllamaProvider(ProviderConfig.ollama(baseUrl, model));
            }
            default -> throw new IllegalArgumentException("Unknown provider: " + providerName);
        };
    }

    public static LLMProvider openAI(String apiKey) {
        return new OpenAIProvider(ProviderConfig.openAI(apiKey));
    }

    public static LLMProvider anthropic(String apiKey) {
        return new AnthropicProvider(ProviderConfig.anthropic(apiKey));
    }

    public static LLMProvider ollama() {
        return new OllamaProvider(ProviderConfig.ollama());
    }

    private static String requireEnv(String name) {
        String v = System.getenv(name);
        if (v == null || v.isBlank()) throw new IllegalStateException("Missing env var: " + name);
        return v;
    }
}
