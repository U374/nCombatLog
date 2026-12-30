
package com.ncombatlog;

import org.bukkit.entity.Player;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class DiscordWebhook {

    private final NCombatLog plugin;

    private String webhook;
    private boolean enabled;
    private int color = 16711680;

    public DiscordWebhook(NCombatLog plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        var cfg = plugin.getConfigManager().getDiscordConfig();
        if (cfg == null) return;

        webhook = cfg.getString("webhook-url");
        enabled = cfg.getBoolean("enabled");

        String colorString = cfg.getString("embed-color");

        if (colorString != null && colorString.startsWith("#")) {
            try {
                color = Integer.parseInt(colorString.substring(1), 16);
            } catch (NumberFormatException e) {
                color = 16711680;
            }
        } else {
            color = cfg.getInt("embed-color", 16711680);
        }
    }

    public void logCombat(Player logger, Player involved) {
        if (logger == null) return;

        logCombatSnapshot(
                logger.getName(),
                involved != null ? involved.getName() : "Unknown",
                getPingSafe(logger),
                involved != null ? getPingSafe(involved) : -1
        );
    }

    public void logCombatSnapshot(
            String loggerName,
            String involvedName,
            int loggerPing,
            int involvedPing
    ) {
        if (!enabled || webhook == null || webhook.isBlank()) return;

        HttpURLConnection conn = null;

        try {
            String discordTime = "<t:"
                    + (System.currentTimeMillis() / 1000)
                    + ":F>";

            String json = "{"
                    + "\"embeds\":[{"
                    + "\"title\":\"⚠ Combat Logger Detected\","
                    + "\"description\":\"A player left during combat.\","
                    + "\"color\":" + color + ","
                    + "\"fields\":["
                    + "{"
                    + "\"name\":\"👤 Players\","
                    + "\"value\":\"**Logger:** " + escape(loggerName)
                    + "\\n**Opponent:** " + escape(involvedName) + "\","
                    + "\"inline\":false"
                    + "},"
                    + "{"
                    + "\"name\":\"📡 Connection\","
                    + "\"value\":\"**Logger:** "
                    + pingText(loggerPing)
                    + "\\n**Opponent:** "
                    + pingText(involvedPing) + "\","
                    + "\"inline\":false"
                    + "},"
                    + "{"
                    + "\"name\":\"🕒 Timestamp\","
                    + "\"value\":\"" + discordTime + "\","
                    + "\"inline\":false"
                    + "}"
                    + "],"
                    + "\"footer\":{\"text\":\"nCombatLog • Fair PvP System\"}"
                    + "}]"
                    + "}";

            conn = (HttpURLConnection) new URL(webhook).openConnection();

            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
            );

            try (OutputStream os = conn.getOutputStream()) {
                os.write(json.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();

            if (status < 200 || status >= 300) {
                plugin.getLogger().warning(
                        "Discord webhook returned HTTP " + status
                );
            }

        } catch (Exception e) {
            plugin.getLogger().warning(
                    "Failed to send Discord webhook: " + e.getMessage()
            );
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private String pingText(int ping) {
        return ping >= 0 ? ping + " ms" : "Unknown";
    }

    private String escape(String value) {
        if (value == null) return "Unknown";

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", " ")
                .replace("\r", " ");
    }

    private int getPingSafe(Player player) {
        try {
            return player.getPing();
        } catch (Exception e) {
            return -1;
        }
    }
}
