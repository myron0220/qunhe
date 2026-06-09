package com.miniclaw.tool.builtin;

import com.miniclaw.tool.*;
import java.util.Map;

/**
 * Demo tool: not in META-INF/services, loaded dynamically via /plugin command.
 */
public class WeatherTool implements Tool {

    private static final ToolDefinition DEF = ToolDefinition.builder("get_weather")
        .description("Returns mock weather for a given city")
        .param("city", ToolParameter.string("City name"), true)
        .build();

    @Override
    public ToolDefinition definition() { return DEF; }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String city = String.valueOf(params.get("city"));
        // Mock data — replace with a real API call if needed
        String[] conditions = {"Sunny 24°C", "Cloudy 18°C", "Rainy 15°C", "Windy 21°C"};
        String weather = conditions[Math.abs(city.hashCode()) % conditions.length];
        return ToolResult.ok("Weather in " + city + ": " + weather);
    }
}
