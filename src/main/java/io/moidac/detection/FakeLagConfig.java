package io.moidac.detection;

import io.moidac.MoidACPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

public class FakeLagConfig {

    private final MoidACPlugin plugin;
    private final File configFile;
    private FileConfiguration config;

    public FakeLagConfig(MoidACPlugin plugin) {
        this.plugin = plugin;
        this.configFile = new File(plugin.getDataFolder(), "fakelag.yml");
        reload();
    }

    public void reload() {
        if (!configFile.exists()) {
            plugin.saveResource("fakelag.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(configFile);
    }

    public boolean isEnabled() {
        return config.getBoolean("enabled", true);
    }

    // ── Per-mode settings ──

    public boolean isModeEnabled(String mode) {
        return config.getBoolean("modes." + mode + ".enabled", true);
    }

    public long getModeGapThresholdMs(String mode) {
        return config.getLong("modes." + mode + ".gap-threshold-ms", 250);
    }

    public long getModeBurstThresholdMs(String mode) {
        return config.getLong("modes." + mode + ".burst-threshold-ms", 50);
    }

    public int getModeBurstFlagCount(String mode) {
        return config.getInt("modes." + mode + ".burst-flag-count", 3);
    }

    // ── Global settings ──

    public double getVlIncrease() {
        return config.getDouble("vl-increase", 1.0);
    }

    public double getMaxVl() {
        return config.getDouble("max-vl", 15.0);
    }

    public double getVlDecayAmount() {
        return config.getDouble("vl-decay-amount", 1.0);
    }

    public int getVlDecayIntervalS() {
        return config.getInt("vl-decay-interval-s", 30);
    }

    public double getDisableBelowTps() {
        return config.getDouble("disable-below-tps", 18.0);
    }

    public int getJoinGraceSeconds() {
        return config.getInt("join-grace-seconds", 10);
    }

    public String getPunishmentCommand() {
        return config.getString("punishment-command", "kick %player% FakeLag detected");
    }

    public boolean isBroadcastAlerts() {
        return config.getBoolean("broadcast-alerts", true);
    }
}
