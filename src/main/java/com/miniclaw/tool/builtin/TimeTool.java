package com.miniclaw.tool.builtin;

import com.miniclaw.tool.*;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class TimeTool implements Tool {

    private static final ToolDefinition DEF = ToolDefinition.builder("get_current_time")
        .description("Returns the current date and time for a given timezone")
        .param("timezone", ToolParameter.string("IANA timezone, e.g. 'Asia/Shanghai', 'UTC', 'America/New_York'"), true)
        .build();

    @Override
    public ToolDefinition definition() { return DEF; }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String tz = String.valueOf(params.getOrDefault("timezone", "UTC"));
        try {
            ZonedDateTime now = ZonedDateTime.now(ZoneId.of(tz));
            String formatted = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"));
            return ToolResult.ok(formatted);
        } catch (Exception e) {
            return ToolResult.fail("Unknown timezone: " + tz);
        }
    }
}
