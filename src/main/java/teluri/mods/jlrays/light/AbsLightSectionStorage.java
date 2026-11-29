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

public abstract class AbsLightSectionStorage<DL extends DataLayer> extends LayerLightSectionStorage<AbsLightSectionStorage.AbsDataLayerStorageMap> {
    protected AbsLightSectionStorage(LightChunkGetter chunkSource) {
        super(LightLayer.BLOCK, chunkSource, new AbsDataLayerStorageMap(new Long2ObjectOpenHashMap<>()));
    }

    @Override
    protected int getLightValue(long levelPos) {
        long l = SectionPos.blockToSection(levelPos);
        DataLayer dataLayer = this.getDataLayer(l, false);
        int x, y, z;
        x = SectionPos.sectionRelative(BlockPos.getX(levelPos));
        y = SectionPos.sectionRelative(BlockPos.getY(levelPos));
        z = SectionPos.sectionRelative(BlockPos.getZ(levelPos));
        return dataLayer == null ? 0 : dataLayer.get(x, y, z);
    }

    @Override
    protected DataLayer createDataLayer(long sectionPos) {
        DataLayer dataLayer = this.queuedSections.get(sectionPos);
        return dataLayer != null ? dataLayer : JlrConfig.get().lightingMode.createDataLayer();
    }


    /**
     * trick to get a sync access to unsync methods
     *
     * @param action
     */
    public synchronized void syncUsing(Runnable action) {
        action.run();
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


    @Nullable
    protected DL getUpToDateDataLayer(long pos) {
        DataLayer datalayer;
        if (this.changedSections.add(pos)) {
            datalayer = this.updatingSectionData.copyDataLayer(pos);
        } else {
            datalayer = super.getDataLayer(pos, true);
        }
        if (this.instanceOfDl(datalayer)) {
            return (DL) datalayer;
        } else {
            JustLikeRays.LOGGER.warn("a DataLayer in JlrLightSectionStorage was of the wrong type");
            return null;
        }
    }

    /**
     * get data layer of a section coordinates while doing vanilla thingamagig so it should work like vanilla
     */
    public synchronized DL getDataLayerForCaching(int x, int y, int z) {
        long pos = SectionPos.asLong(x, y, z);
        if (!this.storingLightForSection(pos)) {
            return null;
        }
        return getUpToDateDataLayer(pos);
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
