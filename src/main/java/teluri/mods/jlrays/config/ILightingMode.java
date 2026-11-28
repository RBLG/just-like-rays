package teluri.mods.jlrays.config;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.DataLayer;
import teluri.mods.jlrays.JustLikeRays;
import teluri.mods.jlrays.data.AbsDataLayer;
import teluri.mods.jlrays.util.ActionWithCooldown;

public interface ILightingMode {
    public static final ActionWithCooldown WARN_BAD_SAVE_FORMAT = new ActionWithCooldown(100, () -> {
        String msg = "Light data format from save is incompatible with current lighting mode. Try clearing world cache.";
        JustLikeRays.LOGGER.warn(msg);
    });

    //TODO find a better place to put those
    public static final String BLOCK_LIGHT_JLR = "BlockLightJlr";
    public static final String BLOCK_LIGHT_VANILLA = "BlockLight";

    AbsDataLayer createDataLayer();

    AbsDataLayer createDataLayer(byte[] data);

    int getDataLayerSize();

    //JlrBlockLightEngine getBlockLightEngine();

    AbsDataLayer createDataLayer(CompoundTag compoundTag3);
}
