package io.moidac.antiesp;

import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AntiESPConfig {

    private final File configFile;
    private final String templateResource;
    private FileConfiguration config;

    private boolean enabled;
    private int hideBelowY;
    private int revealAtY;
    private boolean uniformMask;
    private boolean selectiveMask;
    private String uniformBlock;
    private Map<String, String> selectiveReplacements;
    private Map<Integer, Integer> selectiveReplacementIds;
    private boolean maskBottomLayer;
    private boolean hideEntities;
    private boolean hidePlayers;
    private boolean maskLightData;
    private List<String> worlds;

    public AntiESPConfig(File configFile, String templateResource) {
        this.configFile = configFile;
        this.templateResource = templateResource;
        reload();
    }

    public void reload() {
        if (!configFile.exists()) {
            configFile.getParentFile().mkdirs();
            try (var in = getClass().getClassLoader().getResourceAsStream(templateResource)) {
                if (in != null) Files.copy(in, configFile.toPath());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        config = YamlConfiguration.loadConfiguration(configFile);

        enabled = config.getBoolean("enabled", false);
        hideBelowY = config.getInt("hide-below-y", 25);
        revealAtY = config.getInt("reveal-at-y", 40);
        uniformMask = config.getBoolean("uniform-mask", true);
        selectiveMask = config.getBoolean("selective-mask", false);
        uniformBlock = config.getString("uniform-block", "minecraft:stone");

        if (uniformMask) {
            try {
                WrappedBlockState.getByString(uniformBlock);
            } catch (Exception e) {
                System.out.println("[MoidAC] WARNING: Invalid uniform-block \"" + uniformBlock + "\". Uniform mask disabled.");
                uniformMask = false;
            }
        }

        selectiveReplacements = new HashMap<>();
        var replSection = config.getConfigurationSection("selective-replacements");
        if (replSection != null) {
            for (String key : replSection.getKeys(false)) {
                selectiveReplacements.put(key, replSection.getString(key));
            }
        }
        if (selectiveReplacements.isEmpty()) {
            selectiveReplacements.put("minecraft:water", "minecraft:stone");
            selectiveReplacements.put("minecraft:lava", "minecraft:cobblestone");
            selectiveReplacements.put("minecraft:diamond_ore", "minecraft:deepslate");
            selectiveReplacements.put("minecraft:iron_ore", "minecraft:deepslate");
            selectiveReplacements.put("minecraft:gold_ore", "minecraft:deepslate");
            selectiveReplacements.put("minecraft:copper_ore", "minecraft:deepslate");
            selectiveReplacements.put("minecraft:coal_ore", "minecraft:deepslate");
            selectiveReplacements.put("minecraft:redstone_ore", "minecraft:deepslate");
            selectiveReplacements.put("minecraft:emerald_ore", "minecraft:deepslate");
            selectiveReplacements.put("minecraft:lapis_ore", "minecraft:deepslate");
            selectiveReplacements.put("minecraft:ancient_debris", "minecraft:netherrack");
        }


        maskBottomLayer = config.getBoolean("mask-bottom-layer", false);
        hideEntities = config.getBoolean("hide-entities", true);
        hidePlayers = config.getBoolean("hide-players", true);
        maskLightData = config.getBoolean("mask-light-data", true);
        worlds = config.getStringList("worlds");
        if (worlds.isEmpty()) worlds = List.of("world");

        if (uniformMask && selectiveMask) {
            uniformMask = false;
            selectiveMask = false;
            System.out.println("[MoidAC] WARNING: Both uniform-mask and selective-mask were enabled. Only one can be active at a time. Both have been disabled.");
        }

        precomputeSelectiveIds();
    }

    private void precomputeSelectiveIds() {
        selectiveReplacementIds = new HashMap<>();
        for (Map.Entry<String, String> entry : selectiveReplacements.entrySet()) {
            try {
                int sourceId = WrappedBlockState.getByString(entry.getKey()).getGlobalId();
                int targetId = WrappedBlockState.getByString(entry.getValue()).getGlobalId();
                selectiveReplacementIds.put(sourceId, targetId);
            } catch (Exception e) {
                System.out.println("[MoidAC] Invalid block in selective-replacements: " + entry.getKey() + " -> " + entry.getValue());
            }
        }
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        try {
            List<String> lines = Files.readAllLines(configFile.toPath());
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).matches("^enabled:\\s*.*")) {
                    lines.set(i, "enabled: " + enabled);
                    break;
                }
            }
            Files.write(configFile.toPath(), lines);
        } catch (IOException ignored) {}
    }

    public int getHideBelowY() { return hideBelowY; }
    public int getRevealAtY() { return revealAtY; }
    public boolean isUniformMask() { return uniformMask; }
    public boolean isSelectiveMask() { return selectiveMask; }
    public String getUniformBlock() { return uniformBlock; }
    public Map<String, String> getSelectiveReplacements() { return selectiveReplacements; }
    public Map<Integer, Integer> getSelectiveReplacementIds() { return selectiveReplacementIds; }
    public boolean isMaskBottomLayer() { return maskBottomLayer; }
    public boolean isHideEntities() { return hideEntities; }
    public boolean isHidePlayers() { return hidePlayers; }
    public boolean isMaskLightData() { return maskLightData; }

    public boolean isEnabledInWorld(String worldName) {
        return worlds.contains(worldName);
    }

    public boolean isAvailable() {
        return enabled;
    }
}
