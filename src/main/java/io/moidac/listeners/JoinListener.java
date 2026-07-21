package io.moidac.listeners;

import io.moidac.MoidACPlugin;
import io.moidac.detection.ClientType;
import io.moidac.detection.HackDefinition;
import io.moidac.utils.FoliaScheduler;
import io.moidac.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class JoinListener implements Listener {

    private final MoidACPlugin plugin;
    private final Set<UUID> alreadyHackChecked = ConcurrentHashMap.newKeySet();
    private final Set<UUID> alreadyLangChecked = ConcurrentHashMap.newKeySet();

    public JoinListener(MoidACPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(PlayerLoginEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        FoliaScheduler.runAtEntityLater(plugin, player, () -> {
            if (!player.isOnline()) return;
            Set<String> channels = player.getListeningPluginChannels();
            plugin.getClientDataManager().setChannels(uuid, channels);
            ClientType type = detectClientType(channels);
            plugin.getClientDataManager().setClientType(uuid, type);
            plugin.getLogger().info(player.getName() + " client type: " + type
                    + " channels=" + channels);
        }, 5L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (plugin.getConfigManager().isJoinCheckEnabled()) {
            if (!plugin.getConfigManager().isOnlyFirstJoin() || alreadyHackChecked.add(uuid)) {
                FoliaScheduler.runAtEntityLater(plugin, player, () -> {
                    if (!player.isOnline()) return;
                    java.util.List<HackDefinition> hacks = plugin.getConfigManager().getJoinCheckHacks();
                    if (hacks.isEmpty()) return;
                    plugin.getMessageManager().broadcastAlerts(
                            plugin.getMessageManager().get("join-check", Map.of("player", player.getName())));
                    plugin.getCheckManager().startCheck(player, null, hacks, true, "Auto-join check");
                }, 60L);
            }
        }

        if (plugin.getConfigManager().isLangJoinCheckEnabled()) {
            boolean isFirst = alreadyLangChecked.add(uuid);
            if (!plugin.getConfigManager().isLangOnlyFirstJoin() || isFirst) {
                FoliaScheduler.runAtEntityLater(plugin, player, () -> {
                    if (!player.isOnline()) return;
                    Map<String, String> langs = plugin.getConfigManager().getLanguages();
                    if (langs.isEmpty()) return;
                    plugin.getMessageManager().broadcastAlerts(
                            plugin.getMessageManager().get("lang-join-check", Map.of("player", player.getName())));
                    plugin.getLangCheckManager().startCheck(player, null, langs);
                }, 80L);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getClientDataManager().remove(event.getPlayer().getUniqueId());
    }

    private ClientType detectClientType(Set<String> channels) {
        if (channels == null || channels.isEmpty()) return ClientType.VANILLA;

        for (String ch : channels) {
            String lower = ch.toLowerCase();
            if (lower.contains("meteor-client") || lower.contains("meteor:client")
                || lower.contains("meteorclient")) return ClientType.METEOR;
            if (lower.contains("wurst"))             return ClientType.WURST;
            if (lower.contains("impact"))            return ClientType.IMPACT;
            if (lower.contains("aristois"))          return ClientType.ARISTOIS;
            if (lower.contains("inertia"))           return ClientType.INERTIA;
            if (lower.contains("lambda"))            return ClientType.LAMBDA;
            if (lower.contains("rusherhack"))        return ClientType.RUSHERHACK;
            if (lower.contains("baritone"))          return ClientType.BARITONE;
            if (lower.contains("bleachhack"))        return ClientType.BLEACHHACK;
            if (lower.contains("liquidbounce"))      return ClientType.LIQUIDBOUNCE;
        }

        for (String ch : channels) {
            String lower = ch.toLowerCase();
            if (lower.startsWith("fabric") || lower.contains("fabric-api")
                    || lower.contains("fabric-networking") || lower.contains("fabric-screen")) {
                return ClientType.FABRIC;
            }
        }
        for (String ch : channels) {
            String lower = ch.toLowerCase();
            if (lower.startsWith("fml") || lower.startsWith("forge")
                    || lower.contains("forge:") || lower.contains("fml:")) {
                return ClientType.FORGE;
            }
        }
        for (String ch : channels) {
            String lower = ch.toLowerCase();
            if (lower.startsWith("neoforge")) return ClientType.NEOFORGE;
            if (lower.startsWith("quilt"))    return ClientType.QUILT;
        }

        return ClientType.UNKNOWN;
    }
}
