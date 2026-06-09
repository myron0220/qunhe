package com.miniclaw.provider;

public record ProviderConfig(
    String apiKey,
    String baseUrl,
    String defaultModel
) {
    public static ProviderConfig openAI(String apiKey) {
        return new ProviderConfig(apiKey, "https://api.openai.com/v1", "gpt-4o-mini");
    }

    public static ProviderConfig anthropic(String apiKey) {
        return new ProviderConfig(apiKey, "https://api.anthropic.com", "claude-haiku-4-5-20251001");
    }

    public static ProviderConfig ollama(String baseUrl, String model) {
        return new ProviderConfig("", baseUrl, model);
    }

    public static ProviderConfig ollama() {
        return ollama("http://localhost:11434", "llama3.2");
    }
}
