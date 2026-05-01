package com.videoagent.util;

public class JsonUtils {

    /**
     * Extract JSON from LLM response, handling markdown code blocks and control characters.
     */
    public static String extractJson(String response) {
        String trimmed = response.trim();

        // Remove markdown code block wrapper
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastBacktick = trimmed.lastIndexOf("```");
            if (firstNewline > 0 && lastBacktick > firstNewline) {
                trimmed = trimmed.substring(firstNewline + 1, lastBacktick).trim();
            }
        }

        // Escape unescaped newlines inside JSON string values
        // Replace literal newlines between quotes with escaped newlines
        StringBuilder sb = new StringBuilder();
        boolean inString = false;
        boolean escaped = false;

        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);

            if (escaped) {
                sb.append(c);
                escaped = false;
                continue;
            }

            if (c == '\\' && inString) {
                sb.append(c);
                escaped = true;
                continue;
            }

            if (c == '"') {
                inString = !inString;
                sb.append(c);
                continue;
            }

            if (inString && (c == '\n' || c == '\r')) {
                // Replace literal newlines in strings with escaped newline
                sb.append("\\n");
                continue;
            }

            if (inString && c == '\t') {
                sb.append("\\t");
                continue;
            }

            sb.append(c);
        }

        return sb.toString();
    }
}
