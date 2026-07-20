package io.moidac.antiesp;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.*;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;

public class PacketFilterListener extends PacketListenerAbstract {

    private final AntiESPConfig config;
    private final Set<Integer> hiddenEntities = new HashSet<>();

    public PacketFilterListener(AntiESPConfig config) {
        this.config = config;
    }

    public void trackHiddenEntity(int entityId) {
        hiddenEntities.add(entityId);
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPlayer() == null) return;

        Player player = (Player) event.getPlayer();
        if (!config.isEnabledInWorld(player.getWorld().getName())) return;
        if (player.hasPermission("moidac.antiesp.bypass")) return;
        if (player.getLocation().getY() < config.getRevealAtY()) return;

        switch (event.getPacketType().getName()) {
            case "PARTICLE" -> filterParticle(event);
            // NAMED_SOUND_EFFECT intentionally skipped – sounds are fair game for vanilla base hunters
            // ENTITY_SOUND_EFFECT intentionally skipped
            case "BLOCK_CHANGE" -> filterBlockChange(event);
            case "MULTI_BLOCK_CHANGE" -> filterMultiBlockChange(event);
            case "BLOCK_ENTITY_DATA" -> filterBlockEntityData(event);
            case "BLOCK_ACTION" -> filterBlockAction(event);
            case "BLOCK_BREAK_ANIMATION" -> filterBlockBreak(event);
            case "ENTITY_METADATA" -> filterByEntityId(event);
            case "ENTITY_EQUIPMENT" -> filterByEntityId(event);
            // UPDATE_LIGHT intentionally skipped – ChunkMaskListener handles per-section light masking on CHUNK_DATA
            case "SPAWN_LIVING_ENTITY" -> filterSpawnLivingEntity(event);
            case "SPAWN_ENTITY" -> filterSpawnEntity(event);
            case "SPAWN_PLAYER" -> filterSpawnPlayer(event);
        }
    }

    private void filterParticle(PacketSendEvent event) {
        WrapperPlayServerParticle wrapper = new WrapperPlayServerParticle(event);
        if (wrapper.getPosition().getY() < config.getHideBelowY()) {
            event.setCancelled(true);
        }
    }

    private void filterBlockChange(PacketSendEvent event) {
        WrapperPlayServerBlockChange wrapper = new WrapperPlayServerBlockChange(event);
        if (wrapper.getBlockPosition().getY() < config.getHideBelowY()) {
            event.setCancelled(true);
        }
    }

    private void filterMultiBlockChange(PacketSendEvent event) {
        WrapperPlayServerMultiBlockChange wrapper = new WrapperPlayServerMultiBlockChange(event);
        int sectionY = wrapper.getChunkPosition().getY();
        if ((sectionY + 1) * 16 <= config.getHideBelowY()) {
            event.setCancelled(true);
        }
    }

    private void filterBlockEntityData(PacketSendEvent event) {
        WrapperPlayServerBlockEntityData wrapper = new WrapperPlayServerBlockEntityData(event);
        if (wrapper.getPosition().getY() < config.getHideBelowY()) {
            event.setCancelled(true);
        }
    }

    private void filterBlockAction(PacketSendEvent event) {
        WrapperPlayServerBlockAction wrapper = new WrapperPlayServerBlockAction(event);
        if (wrapper.getBlockPosition().getY() < config.getHideBelowY()) {
            event.setCancelled(true);
        }
    }

    private void filterBlockBreak(PacketSendEvent event) {
        WrapperPlayServerBlockBreakAnimation wrapper = new WrapperPlayServerBlockBreakAnimation(event);
        if (wrapper.getBlockPosition().getY() < config.getHideBelowY()) {
            event.setCancelled(true);
        }
    }

    private void filterByEntityId(PacketSendEvent event) {
        int entityId = switch (event.getPacketType().getName()) {
            case "ENTITY_METADATA" -> new WrapperPlayServerEntityMetadata(event).getEntityId();
            case "ENTITY_EQUIPMENT" -> new WrapperPlayServerEntityEquipment(event).getEntityId();
            default -> -1;
        };
        if (hiddenEntities.contains(entityId)) {
            event.setCancelled(true);
        }
    }

    private void filterSpawnLivingEntity(PacketSendEvent event) {
        WrapperPlayServerSpawnLivingEntity wrapper = new WrapperPlayServerSpawnLivingEntity(event);
        if (config.isHideEntities() && wrapper.getPosition().getY() < config.getHideBelowY()) {
            hiddenEntities.add(wrapper.getEntityId());
            event.setCancelled(true);
        }
    }

    private void filterSpawnEntity(PacketSendEvent event) {
        WrapperPlayServerSpawnEntity wrapper = new WrapperPlayServerSpawnEntity(event);
        boolean below = wrapper.getPosition().getY() < config.getHideBelowY();
        if (!below) return;

        var type = wrapper.getEntityType();
        boolean itemOrFrame = type == EntityTypes.ITEM
                || type == EntityTypes.ITEM_FRAME
                || type == EntityTypes.GLOW_ITEM_FRAME;

        if (itemOrFrame || config.isHideEntities()) {
            hiddenEntities.add(wrapper.getEntityId());
            event.setCancelled(true);
        }
    }

    private void filterSpawnPlayer(PacketSendEvent event) {
        WrapperPlayServerSpawnPlayer wrapper = new WrapperPlayServerSpawnPlayer(event);
        if (config.isHidePlayers() && wrapper.getPosition().getY() < config.getHideBelowY()) {
            hiddenEntities.add(wrapper.getEntityId());
            event.setCancelled(true);
        }
    }

    public void clearTracking() {
        hiddenEntities.clear();
    }
}
