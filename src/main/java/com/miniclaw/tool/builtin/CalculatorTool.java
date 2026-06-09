package com.miniclaw.tool.builtin;

import com.miniclaw.tool.*;
import java.util.Map;

public class CalculatorTool implements Tool {

    private static final ToolDefinition DEF = ToolDefinition.builder("calculator")
        .description("Evaluates basic arithmetic expressions: +, -, *, /")
        .param("expression", ToolParameter.string("Math expression, e.g. '(3 + 5) * 2'"), true)
        .build();

    @Override
    public ToolDefinition definition() { return DEF; }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String expr = String.valueOf(params.get("expression")).trim();
        try {
            double result = eval(expr);
            return ToolResult.ok(String.valueOf(result));
        } catch (Exception e) {
            return ToolResult.fail("Invalid expression: " + expr);
        }
    }

    /** Recursive descent parser — supports +, -, *, /, parentheses, decimals. */
    private double eval(String s) {
        return new Object() {
            int pos = -1, ch;

            void eat() { ch = ++pos < s.length() ? s.charAt(pos) : -1; }

            double parse() { eat(); double x = parseExpr(); if (ch != -1) throw new RuntimeException(); return x; }

            double parseExpr() {
                double x = parseTerm();
                for (;;) {
                    if      (eat('+')) x += parseTerm();
                    else if (eat('-')) x -= parseTerm();
                    else return x;
                }
            }

            double parseTerm() {
                double x = parseFactor();
                for (;;) {
                    if      (eat('*')) x *= parseFactor();
                    else if (eat('/')) x /= parseFactor();
                    else return x;
                }
            }

            double parseFactor() {
                if (eat('+')) return parseFactor();
                if (eat('-')) return -parseFactor();
                double x;
                int start = pos;
                if (eat('(')) { x = parseExpr(); eat(')'); }
                else {
                    while ((ch >= '0' && ch <= '9') || ch == '.') eat();
                    x = Double.parseDouble(s.substring(start, pos));
                }
                return x;
            }

            boolean eat(int want) {
                while (ch == ' ') eat();
                if (ch == want) { eat(); return true; }
                return false;
            }
        }.parse();
    }
}
