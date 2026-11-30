package teluri.mods.jlrays.light;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.DataLayerStorageMap;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import org.jetbrains.annotations.Nullable;
import teluri.mods.jlrays.JustLikeRays;
import teluri.mods.jlrays.config.JlrConfig;
import teluri.mods.jlrays.data.AbsDataLayer;
import teluri.mods.jlrays.util.MiscHelper;

public abstract class AbsLightSectionStorage<DL extends AbsDataLayer> extends LayerLightSectionStorage<AbsLightSectionStorage.AbsDataLayerStorageMap> {
    protected AbsLightSectionStorage(LightChunkGetter chunkSource) {
        super(LightLayer.BLOCK, chunkSource, new AbsDataLayerStorageMap(new Long2ObjectOpenHashMap<>()));
    }

    @Override
    protected int getLightValue(long levelPos) {
        long lpos = SectionPos.blockToSection(levelPos);
        int index = MiscHelper.packedBlockToSectionIndex(levelPos);

        DL datalayer = this.getDataLayer(lpos, false);
        return datalayer != null ? datalayer.get(index) : 0;
    }

    @Override
    protected DataLayer createDataLayer(long sectionPos) {
        DataLayer dataLayer = this.queuedSections.get(sectionPos);
        return dataLayer != null ? dataLayer : JlrConfig.get().lightingMode.createDataLayer();
    }


    /**
     * trick to get a sync access to non-sync methods
     *
     * @param action
     */
    public synchronized void syncUsing(Runnable action) {
        action.run();
    }


    public void notifyUpdate(long pos) {
        notifyUpdate(BlockPos.getX(pos), BlockPos.getY(pos), BlockPos.getZ(pos));
    }

    public void notifyUpdate(int x, int y, int z) { // TODO remove synchronized perf hog?
        this.syncUsing(() -> {
            SectionPos.aroundAndAtBlockPos(x, y, z, this.sectionsAffectedByLightUpdates::add);
        });
    }

    /**
     * unsynchronized way to add a section to the affected sections set
     */
    public void notifySingleSectionUpdate(int x, int y, int z) {
        this.sectionsAffectedByLightUpdates.add(SectionPos.asLong(x, y, z));
    }

    /**
     * get data layer of a section coordinates while doing vanilla thingamagig so it should work like vanilla
     */
    public synchronized DL getDataLayerForCaching(int x, int y, int z) {
        long pos = SectionPos.asLong(x, y, z);
        if (!this.storingLightForSection(pos)) {
            return null;
        }
        return getDirtyDataLayer(pos);
    }


    @Nullable
    protected DL getDataLayer(long sectionPos, boolean cached) {
        return tryCasting((cached ? this.updatingSectionData : this.visibleSectionData).getLayer(sectionPos));
    }

    @Nullable
    protected DL getDataLayer(AbsDataLayerStorageMap map, long sectionPos) {
        return tryCasting(map.getLayer(sectionPos));
    }

    @Nullable
    protected DL getDirtyDataLayer(long pos) {
        DataLayer datalayer;
        if (this.changedSections.add(pos)) {
            datalayer = this.updatingSectionData.copyDataLayer(pos);
        } else {
            datalayer = super.getDataLayer(pos, true);
        }
        return tryCasting(datalayer);
    }

    private DL tryCasting(DataLayer datalayer) {
        if (datalayer == null) {
            return null;
        } else if (this.instanceOfDl(datalayer)) {
            return (DL) datalayer;
        } else {
            JustLikeRays.LOGGER.warn("a DataLayer in AbsLightSectionStorage was of the wrong type: " + datalayer.getClass());
            return null;
        }
    }

    public abstract boolean instanceOfDl(DataLayer datalayer);

    public static class AbsDataLayerStorageMap extends DataLayerStorageMap<AbsDataLayerStorageMap> {
        public AbsDataLayerStorageMap(Long2ObjectOpenHashMap<DataLayer> long2ObjectOpenHashMap) {
            super(long2ObjectOpenHashMap);
        }

        @Override
        public AbsDataLayerStorageMap copy() {
            return new AbsDataLayerStorageMap(this.map.clone());
        }

        /**
         * stateless version of getLayer
         */
        @Override
        @Nullable
        public DataLayer getLayer(long sectionPos) {
            return this.map.get(sectionPos);
        }


        public DataLayer copyDataLayer(long index) {
            DataLayer dataLayer = this.map.get(index).copy();
            this.map.put(index, dataLayer);
            this.clearCache();
            return dataLayer;
        }
    }
}
