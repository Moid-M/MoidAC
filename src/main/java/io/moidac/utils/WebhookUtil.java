package io.moidac.utils;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

public class WebhookUtil {

    public static void sendResult(String webhookUrl, int color, String messageTemplate,
                                  String playerName, String checkerName, String reason,
                                  String hacksChecked, String resultText) {
        if (!isValid(webhookUrl)) return;
        String description = messageTemplate
                .replace("&name&",    playerName)
                .replace("&checker&", checkerName)
                .replace("&reason&",  reason)
                .replace("&hacks&",   hacksChecked)
                .replace("&results&", resultText);
        sendRaw(webhookUrl, color, description);
    }

    public static void sendRaw(String webhookUrl, int color, String description) {
        if (!isValid(webhookUrl)) return;

        String detected = "";
        String resultsClean = "";
        if (description.contains("**Results:**")) {
            String[] parts = description.split("\\*\\*Results:\\*\\*");
            if (parts.length > 1) {
                resultsClean = parts[1].trim();
            }
            if (parts.length > 0) {
                detected = parts[0].trim();
            }
        } else {
            detected = description;
        }

        StringBuilder fields = new StringBuilder();
        String[] lines = resultsClean.split("\\\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            String[] parts = trimmed.split(": ", 2);
            String modName = parts.length > 0 ? parts[0] : "Unknown";
            String modResult = parts.length > 1 ? parts[1] : "UNKNOWN";
            String emoji = switch (modResult.toUpperCase()) {
                case "DETECTED" -> "\u274C";
                case "NOT_DETECTED" -> "\u2705";
                case "PROTECTED" -> "\u26A0\uFE0F";
                case "SKIPPED" -> "\u25AB\uFE0F";
                default -> "\u2753";
            };
            fields.append("{\"name\":\"").append(escapeJson(modName))
                    .append("\",\"value\":\"").append(emoji).append(" ").append(escapeJson(modResult))
                    .append("\",\"inline\":true},");
        }
        if (fields.length() > 0) fields.setLength(fields.length() - 1);

        String json = "{\"embeds\":[{"
                + "\"title\":\"MoidAC Detection Report\","
                + "\"description\":\"" + escapeJson(detected) + "\","
                + "\"color\":" + color + ","
                + "\"fields\":[" + fields + "],"
                + "\"footer\":{\"text\":\"MoidAC - Client Detection Engine\"},"
                + "\"timestamp\":\"" + Instant.now() + "\""
                + "}]}";
        sendJson(webhookUrl, json);
    }

    private static boolean isValid(String url) {
        return url != null && !url.isBlank() && !url.contains("CHANGE_ME");
    }

    private static void sendJson(String webhookUrl, String json) {
        new Thread(() -> {
            try {
                HttpURLConnection conn =
                        (HttpURLConnection) URI.create(webhookUrl).toURL().openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setRequestProperty("User-Agent", "MoidAC/1.0");
                conn.setDoOutput(true);
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.getBytes(StandardCharsets.UTF_8));
                }
                int code = conn.getResponseCode();
                conn.disconnect();
                if (code < 200 || code >= 300)
                    System.err.println("[MoidAC] Webhook HTTP " + code);
            } catch (Exception e) {
                System.err.println("[MoidAC] Webhook error: " + e.getMessage());
            }
        }, "MoidAC-Webhook").start();
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
