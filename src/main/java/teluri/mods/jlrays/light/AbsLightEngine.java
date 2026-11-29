package teluri.mods.jlrays.light;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LightEngine;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3i;
import teluri.mods.jlrays.JustLikeRays;
import teluri.mods.jlrays.data.AbsDataLayer;
import teluri.mods.jlrays.light.misc.TaskCache;

import java.util.function.BiConsumer;

public abstract class AbsLightEngine<DL extends AbsDataLayer, S extends AbsLightSectionStorage<DL>> extends LightEngine<AbsLightSectionStorage.AbsDataLayerStorageMap, S> implements TaskCache.ITaskCacheFactory {
    protected ThreadLocal<BlockPos.MutableBlockPos> threadLocalMutPos = ThreadLocal.withInitial(() -> new BlockPos.MutableBlockPos());

    protected AbsLightEngine(LightChunkGetter chunkSource, S storage) {
        super(chunkSource, storage);
    }

    @Deprecated(since = "v0.0.1")
    @Override
    protected void checkNode(long packedPos) {
        // disabling vanilla light engine behavior
    }

    @Deprecated(since = "v0.0.1")
    @Override
    protected void propagateIncrease(long packedPos, long queueEntry, int lightLevel) {
        // disabling vanilla light engine behavior
    }

    @Deprecated(since = "v0.0.1")
    @Override
    protected void propagateDecrease(long packedPos, long lightLevel) {
        // disabling vanilla light engine behavior
    }

    @Override
    protected LightChunk getChunk(int x, int z) { // make it stateless
        return this.chunkSource.getChunkForLighting(x, z);
    }

    public TaskCache createTask(int nax, int nay, int naz, int nbx, int nby, int nbz) {
        return new TaskCache(nax, nay, naz, nbx, nby, nbz, chunkSource, storage);
    }

    public void onLightUpdateCompleted() {
        storage.markNewInconsistencies(this);
        storage.swapSectionMap();
    }

    public void findBlockLightSources(ChunkPos chunkPos, BiConsumer<BlockPos, BlockState> consumer) {
        LightChunk lightChunk = this.chunkSource.getChunkForLighting(chunkPos.x, chunkPos.z);
        if (lightChunk != null) {
            lightChunk.findBlockLightSources(consumer);
        }
    }


    public DL getDataLayer(int x, int y, int z) {
        return storage.getDataLayerForCaching(x, y, z);
    }


    @Override
    public void queueSectionData(long sectionPos, @Nullable DataLayer data) {
        if (data != null && !(data instanceof AbsDataLayer)) {
            JustLikeRays.LOGGER.warn("block light DataLayer isnt DynamicDataLayer");
        }
        super.queueSectionData(sectionPos, data);
    }
}
