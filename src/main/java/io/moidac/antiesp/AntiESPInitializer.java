package io.moidac.antiesp;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder;
import io.moidac.MoidACPlugin;
import org.bukkit.plugin.Plugin;

/**
 * PacketEvents-dependent initialization (loaded dynamically to avoid
 * NoClassDefFoundError when PacketEvents is not installed).
 */
public class AntiESPInitializer {

    private final MoidACPlugin plugin;
    private final AntiESPConfig config;
    private ChunkMaskListener chunkMaskListener;
    private PacketFilterListener packetFilterListener;
    private ProximityListener proximityListener;

    public AntiESPInitializer(MoidACPlugin plugin, AntiESPConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public boolean init() {
        if (!ensurePacketEvents()) return false;

        chunkMaskListener = new ChunkMaskListener(config);
        packetFilterListener = new PacketFilterListener(config);
        proximityListener = new ProximityListener(config, chunkMaskListener, packetFilterListener);

        PacketEvents.getAPI().getEventManager().registerListener(chunkMaskListener);
        PacketEvents.getAPI().getEventManager().registerListener(packetFilterListener);
        plugin.getServer().getPluginManager().registerEvents(proximityListener, plugin);

        return true;
    }

    public void shutdown() {
        try {
            if (chunkMaskListener != null)
                PacketEvents.getAPI().getEventManager().unregisterListener(chunkMaskListener);
            if (packetFilterListener != null) {
                packetFilterListener.clearTracking();
                PacketEvents.getAPI().getEventManager().unregisterListener(packetFilterListener);
            }
            if (proximityListener != null) {
                proximityListener.clear();
            }
            if (chunkMaskListener != null) {
                chunkMaskListener.clearCache();
            }
        } catch (Exception ignored) {}
    }

    private boolean ensurePacketEvents() {
        try {
            if (!PacketEvents.getAPI().isInitialized()) {
                PacketEventsAPI<Plugin> api = SpigotPacketEventsBuilder.build(plugin);
                PacketEvents.setAPI(api);
                api.getSettings().bStats(false);
                api.load();
                api.init();
            }
            return true;
        } catch (Exception e) {
            try {
                if (!PacketEvents.getAPI().isInitialized()) {
                    PacketEventsAPI<Plugin> api = SpigotPacketEventsBuilder.buildNoCache(plugin);
                    PacketEvents.setAPI(api);
                    api.load();
                    api.init();
                }
                return true;
            } catch (Exception e2) {
                plugin.getLogger().severe("Failed to init PacketEvents: " + e2.getMessage());
                return false;
            }
        }
    }
}
