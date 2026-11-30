package teluri.mods.jlrays.modes.sdo;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LightEngine;
import org.jetbrains.annotations.Nullable;
import teluri.mods.jlrays.modes.base.ILightingMode;
import teluri.mods.jlrays.modes.base.AbsDataLayer;
import teluri.mods.jlrays.util.MiscHelper;

public class SdoMode implements ILightingMode {
    @Override
    public AbsDataLayer createDataLayer() {
        return new SdoDataLayer();
    }

    @Override
    public AbsDataLayer createDataLayer(byte[] data) {
        return new SdoDataLayer(data);
    }

    @Override
    public int getDataLayerSize() {
        return SdoDataLayer.DATALAYER_SIZE;
    }

    @Override
    public AbsDataLayer createDataLayer(CompoundTag tag) {
        byte[] vandata = MiscHelper.tryGetBytes(tag, BLOCK_LIGHT_VANILLA);
        byte[] jlrdata = MiscHelper.tryGetBytes(tag, BLOCK_LIGHT_JLR);
        //if its simply empty, then its simply empty :)
        if (vandata == null && jlrdata == null) {
            return null;
        }

        //check if the format correspond to a previous version of jlr
        if (jlrdata == null && vandata != null && vandata.length == 4096) {
            jlrdata = vandata;
            vandata = null;
        }
        //validate the format correspond to this mode
        if (jlrdata == null || jlrdata.length != getDataLayerSize() || vandata != null) {
            WARN_BAD_SAVE_FORMAT.Do();
            return null;
        }

        return new SdoDataLayer(jlrdata);
    }

    @Override
    public @Nullable LightEngine<?, ?> createEngine(LightChunkGetter lightChunkGetter) {
        return new SdoBlockLightEngine(lightChunkGetter);
    }

}
