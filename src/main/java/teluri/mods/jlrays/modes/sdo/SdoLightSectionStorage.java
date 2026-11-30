package teluri.mods.jlrays.modes.sdo;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunkGetter;
import teluri.mods.jlrays.modes.base.AbsLightSectionStorage;
import teluri.mods.jlrays.util.MiscHelper;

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
        int index = MiscHelper.packedBlockToSectionIndex(levelPos);

        getDirtyDataLayer(l).add(index, lightLevel);

        notifyUpdate(levelPos);
    }

    public void setStoredLevel(long levelPos, int lightLevel) {
        long l = SectionPos.blockToSection(levelPos);
        int index = MiscHelper.packedBlockToSectionIndex(levelPos);

        getDirtyDataLayer(l).Set(index, lightLevel);

        notifyUpdate(levelPos);
    }

    public int getStoredLevel(long levelPos) {
        long lpos = SectionPos.blockToSection(levelPos);
        int index = MiscHelper.packedBlockToSectionIndex(levelPos);

        return this.getDataLayer(lpos, true).Get(index);
    }

    @Override
    public boolean instanceOfDl(DataLayer datalayer) {
        return datalayer instanceof SdoDataLayer;
    }

}
