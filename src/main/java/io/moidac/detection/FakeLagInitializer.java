package io.moidac.detection;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder;
import io.moidac.MoidACPlugin;
import org.bukkit.plugin.Plugin;

public class FakeLagInitializer {

    private final MoidACPlugin plugin;
    private FakeLagCheck check;

    public FakeLagInitializer(MoidACPlugin plugin, FakeLagConfig config) {
        this.plugin = plugin;
        if (!ensurePacketEvents()) {
            plugin.getLogger().severe("Cannot start FakeLag check — PacketEvents init failed.");
            return;
        }
        check = new FakeLagCheck(plugin, config);
    }

    public void shutdown() {
        if (check != null) {
            check.shutdown();
            check = null;
        }
    }

    public FakeLagCheck getCheck() {
        return check;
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
                plugin.getLogger().severe("Failed to init PacketEvents for FakeLag: " + e2.getMessage());
                return false;
            }
        }
    }
}
