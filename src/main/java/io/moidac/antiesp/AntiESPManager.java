package io.moidac.antiesp;

import io.moidac.MoidACPlugin;
import org.bukkit.Bukkit;

import java.io.File;
import java.lang.reflect.Method;

public class AntiESPManager {

    private final MoidACPlugin plugin;
    private AntiESPConfig config;
    private Object initializer;
    private boolean active;

    public AntiESPManager(MoidACPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File configFile = new File(plugin.getDataFolder(), "antiesp.yml");
        config = new AntiESPConfig(configFile, "antiesp.yml");

        if (!config.isAvailable()) {
            plugin.getLogger().info("Anti-ESP is disabled in config.");
            return;
        }

        if (Bukkit.getPluginManager().getPlugin("packetevents") == null) {
            plugin.getLogger().warning("PacketEvents not found! Anti-ESP unavailable.");
            plugin.getLogger().warning("Install PacketEvents.jar in plugins/ folder to enable.");
            return;
        }

        if (!initDynamically()) return;

        active = true;
        plugin.getLogger().info("Anti-ESP enabled (hide below Y=" + config.getHideBelowY() + ", reveal at Y=" + config.getRevealAtY() + ").");
    }

    private boolean initDynamically() {
        try {
            Class<?> initClass = Class.forName("io.moidac.antiesp.AntiESPInitializer");
            initializer = initClass.getConstructor(MoidACPlugin.class, AntiESPConfig.class)
                    .newInstance(plugin, config);
            Method initMethod = initClass.getMethod("init");
            return (boolean) initMethod.invoke(initializer);
        } catch (NoClassDefFoundError | Exception e) {
            plugin.getLogger().severe("Failed to initialize anti-ESP: " + e.getMessage());
            return false;
        }
    }

    public void disable() {
        if (!active || initializer == null) return;
        try {
            initializer.getClass().getMethod("shutdown").invoke(initializer);
        } catch (Exception ignored) {}
        active = false;
    }

    public void reload() {
        disable();
        config.reload();
        load();
    }

    public AntiESPConfig getConfig() { return config; }
    public boolean isActive() { return active; }
}
