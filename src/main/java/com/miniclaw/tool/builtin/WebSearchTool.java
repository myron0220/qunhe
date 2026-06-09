package com.miniclaw.tool.builtin;

import com.miniclaw.tool.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * 演示工具：调用 DuckDuckGo Instant Answer API（无需 API key）。
 */
public class WebSearchTool implements Tool {

    private static final ToolDefinition DEF = ToolDefinition.builder("web_search")
        .description("Search the web using DuckDuckGo and return a brief answer")
        .param("query", ToolParameter.string("Search query"), true)
        .build();

    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    @Override
    public ToolDefinition definition() { return DEF; }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String query = String.valueOf(params.get("query"));
        try {
            String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
            URI uri = URI.create("https://api.duckduckgo.com/?q=" + encoded + "&format=json&no_html=1");
            HttpRequest req = HttpRequest.newBuilder(uri)
                .header("User-Agent", "MiniClaw/1.0")
                .GET()
                .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            // Extract AbstractText field from JSON without full parse
            String body = res.body();
            String abstract_ = extractField(body, "AbstractText");
            String answer   = extractField(body, "Answer");
            String text = !answer.isEmpty() ? answer : (!abstract_.isEmpty() ? abstract_ : "No instant answer found for: " + query);
            return ToolResult.ok(text);
        } catch (Exception e) {
            return ToolResult.fail("Search failed: " + e.getMessage());
        }
    }

    private String extractField(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) return "";
        start += marker.length();
        int end = json.indexOf("\"", start);
        return end < 0 ? "" : json.substring(start, end).replace("\\n", "\n");
    }
}
