package teluri.mods.jlrays.modes.base;

import java.util.Arrays;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.chunk.DataLayer;
import teluri.mods.jlrays.JustLikeRays;
import teluri.mods.jlrays.config.JlrConfig;

/**
 * common part of the implementations of the different sizes of DataLayer
 *
 * @author RBLG
 * @since v0.2.0
 */
public abstract class AbsDataLayer extends DataLayer {
    @Deprecated
    public static final StreamCodec<ByteBuf, byte[]> DYNAMIC_STREAM_CODEC = ByteBufCodecs.byteArray(JlrConfig.get().lightingMode.getDataLayerSize());
    /**
     * size of a section
     */
    public static final int SECTION_BLOCK_COUNT = 4096;
    public static final int HALF_SIZE = 2048;

    public AbsDataLayer(int defaultvalue) {
        super(defaultvalue);
    }

    /**
     * instantiate with existing data
     * <br/> similar to super(byte[]) but allow specifying the expected size
     *
     * @param ndata
     */
    public AbsDataLayer(byte[] ndata) {
        this.data = ndata;
        this.defaultValue = 0;

        int wantedSize = getExpectedSize();
        if (ndata.length != wantedSize) {
            data = new byte[wantedSize];
            warnForIncorrectSize(wantedSize, ndata.length);
        }
    }

    public static void warnForIncorrectSize(int wanted, int length) {
        //TODO add a cooldown to log
        String msg = """
                expected datalayer to be %d bytes long not %d. 
                defaulting to empty but this is not normal and lighting should be broken, try clearing world cache
                """;
        JustLikeRays.LOGGER.warn(String.format(msg, wanted, length));
    }

    @Override
    public byte[] getData() {
        if (data == null) {
            data = new byte[getExpectedSize()];
            fillData();
        }
        return this.data;
    }
    protected void fillData(){
        if (defaultValue != 0) {
            Arrays.fill(data, (byte) defaultValue);
        }
    }

    @Override
    public abstract AbsDataLayer copy();

    /**
     * get light level in the range 0..15
     */
    @Override
    public abstract int get(int index);


    public abstract int getExpectedSize();

    public abstract void write(CompoundTag tag);

}
