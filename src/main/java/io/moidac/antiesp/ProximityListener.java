package io.moidac.antiesp;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ProximityListener implements Listener {

    private final AntiESPConfig config;
    private final Plugin plugin;
    private final ChunkMaskListener chunkMask;
    private final Map<UUID, Boolean> wasBelowReveal = new HashMap<>();

    public ProximityListener(AntiESPConfig config, Plugin plugin, ChunkMaskListener chunkMask) {
        this.config = config;
        this.plugin = plugin;
        this.chunkMask = chunkMask;
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!config.isEnabledInWorld(player.getWorld().getName())) return;
        if (player.hasPermission("moidac.antiesp.bypass")) return;

        Location to = event.getTo();
        if (to == null) return;
        if (!event.hasChangedBlock()) return;

        boolean nowBelow = to.getY() < config.getRevealAtY();
        Boolean wasBelow = wasBelowReveal.get(player.getUniqueId());

        if (wasBelow == null) {
            wasBelowReveal.put(player.getUniqueId(), nowBelow);
            return;
        }

        if (wasBelow == nowBelow) return;

        wasBelowReveal.put(player.getUniqueId(), nowBelow);

        int restore = Math.max(player.getSendViewDistance(), 2);

        player.getScheduler().execute(plugin, () -> {
            player.setSendViewDistance(restore);
            resendChunksInRadius(player, restore, nowBelow);
        }, null, 0L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        wasBelowReveal.remove(event.getPlayer().getUniqueId());
    }

    private void resendChunksInRadius(Player player, int radius, boolean real) {
        World world = player.getWorld();
        int cx = player.getLocation().getChunk().getX();
        int cz = player.getLocation().getChunk().getZ();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int chunkX = cx + dx;
                int chunkZ = cz + dz;
                if (world.isChunkLoaded(chunkX, chunkZ)) {
                    if (real) {
                        chunkMask.sendRealChunk(player, chunkX, chunkZ);
                    } else {
                        chunkMask.sendMaskedChunk(player, chunkX, chunkZ);
                    }
                }
            }
        }
    }

    public void clear() {
        wasBelowReveal.clear();
    }
}
