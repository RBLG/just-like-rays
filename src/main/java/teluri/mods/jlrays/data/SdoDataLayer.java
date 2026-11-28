package teluri.mods.jlrays.data;

import net.minecraft.nbt.CompoundTag;
import teluri.mods.jlrays.config.mode.SdoMode;
import teluri.mods.jlrays.util.ToneMapperHelper;

import java.util.Arrays;

import static teluri.mods.jlrays.config.ILightingMode.BLOCK_LIGHT_JLR;

/**
 * DataLayer implementation for the Simple Direct lighting Only mode
 *
 * @author RBLG
 * @since v0.3.0
 */
public class SdoDataLayer extends AbsDataLayer {
    public static final int DATALAYER_SIZE = AbsDataLayer.SECTION_BLOCK_COUNT;

    public SdoDataLayer() {
        this(0);
    }

    public SdoDataLayer(int defaultvalue) {
        super(defaultvalue);
    }

    public SdoDataLayer(byte[] ndata) {
        super(ndata);
    }


    @Override
    public SdoDataLayer copy() {
        return this.data == null ? new SdoDataLayer(this.defaultValue) : new SdoDataLayer((byte[]) this.data.clone());
    }

    @Override
    public int getExpectedSize() {
        return DATALAYER_SIZE;
    }

    @Override
    public void write(CompoundTag tag) { //byte[] vandata= Arrays.copyOfRange(this.data,0,2048);
        tag.putByteArray(BLOCK_LIGHT_JLR, this.getData());
    }

    @Override
    public int get(int index) {
        if (isEmpty()) {
            return defaultValue;
        }
        return (int) ToneMapperHelper.clamp(Get(index) * (1 >> 0));
    }

    public int Get(int x, int y, int z) {
        return Get(getIndex(x, y, z));
    }


    public void Set(int x, int y, int z, int value) {
        Set(getIndex(x, y, z), value);
    }

    public void add(int x, int y, int z, int value) {
        add(getIndex(x, y, z), value);
    }

    /**
     * get light level in the full range (0..255)
     */
    public int Get(int index) {
        //TODO if data==null but defaultvalue!=0 then it will fail
        //its how vanilla work but its weird and brittle???
        if (isEmpty()) {
            return defaultValue;
        }
        return data[index] & 0xFF;
    }

    public void Set(int index, int value) {
        getData();
        data[index] = (byte) Math.clamp(value, 0, 0xFF);
    }

    public void add(int index, int value) {
        getData();
        value += data[index] & 0xFF;
        data[index] = (byte) Math.clamp(value, 0, 0xFF);
    }
}
