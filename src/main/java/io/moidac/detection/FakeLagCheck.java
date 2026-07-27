package io.moidac.detection;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import io.moidac.MoidACPlugin;
import io.moidac.utils.FoliaScheduler;
import io.moidac.utils.MessageUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FakeLagCheck extends PacketListenerAbstract {

    private static final long SESSION_RESET_NS = 30_000_000_000L;

    private final MoidACPlugin plugin;
    private final FakeLagConfig cfg;
    private final Map<UUID, PlayerState> states = new ConcurrentHashMap<>();
    private volatile double cachedTps = 20.0;

    private static class StreamState {
        long lastTime = System.nanoTime();
        int streak;
        boolean suspension;
    }

    private static class PlayerState {
        long joinTime;
        StreamState all    = new StreamState();
        StreamState action = new StreamState();
        StreamState move   = new StreamState();
        double vl;
    }

    public FakeLagCheck(MoidACPlugin plugin, FakeLagConfig cfg) {
        this.plugin = plugin;
        this.cfg = cfg;

        com.github.retrooper.packetevents.PacketEvents.getAPI()
                .getEventManager().registerListener(this);

        int decayTicks = cfg.getVlDecayIntervalS() * 20;
        if (decayTicks > 0) {
            FoliaScheduler.runGlobalTimer(plugin, this::decayVl, decayTicks, decayTicks);
        }

        FoliaScheduler.runGlobalTimer(plugin, () -> cachedTps = Bukkit.getTPS()[0], 20, 20);
    }

    public void shutdown() {
        com.github.retrooper.packetevents.PacketEvents.getAPI()
                .getEventManager().unregisterListener(this);
        states.clear();
    }

    @Override
    public void onPacketReceive(PacketReceiveEvent event) {
        if (!cfg.isEnabled()) return;

        Player player = (Player) event.getPlayer();
        if (player == null) return;
        if (player.hasPermission("moidac.fakelag.bypass")) return;

        String name = event.getPacketType().getName();
        if (name.equals("KEEP_ALIVE") || name.equals("PONG")) return;

        boolean isMove = name.equals("PLAYER_POSITION")
                || name.equals("PLAYER_POSITION_AND_ROTATION")
                || name.equals("PLAYER_ROTATION")
                || name.equals("PLAYER_FLYING");

        UUID uuid = player.getUniqueId();
        PlayerState s = states.computeIfAbsent(uuid, k -> {
            PlayerState ps = new PlayerState();
            long now = System.nanoTime();
            ps.joinTime = System.currentTimeMillis();
            ps.all.lastTime = now;
            ps.action.lastTime = now;
            ps.move.lastTime = now;
            return ps;
        });

        long nowNs = System.nanoTime();
        long nowMs = System.currentTimeMillis();

        // Full session reset on reconnect after long absence
        if ((nowNs - s.all.lastTime) > SESSION_RESET_NS) {
            s.joinTime = nowMs;
            s.vl = 0;
            long t = nowNs;
            s.all.lastTime = t;    s.all.streak = 0;    s.all.suspension = false;
            s.action.lastTime = t; s.action.streak = 0; s.action.suspension = false;
            s.move.lastTime = t;   s.move.streak = 0;   s.move.suspension = false;
        }

        // Reset grace timer on any reconnect (>1s gap = new connection)
        if ((nowNs - s.all.lastTime) > 1_000_000_000L) {
            s.joinTime = nowMs;
        }

        if (nowMs - s.joinTime < cfg.getJoinGraceSeconds() * 1000L) return;
        if (cachedTps < cfg.getDisableBelowTps()) return;

        boolean flagged = false;

        // mode-all: every packet
        if (cfg.isModeEnabled("all")) {
            flagged |= runStream(s.all, nowNs, cfg.getModeGapThresholdMs("all"),
                    cfg.getModeBurstThresholdMs("all"), cfg.getModeBurstFlagCount("all"));
        }

        // mode-action: non-movement packets
        if (!isMove && cfg.isModeEnabled("action")) {
            flagged |= runStream(s.action, nowNs, cfg.getModeGapThresholdMs("action"),
                    cfg.getModeBurstThresholdMs("action"), cfg.getModeBurstFlagCount("action"));
        }

        // mode-movement: movement-only packets
        if (isMove && cfg.isModeEnabled("movement")) {
            flagged |= runStream(s.move, nowNs, cfg.getModeGapThresholdMs("movement"),
                    cfg.getModeBurstThresholdMs("movement"), cfg.getModeBurstFlagCount("movement"));
        }

        if (flagged) {
            s.vl += cfg.getVlIncrease();

            if (cfg.isBroadcastAlerts()) {
                String alert = plugin.getConfigManager().getPrefix()
                        + "<white>" + player.getName()
                        + " <red>failed FakeLag <gray>(VL: "
                        + String.format("%.1f", s.vl) + ")";
                Component msg = MiniMessage.miniMessage().deserialize(alert);
                MessageUtil.broadcastAlerts(plugin, msg);
            }

            plugin.getLogger().info(player.getName()
                    + " failed FakeLag (VL: " + s.vl + ")");

            if (s.vl >= cfg.getMaxVl()) {
                String cmd = cfg.getPunishmentCommand()
                        .replace("%player%", player.getName());
                FoliaScheduler.runGlobal(plugin, () ->
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd));
                s.vl = 0;
            }
        }
    }

    private boolean runStream(StreamState st, long nowNs,
                              long gapThresholdMs, long burstThresholdMs, int flagCount) {
        long gap = (nowNs - st.lastTime) / 1_000_000L;
        st.lastTime = nowNs;

        if (gap >= gapThresholdMs) {
            st.suspension = true;
        } else if (st.suspension && gap <= burstThresholdMs) {
            st.streak++;
            if (st.streak >= flagCount) {
                st.streak = 0;
                return true;
            }
        } else if (gap > burstThresholdMs) {
            st.streak = 0;
            st.suspension = false;
        }
        return false;
    }

    private void decayVl() {
        for (PlayerState s : states.values()) {
            if (s.vl > 0) {
                s.vl = Math.max(0, s.vl - cfg.getVlDecayAmount());
            }
        }
    }
}
