package com.miniclaw.provider;

/**
 * 统一的 LLM 提供商接口，屏蔽不同厂商的 API 差异。
 */
public interface LLMProvider {
    String getName();
    String getDefaultModel();
    LLMResponse complete(LLMRequest request);

    default LLMResponse complete(LLMRequest.Builder builder) {
        return complete(builder.build());
    }
}
