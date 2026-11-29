package teluri.mods.jlrays.light;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunkGetter;
import teluri.mods.jlrays.JustLikeRays;
import teluri.mods.jlrays.data.AbsDataLayer;
import teluri.mods.jlrays.data.SdoDataLayer;

/**
 * implementation of LayerLightSectionStorage to make use of the new fancy effects of ByteDataLayer to be used by the custom light engine
 *
 * @author RBLG
 * @since v0.0.1
 */
public class SdoLightSectionStorage extends AbsLightSectionStorage<SdoDataLayer> {
    protected SdoLightSectionStorage(LightChunkGetter chunkSource) {
        super(chunkSource);
    }

    public void addStoredLevel(long levelPos, int lightLevel) {
        long l = SectionPos.blockToSection(levelPos);
        DataLayer dataLayer = getUpToDateDataLayer(l);
        int x, y, z;
        x = SectionPos.sectionRelative(BlockPos.getX(levelPos));
        y = SectionPos.sectionRelative(BlockPos.getY(levelPos));
        z = SectionPos.sectionRelative(BlockPos.getZ(levelPos));
        if (dataLayer instanceof SdoDataLayer) {
            ((SdoDataLayer) dataLayer).add(x, y, z, lightLevel);
        } else {
            JustLikeRays.LOGGER.warn("couldnt do a proper add because DataLayer wasnt DynamicDataLayer");
        }
        notifyUpdate(BlockPos.getX(levelPos), BlockPos.getY(levelPos), BlockPos.getZ(levelPos));
    }



    /**
     * get the full light level without tonemapping
     *
     * @param levelPos
     * @return
     */
    public float getFullStoredLevel(long levelPos) {
        long l = SectionPos.blockToSection(levelPos);
        DataLayer dataLayer = (AbsDataLayer) this.getDataLayer(l, true);

        int x, y, z;
        x = SectionPos.sectionRelative(BlockPos.getX(levelPos));
        y = SectionPos.sectionRelative(BlockPos.getY(levelPos));
        z = SectionPos.sectionRelative(BlockPos.getZ(levelPos));
        if (dataLayer instanceof SdoDataLayer) {
            return ((SdoDataLayer) dataLayer).Get(x, y, z);
        } else {
            JustLikeRays.LOGGER.warn("a DataLayer in JlrLightSectionStorage getFullStoredLevel wasnt a DynamicDataLayer");
            return dataLayer.get(x, y, z);
        }
    }

    @Override
    public boolean instanceOfDl(DataLayer datalayer) {
        return datalayer instanceof SdoDataLayer;
    }

}
