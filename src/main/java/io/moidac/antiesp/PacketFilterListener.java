package io.moidac.antiesp;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.*;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PacketFilterListener extends PacketListenerAbstract {

    private final AntiESPConfig config;
    private final Map<UUID, Set<Integer>> hiddenEntities = new ConcurrentHashMap<>();

    public PacketFilterListener(AntiESPConfig config) {
        this.config = config;
    }

    private Set<Integer> hidden(Player player) {
        return hiddenEntities.computeIfAbsent(player.getUniqueId(), k -> new HashSet<>());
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
            case "BLOCK_CHANGE" -> filterBlockChange(event);
            case "MULTI_BLOCK_CHANGE" -> filterMultiBlockChange(event);
            case "BLOCK_ENTITY_DATA" -> filterBlockEntityData(event);
            case "BLOCK_ACTION" -> filterBlockAction(event);
            case "BLOCK_BREAK_ANIMATION" -> filterBlockBreak(event);
            case "ENTITY_METADATA" -> filterByEntityId(event, player);
            case "ENTITY_EQUIPMENT" -> filterByEntityId(event, player);
            case "SPAWN_LIVING_ENTITY" -> filterSpawnLivingEntity(event, player);
            case "SPAWN_ENTITY" -> filterSpawnEntity(event, player);
            case "SPAWN_PLAYER" -> filterSpawnPlayer(event, player);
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

    private void filterByEntityId(PacketSendEvent event, Player player) {
        int entityId = switch (event.getPacketType().getName()) {
            case "ENTITY_METADATA" -> new WrapperPlayServerEntityMetadata(event).getEntityId();
            case "ENTITY_EQUIPMENT" -> new WrapperPlayServerEntityEquipment(event).getEntityId();
            default -> -1;
        };
        if (hidden(player).contains(entityId)) {
            event.setCancelled(true);
        }
    }

    private void filterSpawnLivingEntity(PacketSendEvent event, Player player) {
        WrapperPlayServerSpawnLivingEntity wrapper = new WrapperPlayServerSpawnLivingEntity(event);
        if (config.isHideEntities() && wrapper.getPosition().getY() < config.getHideBelowY()) {
            hidden(player).add(wrapper.getEntityId());
            event.setCancelled(true);
        }
    }

    private void filterSpawnEntity(PacketSendEvent event, Player player) {
        WrapperPlayServerSpawnEntity wrapper = new WrapperPlayServerSpawnEntity(event);
        boolean below = wrapper.getPosition().getY() < config.getHideBelowY();
        if (!below) return;

        var type = wrapper.getEntityType();
        boolean itemOrFrame = type == EntityTypes.ITEM
                || type == EntityTypes.ITEM_FRAME
                || type == EntityTypes.GLOW_ITEM_FRAME;

        if (itemOrFrame || config.isHideEntities()) {
            hidden(player).add(wrapper.getEntityId());
            event.setCancelled(true);
        }
    }

    private void filterSpawnPlayer(PacketSendEvent event, Player player) {
        WrapperPlayServerSpawnPlayer wrapper = new WrapperPlayServerSpawnPlayer(event);
        if (config.isHidePlayers() && wrapper.getPosition().getY() < config.getHideBelowY()) {
            hidden(player).add(wrapper.getEntityId());
            event.setCancelled(true);
        }
    }

    public void clearTracking() {
        hiddenEntities.clear();
    }

    public void clearTracking(UUID playerUuid) {
        hiddenEntities.remove(playerUuid);
    }
}
