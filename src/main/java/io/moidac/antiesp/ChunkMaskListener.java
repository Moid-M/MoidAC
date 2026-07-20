package io.moidac.antiesp;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.world.chunk.BaseChunk;
import com.github.retrooper.packetevents.protocol.world.chunk.Column;
import com.github.retrooper.packetevents.protocol.world.chunk.LightData;
import com.github.retrooper.packetevents.protocol.world.chunk.TileEntity;
import com.github.retrooper.packetevents.protocol.world.chunk.impl.v_1_18.Chunk_v1_18;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.DataPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.GlobalPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.PaletteType;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.SingletonPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.storage.BitStorage;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChunkData;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChunkMaskListener extends PacketListenerAbstract {

    private final AntiESPConfig config;
    private final Map<Long, ChunkCacheEntry> chunkCache = new HashMap<>();
    private static final Map<String, Integer> stateIdCache = new HashMap<>();

    public ChunkMaskListener(AntiESPConfig config) {
        this.config = config;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPacketType() != PacketType.Play.Server.CHUNK_DATA) return;

        Player player = (Player) event.getPlayer();
        if (player == null) return;
        if (!config.isEnabledInWorld(player.getWorld().getName())) return;
        if (player.hasPermission("moidac.antiesp.bypass")) return;

        WrapperPlayServerChunkData wrapper = new WrapperPlayServerChunkData(event);
        Column column = wrapper.getColumn();
        if (column == null) return;

        long key = chunkKey(column.getX(), column.getZ());

        if (!chunkCache.containsKey(key)) {
            chunkCache.put(key, new ChunkCacheEntry(
                    copyColumn(column),
                    copyLightData(wrapper.getLightData())
            ));
        }

        double playerY = player.getLocation().getY();
        if (playerY < config.getRevealAtY()) return;

        applyMask(wrapper, column, player.getWorld());
    }

    public void sendRealChunk(Player player, int chunkX, int chunkZ) {
        ChunkCacheEntry entry = chunkCache.get(chunkKey(chunkX, chunkZ));
        if (entry == null) return;

        WrapperPlayServerChunkData packet = new WrapperPlayServerChunkData(
                copyColumn(entry.column),
                copyLightData(entry.lightData)
        );
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
    }

    public void sendMaskedChunk(Player player, int chunkX, int chunkZ) {
        ChunkCacheEntry entry = chunkCache.get(chunkKey(chunkX, chunkZ));
        if (entry == null) return;

        Column maskedCol = copyColumn(entry.column);
        WrapperPlayServerChunkData packet = new WrapperPlayServerChunkData(
                maskedCol, copyLightData(entry.lightData)
        );
        applyMask(packet, maskedCol, player.getWorld());
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
    }

    private static int getStateId(String blockName) {
        return stateIdCache.computeIfAbsent(blockName,
                k -> WrappedBlockState.getByString(k).getGlobalId());
    }

    private void applyMask(WrapperPlayServerChunkData wrapper, Column column, World world) {
        BaseChunk[] chunks = column.getChunks();
        if (chunks == null || chunks.length == 0) return;

        int minSectionY = world.getMinHeight() / 16;
        boolean modified = false;

        if (config.isUniformMask()) {
            int blockId = getStateId(config.getUniformBlock());
            for (int i = 0; i < chunks.length; i++) {
                int sectionBaseY = (minSectionY + i) * 16;
                if (sectionBaseY + 16 <= config.getHideBelowY()) {
                    Chunk_v1_18 orig = (Chunk_v1_18) chunks[i];
                    chunks[i] = new Chunk_v1_18(0,
                            new DataPalette(new SingletonPalette(blockId), null, PaletteType.CHUNK),
                            orig.getBiomeData());
                    modified = true;
                }
            }
        } else if (config.isSelectiveMask()) {
            Map<Integer, Integer> replacements = config.getSelectiveReplacementIds();
            if (replacements != null && !replacements.isEmpty()) {
                Chunk_v1_18 bottom = (Chunk_v1_18) chunks[0];
                DataPalette origPalette = bottom.getChunkData();
                if (origPalette != null) {
                    DataPalette newPalette = new DataPalette(
                            GlobalPalette.INSTANCE,
                            new BitStorage(GlobalPalette.BITS_PER_ENTRY, 4096),
                            PaletteType.CHUNK
                    );
                    for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) {
                            for (int z = 0; z < 16; z++) {
                                int stateId = origPalette.get(x, y, z);
                                Integer targetId = replacements.get(stateId);
                                newPalette.set(x, y, z, targetId != null ? targetId : stateId);
                                if (targetId != null) modified = true;
                            }
                        }
                    }
                    if (modified) {
                        chunks[0] = new Chunk_v1_18(0, newPalette, bottom.getBiomeData());
                    }
                }
            }
        }

        if (!modified) return;

        TileEntity[] filteredTiles = filterTileEntities(column.getTileEntities());
        Column maskedColumn;
        if (column.hasHeightMaps() && column.getHeightMaps() != null) {
            maskedColumn = new Column(
                    column.getX(), column.getZ(), column.isFullChunk(),
                    chunks, filteredTiles, column.getHeightMaps()
            );
        } else {
            maskedColumn = new Column(
                    column.getX(), column.getZ(), column.isFullChunk(),
                    chunks, filteredTiles
            );
        }
        wrapper.setColumn(maskedColumn);

        if (config.isMaskLightData() && config.isUniformMask()) {
            maskLightData(wrapper, minSectionY, chunks.length);
        }
    }

    private TileEntity[] filterTileEntities(TileEntity[] tiles) {
        if (tiles == null || tiles.length == 0) return tiles;
        List<TileEntity> kept = new ArrayList<>();
        for (TileEntity te : tiles) {
            if (te.getY() >= config.getHideBelowY()) {
                kept.add(te);
            }
        }
        return kept.toArray(new TileEntity[0]);
    }

    private void maskLightData(WrapperPlayServerChunkData wrapper, int minSectionY, int sectionCount) {
        LightData light = wrapper.getLightData();
        if (light == null) return;

        BitSet skyMask = light.getSkyLightMask();
        BitSet blockMask = light.getBlockLightMask();
        BitSet emptySky = light.getEmptySkyLightMask();
        BitSet emptyBlock = light.getEmptyBlockLightMask();
        byte[][] skyArray = light.getSkyLightArray();
        byte[][] blockArray = light.getBlockLightArray();

        BitSet skyMaskNew = new BitSet();
        BitSet blockMaskNew = new BitSet();
        BitSet emptySkyNew = (BitSet) emptySky.clone();
        BitSet emptyBlockNew = (BitSet) emptyBlock.clone();
        List<byte[]> skyList = new ArrayList<>();
        List<byte[]> blockList = new ArrayList<>();

        for (int i = 0; i < sectionCount; i++) {
            int sectionBaseY = (minSectionY + i) * 16;
            boolean shouldMask = (sectionBaseY + 16 <= config.getHideBelowY());

            if (shouldMask) {
                emptySkyNew.set(i);
                emptyBlockNew.set(i);
            } else {
                if (skyMask.get(i)) {
                    skyMaskNew.set(i);
                    int idx = countBitsBefore(skyMask, i);
                    if (idx < skyArray.length) skyList.add(skyArray[idx]);
                }
                if (blockMask.get(i)) {
                    blockMaskNew.set(i);
                    int idx = countBitsBefore(blockMask, i);
                    if (idx < blockArray.length) blockList.add(blockArray[idx]);
                }
            }
        }

        light.setSkyLightMask(skyMaskNew);
        light.setBlockLightMask(blockMaskNew);
        light.setEmptySkyLightMask(emptySkyNew);
        light.setEmptyBlockLightMask(emptyBlockNew);
        light.setSkyLightCount(skyMaskNew.cardinality());
        light.setBlockLightCount(blockMaskNew.cardinality());
        light.setSkyLightArray(skyList.toArray(new byte[0][]));
        light.setBlockLightArray(blockList.toArray(new byte[0][]));
    }

    private static int countBitsBefore(BitSet mask, int idx) {
        int count = 0;
        for (int i = 0; i < idx; i++) {
            if (mask.get(i)) count++;
        }
        return count;
    }

    private static Column copyColumn(Column col) {
        BaseChunk[] chunkCopies = new BaseChunk[col.getChunks().length];
        for (int i = 0; i < col.getChunks().length; i++) {
            chunkCopies[i] = col.getChunks()[i];
        }
        TileEntity[] tileCopies = col.getTileEntities();
        if (col.hasHeightMaps() && col.getHeightMaps() != null) {
            return new Column(
                    col.getX(), col.getZ(), col.isFullChunk(),
                    chunkCopies, tileCopies, col.getHeightMaps()
            );
        }
        return new Column(
                col.getX(), col.getZ(), col.isFullChunk(),
                chunkCopies, tileCopies
        );
    }

    private static LightData copyLightData(LightData light) {
        if (light == null) return null;
        return (LightData) light.clone();
    }

    private static long chunkKey(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    public void clearCache() {
        chunkCache.clear();
    }

    private record ChunkCacheEntry(Column column, LightData lightData) {}
}
