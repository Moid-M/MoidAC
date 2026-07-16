package io.moidac.listeners;

import io.moidac.MoidACPlugin;
import io.moidac.managers.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public class BrandListener implements PluginMessageListener {

    private final MoidACPlugin plugin;

    private static final String BRAND_CHANNEL = "minecraft:brand";
    private static final String LEGACY_BRAND  = "MC|Brand";

    public BrandListener(MoidACPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        Bukkit.getMessenger().registerIncomingPluginChannel(plugin, BRAND_CHANNEL, this);
        Bukkit.getMessenger().registerIncomingPluginChannel(plugin, LEGACY_BRAND, this);
    }

    public void unregister() {
        Bukkit.getMessenger().unregisterIncomingPluginChannel(plugin, BRAND_CHANNEL, this);
        Bukkit.getMessenger().unregisterIncomingPluginChannel(plugin, LEGACY_BRAND, this);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        String brand = new String(message, StandardCharsets.UTF_8).trim();

        if (brand.startsWith("\u0000")) {
            brand = brand.substring(1);
        }

        brand = brand.replaceAll("[^\\x20-\\x7E]", "").trim();

        plugin.getClientDataManager().setBrand(player.getUniqueId(), brand);
        plugin.getClientDataManager().setChannels(player.getUniqueId(), player.getListeningPluginChannels());

        plugin.getLogger().info("[MoidAC] " + player.getName() + " brand: " + brand);

        ConfigManager cfg = plugin.getConfigManager();
        if (cfg.isBrandCheckEnabled()) {
            String detected = checkForCheatBrand(brand);
            if (detected != null) {
                plugin.getLogger().info("[MoidAC] §c" + player.getName()
                        + " detected using " + detected + " (brand)");
                if (cfg.getBrandAction().equalsIgnoreCase("kick")) {
                    Bukkit.getScheduler().runTask(plugin, () ->
                            player.kickPlayer(cfg.getBrandKickMessage()
                                    .replace("%client%", detected)));
                } else if (cfg.getBrandAction().equalsIgnoreCase("ban")) {
                    Bukkit.getScheduler().runTask(plugin, () ->
                            player.banPlayer(cfg.getBrandKickMessage()
                                    .replace("%client%", detected)));
                }
            }
        }
    }

    private String checkForCheatBrand(String brand) {
        if (brand == null || brand.isEmpty()) return null;
        String lower = brand.toLowerCase();
        if (lower.contains("meteor"))       return "Meteor Client";
        if (lower.contains("wurst"))        return "Wurst Client";
        if (lower.contains("aristois"))     return "Aristois";
        if (lower.contains("impact"))       return "Impact";
        if (lower.contains("liquidbounce")) return "LiquidBounce";
        if (lower.contains("inertia"))      return "Inertia";
        if (lower.contains("bleachhack"))   return "BleachHack";
        if (lower.contains("lambda"))       return "Lambda";
        if (lower.contains("rusherhack"))   return "RusherHack";
        return null;
    }
}
